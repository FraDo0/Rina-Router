package com.rinaroute.firewall.firewall

import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.Process
import android.util.Log
import com.rinaroute.firewall.apps.AppRepository
import com.rinaroute.firewall.data.FirewallRuleEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.ByteBuffer
import java.util.concurrent.Executors

class PacketEngine(
    private val context: Context,
    private val vpnService: VpnService,
    private val appRuleManager: AppRuleManager = AppRuleManager()
) {
    private var engineJob: Job? = null
    private val dispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val scope = CoroutineScope(Dispatchers.IO)

    @Volatile
    private var currentRules: FirewallRules = FirewallRules()

    @Volatile
    private var currentDbRulesMap: Map<String, FirewallRuleEntity> = emptyMap()

    private val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
    private val packageManager = context.packageManager
    private val appRepository = AppRepository(context)

    fun updateRules(rules: FirewallRules, dbRulesList: List<FirewallRuleEntity> = emptyList()) {
        this.currentRules = rules
        this.currentDbRulesMap = dbRulesList.associateBy { it.packageName }
    }

    fun start(vpnInterface: ParcelFileDescriptor) {
        stop()
        engineJob = scope.launch(dispatcher) {
            val input = FileInputStream(vpnInterface.fileDescriptor)
            val buffer = ByteBuffer.allocate(32767)

            Log.d(TAG, "PacketEngine started processing TUN packets.")

            while (isActive) {
                try {
                    buffer.clear()
                    val length = try {
                        input.read(buffer.array())
                    } catch (e: Exception) {
                        -1
                    }

                    if (length <= 0) {
                        delay(20) // Yield CPU to prevent high CPU utilization and overheating
                        continue
                    }

                    buffer.limit(length)
                    val packetBytes = buffer.array()

                    val packetInfo = parseIpPacket(packetBytes, length)
                    if (packetInfo != null) {
                        evaluatePacket(packetInfo, length)
                        // Note: Do NOT write packets back to TUN file descriptor.
                        // Writing back to TUN causes a loop, high CPU spin and device overheating.
                        // Trapped packets in TUN are naturally dropped by the kernel.
                    }
                } catch (e: Exception) {
                    if (!isActive) break
                    delay(50)
                }
            }
            Log.d(TAG, "PacketEngine loop terminated.")
        }
    }

    fun stop() {
        engineJob?.cancel()
        engineJob = null
    }

    private suspend fun evaluatePacket(packetInfo: PacketInfo, packetLength: Int): Boolean {
        val uid = identifyUid(packetInfo)
        val packages = getPackagesForUid(uid)

        val isAllowed = appRuleManager.isUidAllowed(packages, currentDbRulesMap, currentRules.mode)

        val appName = if (packages.isNotEmpty()) {
            try {
                val appInfo = packageManager.getApplicationInfo(packages.first(), 0)
                packageManager.getApplicationLabel(appInfo).toString()
            } catch (e: Exception) {
                packages.first()
            }
        } else {
            "System / Kernel (UID $uid)"
        }

        ConnectionLogger.logConnection(
            ConnectionLog(
                packageName = packages.firstOrNull() ?: "uid_$uid",
                appName = appName,
                protocol = packetInfo.protocolName,
                destAddress = packetInfo.destAddress,
                destPort = packetInfo.destPort,
                isAllowed = isAllowed,
                bytes = packetLength.toLong()
            )
        )

        return isAllowed
    }

    private fun identifyUid(packetInfo: PacketInfo): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return Process.INVALID_UID
        }
        return try {
            val localSocket = InetSocketAddress(InetAddress.getByName(packetInfo.srcAddress), packetInfo.srcPort)
            val remoteSocket = InetSocketAddress(InetAddress.getByName(packetInfo.destAddress), packetInfo.destPort)
            connectivityManager.getConnectionOwnerUid(
                packetInfo.protocolCode,
                localSocket,
                remoteSocket
            )
        } catch (e: Exception) {
            Process.INVALID_UID
        }
    }

    private fun getPackagesForUid(uid: Int): List<String> {
        if (uid == Process.INVALID_UID) return emptyList()
        return try {
            packageManager.getPackagesForUid(uid)?.toList() ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun parseIpPacket(buffer: ByteArray, length: Int): PacketInfo? {
        if (length < 20) return null
        val version = (buffer[0].toInt() and 0xF0) shr 4

        return if (version == 4) {
            val headerLength = (buffer[0].toInt() and 0x0F) * 4
            val protocolCode = buffer[9].toInt() and 0xFF

            val srcIp = InetAddress.getByAddress(buffer.copyOfRange(12, 16)).hostAddress ?: return null
            val destIp = InetAddress.getByAddress(buffer.copyOfRange(16, 20)).hostAddress ?: return null

            var srcPort = 0
            var destPort = 0

            if ((protocolCode == 6 || protocolCode == 17) && length >= headerLength + 4) { // TCP or UDP
                srcPort = ((buffer[headerLength].toInt() and 0xFF) shl 8) or (buffer[headerLength + 1].toInt() and 0xFF)
                destPort = ((buffer[headerLength + 2].toInt() and 0xFF) shl 8) or (buffer[headerLength + 3].toInt() and 0xFF)
            }

            val protoName = when (protocolCode) {
                6 -> "TCP"
                17 -> "UDP"
                1 -> "ICMP"
                else -> "IP($protocolCode)"
            }

            PacketInfo(
                version = 4,
                protocolCode = protocolCode,
                protocolName = protoName,
                srcAddress = srcIp,
                srcPort = srcPort,
                destAddress = destIp,
                destPort = destPort
            )
        } else if (version == 6 && length >= 40) {
            val protocolCode = buffer[6].toInt() and 0xFF
            val srcIp = InetAddress.getByAddress(buffer.copyOfRange(8, 24)).hostAddress ?: return null
            val destIp = InetAddress.getByAddress(buffer.copyOfRange(24, 40)).hostAddress ?: return null

            var srcPort = 0
            var destPort = 0
            if ((protocolCode == 6 || protocolCode == 17) && length >= 44) {
                srcPort = ((buffer[40].toInt() and 0xFF) shl 8) or (buffer[41].toInt() and 0xFF)
                destPort = ((buffer[42].toInt() and 0xFF) shl 8) or (buffer[43].toInt() and 0xFF)
            }

            val protoName = when (protocolCode) {
                6 -> "TCP"
                17 -> "UDP"
                58 -> "ICMPv6"
                else -> "IPv6($protocolCode)"
            }

            PacketInfo(
                version = 6,
                protocolCode = protocolCode,
                protocolName = protoName,
                srcAddress = srcIp,
                srcPort = srcPort,
                destAddress = destIp,
                destPort = destPort
            )
        } else {
            null
        }
    }

    private data class PacketInfo(
        val version: Int,
        val protocolCode: Int,
        val protocolName: String,
        val srcAddress: String,
        val srcPort: Int,
        val destAddress: String,
        val destPort: Int
    )

    companion object {
        private const val TAG = "PacketEngine"
    }
}
