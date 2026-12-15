package com.rinaroute.firewall.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rinaroute.firewall.RinaApplication
import com.rinaroute.firewall.data.FirewallRuleEntity
import com.rinaroute.firewall.firewall.ConnectionLogger
import com.rinaroute.firewall.vpn.VpnController
import com.rinaroute.firewall.vpn.VpnState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RinaApplication
    val vpnState: StateFlow<VpnState> = VpnController.vpnState

    val modeFlow = app.preferencesRepository.firewallModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "BLOCK_SELECTED")

    val totalConnections = ConnectionLogger.totalConnections
    val blockedConnections = ConnectionLogger.blockedConnections
    val allowedConnections = ConnectionLogger.allowedConnections
    val recentLogs = ConnectionLogger.logsState

    // Rolling packet-velocity history for the dashboard sparkline,
    // sampled from the monotonic total every 1.75s like the prototype.
    private val _sparkHistory = MutableStateFlow(List(SPARK_POINTS) { 0 })
    val sparkHistory: StateFlow<List<Int>> = _sparkHistory

    init {
        viewModelScope.launch {
            var lastTotal = ConnectionLogger.totalConnections.value
            while (isActive) {
                delay(SPARK_INTERVAL_MS)
                val now = ConnectionLogger.totalConnections.value
                val rate = (now - lastTotal).toInt().coerceIn(0, 60)
                lastTotal = now
                _sparkHistory.value = (_sparkHistory.value + rate).takeLast(SPARK_POINTS)
            }
        }
    }

    fun stopVpn() {
        val context = getApplication<Application>().applicationContext
        VpnController.stopVpn(context)
    }

    fun resetStats() {
        ConnectionLogger.resetStats()
    }

    fun setFirewallMode(mode: String) {
        viewModelScope.launch {
            app.preferencesRepository.setFirewallMode(mode)
            VpnController.reloadRules(getApplication())
        }
    }

    fun setAppAllowed(packageName: String, allowed: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            app.firewallDatabase.firewallDao().insertOrUpdateRule(
                FirewallRuleEntity(packageName = packageName, isAllowed = allowed)
            )
            VpnController.reloadRules(getApplication())
        }
    }

    companion object {
        private const val SPARK_POINTS = 15
        private const val SPARK_INTERVAL_MS = 1750L
    }
}
