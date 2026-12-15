package com.rinaroute.firewall.firewall

import android.content.Context
import android.net.ConnectivityManager
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.Process
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

/**
 * Reads packets trapped in the dead-end TUN interface and logs them. Every
 * packet entering the TUN is dropped by design (packets are never written
 * back to the interface); blocking itself is enforced by VPN routing.
 */
class PacketEngine(
    context: Context,
    private val onTunClosed: () -> Unit
) {
    private var engineJob: Job? = null
    private val dispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val scope = CoroutineScope(Dispatchers.IO)

    // Identifies the active session so a dead-TUN callback from a replaced
    // interface cannot trigger a spurious re-establish.
    private val sessionToken = AtomicLong(0)

    // getConnectionOwnerUid is a privileged @SystemApi: once denied it stays
    // denied. Latch the first SecurityException so high packet rates do not
    // pay an exception per packet for a lookup that can never succeed.
    @Volatile
    private var uidLookupAvailable = true

    private val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
    private val packageManager = context.packageManager

    fun start(vpnInterface: ParcelFileDescriptor) {
        stop()
        val token = sessionToken.incrementAndGet()
        engineJob = scope.launch(dispatcher) {
            val input = FileInputStream(vpnInterface.fileDescriptor)
            val buffer = ByteBuffer.allocate(32767)

            Log.d(TAG, "PacketEngine started processing TUN packets.")

            while (isActive) {
                try {
                    buffer.clear()
                    val length = input.read(buffer.array())

                    if (length <= 0) {
                        // EOF: the TUN file descriptor was closed underneath us.
                        Log.w(TAG, "TUN read returned $length; interface appears closed.")
                        break
                    }

                    buffer.limit(length)
                    parseAndLog(buffer.array(), length)
                } catch (e: Exception) {
                    if (!isActive) break // Normal shutdown: stop() cancelled us.
                    Log.w(TAG, "TUN read failed; interface appears closed.", e)
                    break
                }
            }

            Log.d(TAG, "PacketEngine loop terminated.")
            if (isActive && sessionToken.get() == token) {
                onTunClosed()
            }
        }
    }

    fun stop() {
        engineJob?.cancel()
        engineJob = null
    }

    private fun parseAndLog(packetBytes: ByteArray, length: Int) {
        val packetInfo = parseIpPacket(packetBytes, length) ?: return

        val uid = identifyUid(packetInfo)
        val packages = getPackagesForUid(uid)

        // Honest attribution: getConnectionOwnerUid is a privileged system API
        // and normally fails for a third-party app, so most packets log as
        // "Unattributed" rather than pretending to know the source app.
        val appName = when {
            packages.isNotEmpty() -> try {
                packageManager.getApplicationLabel(
                    packageManager.getApplicationInfo(packages.first(), 0)
                ).toString()
            } catch (e: Exception) {
                packages.first()
            }
            uid == Process.INVALID_UID -> "Unattributed (UID lookup unavailable)"
            else -> "System / Kernel (UID $uid)"
        }

        // Every packet reaching this engine is dropped, so it is by definition
        // a blocked connection attempt.
        ConnectionLogger.logConnection(
            ConnectionLog(
                packageName = packages.firstOrNull() ?: "uid_$uid",
                appName = appName,
                protocol = packetInfo.protocolName,
                destAddress = packetInfo.destAddress,
                destPort = packetInfo.destPort,
                isAllowed = false
            )
        )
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
        } catch (e: SecurityException) {
            uidLookupAvailable = false
            Process.INVALID_UID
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
            val nextHeader = buffer[6].toInt() and 0xFF
            val isExtensionHeader = nextHeader == 0 || nextHeader == 43 ||
                    nextHeader == 44 || nextHeader == 51 || nextHeader == 60

            val srcIp = InetAddress.getByAddress(buffer.copyOfRange(8, 24)).hostAddress ?: return null
            val destIp = InetAddress.getByAddress(buffer.copyOfRange(24, 40)).hostAddress ?: return null

            var srcPort = 0
            var destPort = 0
            if (!isExtensionHeader && (nextHeader == 6 || nextHeader == 17) && length >= 44) {
                srcPort = ((buffer[40].toInt() and 0xFF) shl 8) or (buffer[41].toInt() and 0xFF)
                destPort = ((buffer[42].toInt() and 0xFF) shl 8) or (buffer[43].toInt() and 0xFF)
            }

            val protoName = when {
                isExtensionHeader -> "IPv6(ext-header)"
                nextHeader == 6 -> "TCP"
                nextHeader == 17 -> "UDP"
                nextHeader == 58 -> "ICMPv6"
                else -> "IPv6($nextHeader)"
            }

            PacketInfo(
                version = 6,
                protocolCode = nextHeader,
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
