package com.rinaroute.firewall.firewall

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.coroutines.coroutineContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedDeque
import java.util.concurrent.ConcurrentLinkedQueue

object ConnectionLogger {

    private const val MAX_LOG_CAPACITY = 300
    private val queue = ConcurrentLinkedDeque<ConnectionLog>()

    private val _logsState = MutableStateFlow<List<ConnectionLog>>(emptyList())
    val logsState: StateFlow<List<ConnectionLog>> = _logsState.asStateFlow()

    private val _totalConnections = MutableStateFlow(0L)
    val totalConnections: StateFlow<Long> = _totalConnections.asStateFlow()

    private val _blockedConnections = MutableStateFlow(0L)
    val blockedConnections: StateFlow<Long> = _blockedConnections.asStateFlow()

    private val _allowedConnections = MutableStateFlow(0L)
    val allowedConnections: StateFlow<Long> = _allowedConnections.asStateFlow()

    // Deduplicate identical packet flows within a short window to prevent UI stutter
    private val activeFlows = ConcurrentHashMap<String, Long>()
    private const val FLOW_COOL_DOWN_MS = 800L
    private const val MAX_ACTIVE_FLOWS = 800

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var updateJob: Job? = null
    private val pendingLogs = ConcurrentLinkedQueue<ConnectionLog>()

    /**
     * Runs the batch emitter only while the firewall is active so the loop
     * does not keep polling (and burning battery) after the VPN stops.
     */
    fun setActive(active: Boolean) {
        if (active) {
            if (updateJob?.isActive != true) {
                updateJob = scope.launch { runBatchEmitter() }
            }
        } else {
            updateJob?.cancel()
            updateJob = null
        }
    }

    private suspend fun runBatchEmitter() {
        while (coroutineContext.isActive) {
            delay(150) // Emit UI updates every 150ms for smooth 60fps rendering
            if (pendingLogs.isNotEmpty()) {
                var newTotal = 0L
                var newBlocked = 0L
                var newAllowed = 0L

                while (pendingLogs.isNotEmpty()) {
                    val log = pendingLogs.poll() ?: break
                    queue.addFirst(log)
                    while (queue.size > MAX_LOG_CAPACITY) {
                        queue.removeLast()
                    }
                    newTotal++
                    if (log.isAllowed) newAllowed++ else newBlocked++
                }

                _totalConnections.value += newTotal
                _blockedConnections.value += newBlocked
                _allowedConnections.value += newAllowed
                _logsState.value = queue.toList()
            }
        }
    }

    fun logConnection(log: ConnectionLog) {
        val flowKey = "${log.packageName}:${log.destAddress}:${log.destPort}:${log.protocol}:${log.isAllowed}"
        val now = System.currentTimeMillis()
        val lastLogged = activeFlows[flowKey] ?: 0L

        if (now - lastLogged > FLOW_COOL_DOWN_MS) {
            activeFlows[flowKey] = now
            if (activeFlows.size > MAX_ACTIVE_FLOWS) {
                // Evict only entries past their cooldown instead of clearing
                // everything, which caused bursts of duplicate log rows.
                activeFlows.entries.removeIf { now - it.value > FLOW_COOL_DOWN_MS }
            }
            pendingLogs.add(log)
        }
    }

    fun clearLogs() {
        queue.clear()
        pendingLogs.clear()
        activeFlows.clear()
        _logsState.value = emptyList()
    }

    fun resetStats() {
        _totalConnections.value = 0L
        _blockedConnections.value = 0L
        _allowedConnections.value = 0L
    }
}
