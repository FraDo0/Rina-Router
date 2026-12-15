package com.rinaroute.firewall.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.app.NotificationCompat
import com.rinaroute.firewall.MainActivity
import com.rinaroute.firewall.R
import com.rinaroute.firewall.apps.AppRepository
import com.rinaroute.firewall.data.FirewallDatabase
import com.rinaroute.firewall.data.PreferencesRepository
import com.rinaroute.firewall.firewall.AppRuleManager
import com.rinaroute.firewall.firewall.ConnectionLogger
import com.rinaroute.firewall.firewall.FirewallMode
import com.rinaroute.firewall.firewall.PacketEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

class FirewallVpnService : VpnService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var vpnInterface: ParcelFileDescriptor? = null
    private var packetEngine: PacketEngine? = null
    private val establishing = AtomicBoolean(false)

    private val appRuleManager = AppRuleManager()

    // Tracks session lifetime so a TUN that keeps dying right after being
    // established is reported as a conflict instead of being revived forever.
    @Volatile
    private var lastEstablishAt = 0L

    @Volatile
    private var shortLivedSessions = 0

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        packetEngine = PacketEngine(this) {
            // The TUN read failed or hit EOF while the firewall should still be
            // running. Re-establish instead of leaving blocked apps unprotected
            // — unless this keeps happening within seconds of establishment,
            // which means something else is tearing the VPN down (typically
            // another VPN app taking the single system VPN slot). Reviving
            // forever turns that conflict into a 1 Hz connect/disconnect war
            // that burns CPU and heats the device; surface it as an error.
            serviceScope.launch {
                val livedMs = System.currentTimeMillis() - lastEstablishAt
                if (livedMs < SHORT_SESSION_MS) {
                    shortLivedSessions++
                } else {
                    shortLivedSessions = 0
                }
                if (shortLivedSessions >= MAX_SHORT_LIVED_SESSIONS) {
                    shortLivedSessions = 0
                    Log.e(TAG, "TUN torn down $MAX_SHORT_LIVED_SESSIONS times within seconds; another VPN app may be active.")
                    PreferencesRepository(applicationContext).setVpnActive(false)
                    VpnController.updateState(
                        VpnState.Error("VPN keeps being torn down — another VPN app may be active.")
                    )
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return@launch
                }
                delay(TUN_REVIVE_DELAY_MS)
                establishVpn(maxAttempts = 2)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startFirewall()
            ACTION_STOP -> stopFirewall()
            ACTION_RELOAD -> startFirewall()
            else -> onStickyRestart() // START_STICKY restart delivers a null intent
        }
        // Sticky so the system recreates the service after a process death and
        // the firewall does not silently stay down.
        return START_STICKY
    }

    /**
     * A sticky restart must not blind-retry: if establish keeps failing (e.g.
     * VPN consent missing/revoked at the system level), retrying on every
     * restart becomes a connect/disconnect loop that burns CPU and battery.
     * Re-arm only when the user had actually armed the shield.
     */
    private fun onStickyRestart() {
        serviceScope.launch {
            val wasArmed = PreferencesRepository(applicationContext).isVpnActiveFlow.first()
            if (wasArmed) {
                startFirewall()
            } else {
                VpnController.updateState(VpnState.Stopped)
                stopSelf()
            }
        }
    }

    private fun startFirewall() {
        startForegroundServiceNotification()
        VpnController.updateState(VpnState.Starting)
        serviceScope.launch { establishVpn() }
    }

    private suspend fun establishVpn(maxAttempts: Int = ESTABLISH_ATTEMPTS) {
        if (!establishing.compareAndSet(false, true)) return
        try {
            repeat(maxAttempts) { attempt ->
                try {
                    if (establishOnce()) return
                    Log.w(TAG, "VPN establish() returned null (attempt ${attempt + 1}/$maxAttempts)")
                } catch (e: Exception) {
                    Log.e(TAG, "Error establishing VPN (attempt ${attempt + 1}/$maxAttempts)", e)
                }
                delay(ESTABLISH_BACKOFF_MS * (attempt + 1))
            }
            Log.e(TAG, "Failed to establish VPN interface after $maxAttempts attempts.")
            // Clear the armed flag so the sticky restart below stays down
            // instead of re-entering the failing establish loop.
            PreferencesRepository(applicationContext).setVpnActive(false)
            VpnController.updateState(
                VpnState.Error("Failed to establish VPN interface after $maxAttempts attempts.")
            )
            stopSelf()
        } finally {
            establishing.set(false)
        }
    }

    private suspend fun establishOnce(): Boolean {
        val db = FirewallDatabase.getDatabase(applicationContext)
        val prefs = PreferencesRepository(applicationContext)

        val modeString = prefs.firewallModeFlow.first()
        val mode = if (modeString == "ALLOW_SELECTED") FirewallMode.ALLOW_SELECTED else FirewallMode.BLOCK_SELECTED

        val rulesFromDb = db.firewallDao().getAllRules()
        val appRepository = AppRepository(applicationContext)
        val installedApps = appRepository.getInstalledApps()

        val packagesToBlock = appRuleManager.calculatePackagesToBlock(installedApps, rulesFromDb, mode)

        // Builder defaults to routing EVERY app into the TUN when no package
        // is added, which would black out the entire device. With an empty
        // trap set (nothing marked blocked, or every blocked app uninstalled)
        // run the firewall with no interception instead; a later rule change
        // fires ACTION_RELOAD and re-establishes the interface.
        if (packagesToBlock.isEmpty()) {
            vpnInterface?.close()
            vpnInterface = null
            packetEngine?.stop()
            ConnectionLogger.setActive(false)
            prefs.setVpnActive(true)
            VpnController.updateState(VpnState.Running())
            Log.d(TAG, "Empty block set; firewall armed without TUN interception.")
            return true
        }

        val builder = Builder()
            .setSession("Rina Router Firewall")
            .setMtu(1500)
            .addAddress("10.10.0.2", 32)
            .addRoute("0.0.0.0", 0)

        // IPv6 route is mandatory, not optional: without it, blocked apps keep
        // IPv6 access on the physical interface and bypass the firewall
        // entirely. Fail this attempt (and retry) if IPv6 setup throws.
        builder.addAddress("fd00:1:fd00:1::1", 128)
        builder.addRoute("::", 0)

        // Force blocked packages into the VPN interface so their traffic is trapped & blocked
        packagesToBlock.forEach { pkg ->
            try {
                builder.addAllowedApplication(pkg)
            } catch (e: PackageManager.NameNotFoundException) {
                // Package uninstalled
            }
        }

        vpnInterface?.close()
        vpnInterface = builder.establish() ?: return false

        lastEstablishAt = System.currentTimeMillis()
        packetEngine?.start(vpnInterface!!)
        ConnectionLogger.setActive(true)

        prefs.setVpnActive(true)
        VpnController.updateState(VpnState.Running())
        Log.d(TAG, "VPN established. Trapped ${packagesToBlock.size} packages in VPN block filter.")
        return true
    }

    private fun stopFirewall() {
        serviceScope.launch {
            try {
                packetEngine?.stop()
                vpnInterface?.close()
                vpnInterface = null
                ConnectionLogger.setActive(false)
                PreferencesRepository(applicationContext).setVpnActive(false)
            } catch (e: Exception) {
                Log.e(TAG, "Error shutting down VPN", e)
            } finally {
                VpnController.updateState(VpnState.Stopped)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    override fun onRevoke() {
        stopFirewall()
        super.onRevoke()
    }

    private fun startForegroundServiceNotification() {
        val notification = createNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.vpn_service_notification_channel),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.vpn_service_subtext)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.vpn_service_active))
            .setContentText(getString(R.string.vpn_service_subtext))
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onDestroy() {
        stopFirewall()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.rinaroute.firewall.action.START"
        const val ACTION_STOP = "com.rinaroute.firewall.action.STOP"
        const val ACTION_RELOAD = "com.rinaroute.firewall.action.RELOAD"

        private const val CHANNEL_ID = "rina_vpn_channel"
        private const val NOTIFICATION_ID = 1001
        private const val TAG = "FirewallVpnService"

        private const val ESTABLISH_ATTEMPTS = 3
        private const val ESTABLISH_BACKOFF_MS = 1000L
        private const val TUN_REVIVE_DELAY_MS = 500L
        private const val SHORT_SESSION_MS = 2000L
        private const val MAX_SHORT_LIVED_SESSIONS = 5
    }
}
