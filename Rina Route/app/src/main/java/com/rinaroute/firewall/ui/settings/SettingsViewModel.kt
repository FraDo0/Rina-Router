package com.rinaroute.firewall.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rinaroute.firewall.RinaApplication
import com.rinaroute.firewall.firewall.ConnectionLogger
import com.rinaroute.firewall.vpn.VpnController
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RinaApplication
    private val prefs = app.preferencesRepository
    private val dao = app.firewallDatabase.firewallDao()

    val firewallMode = prefs.firewallModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "BLOCK_SELECTED")

    val isIpv6Enabled = prefs.isIpv6EnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val autoStartBoot = prefs.autoStartOnBootFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val logBlockedOnly = prefs.logBlockedOnlyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setFirewallMode(mode: String) {
        viewModelScope.launch {
            prefs.setFirewallMode(mode)
            VpnController.reloadRules(getApplication())
        }
    }

    fun setIpv6Enabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setIpv6Enabled(enabled)
            VpnController.reloadRules(getApplication())
        }
    }

    fun setAutoStartBoot(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setAutoStartOnBoot(enabled)
        }
    }

    fun setLogBlockedOnly(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setLogBlockedOnly(enabled)
        }
    }

    fun resetAllRules() {
        viewModelScope.launch {
            dao.clearAllRules()
            VpnController.reloadRules(getApplication())
        }
    }

    fun clearStatsAndLogs() {
        ConnectionLogger.clearLogs()
        ConnectionLogger.resetStats()
    }
}
