package com.rinaroute.firewall.ui.logs

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rinaroute.firewall.RinaApplication
import com.rinaroute.firewall.data.FirewallRuleEntity
import com.rinaroute.firewall.firewall.ConnectionLog
import com.rinaroute.firewall.firewall.ConnectionLogger
import com.rinaroute.firewall.vpn.VpnController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LogFilter {
    ALL, BLOCKED, ALLOWED, IPV6, TCP
}

class ConnectionLogsViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = (application as RinaApplication).preferencesRepository

    val searchQuery = MutableStateFlow("")
    val selectedFilter = MutableStateFlow(LogFilter.ALL)
    val isLive = MutableStateFlow(true)

    // Snapshot frozen the moment live streaming pauses.
    @Volatile
    private var pausedSnapshot: List<ConnectionLog> = emptyList()

    val logs: StateFlow<List<ConnectionLog>> = combine(
        ConnectionLogger.logsState,
        prefs.logBlockedOnlyFlow,
        searchQuery,
        selectedFilter,
        isLive
    ) { logList, blockedOnly, query, filter, live ->
        val filtered = logList.filter { log ->
            // The "Log blocked connections only" setting actually filters here.
            if (blockedOnly && log.isAllowed) return@filter false

            val matchesFilter = when (filter) {
                LogFilter.ALL -> true
                LogFilter.BLOCKED -> !log.isAllowed
                LogFilter.ALLOWED -> log.isAllowed
                LogFilter.IPV6 -> log.destAddress.count { it == ':' } >= 2
                LogFilter.TCP -> log.protocol == "TCP"
            }
            if (!matchesFilter) return@filter false

            query.isEmpty() ||
                    log.appName.contains(query, ignoreCase = true) ||
                    log.packageName.contains(query, ignoreCase = true) ||
                    log.destAddress.contains(query, ignoreCase = true)
        }

        if (live) {
            pausedSnapshot = filtered
            filtered
        } else {
            pausedSnapshot
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun toggleLiveStream() {
        isLive.value = !isLive.value
    }

    /** Persists an allow/block rule straight from a packet detail sheet. */
    fun setAppAllowed(packageName: String, allowed: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            (getApplication<RinaApplication>())
                .firewallDatabase.firewallDao()
                .insertOrUpdateRule(
                    FirewallRuleEntity(packageName = packageName, isAllowed = allowed)
                )
            VpnController.reloadRules(getApplication())
        }
    }

    fun clearLogs() {
        ConnectionLogger.clearLogs()
        pausedSnapshot = emptyList()
    }
}
