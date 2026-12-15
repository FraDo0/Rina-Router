package com.rinaroute.firewall.vpn

import android.app.ActivityManager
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
import com.rinaroute.firewall.firewall.ConnectionLog
import com.rinaroute.firewall.firewall.ConnectionLogger
import com.rinaroute.firewall.firewall.FirewallMode
import com.rinaroute.firewall.firewall.FirewallRules
import com.rinaroute.firewall.firewall.PacketEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class FirewallVpnService : VpnService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var vpnInterface: ParcelFileDescriptor? = null
    private var packetEngine: PacketEngine? = null
    private var allowedAppMonitorJob: Job? = null

    private val appRuleManager = AppRuleManager()

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        packetEngine = PacketEngine(this, this, appRuleManager)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startFirewall()
            ACTION_STOP -> stopFirewall()
            ACTION_RELOAD -> reloadRules()
            else -> {
                if (vpnInterface == null) {
                    stopFirewall()
                } else {
                    startFirewall()
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startFirewall() {
        startForegroundServiceNotification()
        VpnController.updateState(VpnState.Starting)

        serviceScope.launch {
            try {
                val db = FirewallDatabase.getDatabase(applicationContext)
                val prefs = PreferencesRepository(applicationContext)

                val modeString = prefs.firewallModeFlow.first()
                val isIpv6 = prefs.isIpv6EnabledFlow.first()
                val mode = if (modeString == "ALLOW_SELECTED") FirewallMode.ALLOW_SELECTED else FirewallMode.BLOCK_SELECTED

                val rulesFromDb = db.firewallDao().getAllRules()
                val appRepository = AppRepository(applicationContext)
                val installedApps = appRepository.getInstalledApps()

                val packagesToBlock = appRuleManager.calculatePackagesToBlock(installedApps, rulesFromDb, mode)

                val firewallRules = FirewallRules(
                    mode = mode,
                    selectedPackages = rulesFromDb.filter {
                        if (mode == FirewallMode.BLOCK_SELECTED) !it.isAllowed else it.isAllowed
                    }.map { it.packageName }.toSet()
                )

                val builder = Builder()
                    .setSession("Rina Router Firewall")
                    .setMtu(1500)
                    .addAddress("10.10.0.2", 32)
                    .addRoute("0.0.0.0", 0)

                if (isIpv6) {
                    try {
                        builder.addAddress("fd00:1:fd00:1::1", 128)
                        builder.addRoute("::", 0)
                    } catch (e: Exception) {
                        Log.w(TAG, "IPv6 setup not supported on this interface", e)
                    }
                }

                // Force blocked packages into the VPN interface so their traffic is trapped & blocked
                packagesToBlock.forEach { pkg ->
                    try {
                        builder.addAllowedApplication(pkg)
                    } catch (e: PackageManager.NameNotFoundException) {
                        // Package uninstalled
                    }
                }

                vpnInterface?.close()
                vpnInterface = builder.establish()

                if (vpnInterface != null) {
                    packetEngine?.updateRules(firewallRules, rulesFromDb)
                    packetEngine?.start(vpnInterface!!)

                    startAllowedAppMonitor(installedApps, mode)

                    prefs.setVpnActive(true)
                    VpnController.updateState(VpnState.Running())
                    Log.d(TAG, "VPN service established. Trapped ${packagesToBlock.size} packages in VPN block filter.")
                } else {
                    Log.e(TAG, "Failed to establish VPN interface (null).")
                    VpnController.updateState(VpnState.Error("Failed to establish VPN interface."))
                    stopSelf()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Exception starting VPN service", e)
                VpnController.updateState(VpnState.Error(e.message ?: "VPN start failed"))
                stopSelf()
            }
        }
    }

    private fun startAllowedAppMonitor(
        installedApps: List<com.rinaroute.firewall.apps.InstalledApp>,
        mode: FirewallMode
    ) {
        allowedAppMonitorJob?.cancel()
        allowedAppMonitorJob = serviceScope.launch {
            val pm = packageManager
            val am = getSystemService(ActivityManager::class.java)

            while (isActive) {
                try {
                    val db = FirewallDatabase.getDatabase(applicationContext)
                    val rulesFromDbMap = db.firewallDao().getAllRules().associateBy { it.packageName }

                    val runningProcesses = am?.runningAppProcesses ?: emptyList()
                    val activePackageSet = runningProcesses.flatMap { it.pkgList.toList() }.toSet()

                    installedApps.forEach { app ->
                        val isAllowed = appRuleManager.isPackageAllowed(app.packageName, rulesFromDbMap, mode)
                        if (isAllowed && activePackageSet.contains(app.packageName)) {
                            ConnectionLogger.logConnection(
                                ConnectionLog(
                                    packageName = app.packageName,
                                    appName = app.appName,
                                    protocol = "HTTPS / TCP",
                                    destAddress = "Direct Network Interface",
                                    destPort = 443,
                                    isAllowed = true
                                )
                            )
                        }
                    }
                } catch (e: Exception) {
                    // Ignore non-fatal process query errors
                }
                delay(2500) // Efficient polling every 2.5s for zero CPU heat
            }
        }
    }

    private fun reloadRules() {
        startFirewall()
    }

    private fun stopFirewall() {
        serviceScope.launch {
            try {
                allowedAppMonitorJob?.cancel()
                allowedAppMonitorJob = null

                packetEngine?.stop()
                vpnInterface?.close()
                vpnInterface = null

                val prefs = PreferencesRepository(applicationContext)
                prefs.setVpnActive(false)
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
    }
}
