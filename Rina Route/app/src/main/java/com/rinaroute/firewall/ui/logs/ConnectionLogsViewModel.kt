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

enum class LogFilter(val displayName: String) {
    ALL("All"),
    BLOCKED("Blocked"),
    ALLOWED("Allowed"),
    IPV6("IPv6"),
    TCP("TCP")
}

class ConnectionLogsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RinaApplication

    val searchQuery = MutableStateFlow("")
    val selectedFilter = MutableStateFlow(LogFilter.ALL)
    val liveStream = MutableStateFlow(true)

    val logs: StateFlow<List<ConnectionLog>> = combine(
        ConnectionLogger.logsState,
        searchQuery,
        selectedFilter
    ) { logList, query, filter ->
        logList.filter { log ->
            val matchesQuery = query.isEmpty() ||
                    log.appName.contains(query, ignoreCase = true) ||
                    log.packageName.contains(query, ignoreCase = true) ||
                    log.destAddress.contains(query, ignoreCase = true)

            val matchesFilter = when (filter) {
                LogFilter.ALL -> true
                LogFilter.BLOCKED -> !log.isAllowed
                LogFilter.ALLOWED -> log.isAllowed
                LogFilter.IPV6 -> log.destAddress.contains(":")
                LogFilter.TCP -> log.protocol == "TCP"
            }

            matchesQuery && matchesFilter
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun toggleLiveStream() {
        liveStream.value = !liveStream.value
    }

    fun togglePackageRule(packageName: String, currentAllowed: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            app.firewallDatabase.firewallDao().insertOrUpdateRule(
                FirewallRuleEntity(packageName = packageName, isAllowed = !currentAllowed)
            )
            VpnController.reloadRules(getApplication())
        }
    }

    fun clearLogs() {
        ConnectionLogger.clearLogs()
    }
}
