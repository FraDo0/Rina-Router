package com.rinaroute.firewall.vpn

import android.content.Context
import android.content.Intent
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object VpnController {

    private val _vpnState = MutableStateFlow<VpnState>(VpnState.Stopped)
    val vpnState: StateFlow<VpnState> = _vpnState.asStateFlow()

    fun updateState(state: VpnState) {
        _vpnState.value = state
    }

    fun startVpn(context: Context) {
        updateState(VpnState.Starting)
        val intent = Intent(context, FirewallVpnService::class.java).apply {
            action = FirewallVpnService.ACTION_START
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    fun stopVpn(context: Context) {
        updateState(VpnState.Stopped)
        val intent = Intent(context, FirewallVpnService::class.java).apply {
            action = FirewallVpnService.ACTION_STOP
        }
        context.startService(intent)
    }

    fun reloadRules(context: Context) {
        if (_vpnState.value is VpnState.Running) {
            val intent = Intent(context, FirewallVpnService::class.java).apply {
                action = FirewallVpnService.ACTION_RELOAD
            }
            context.startService(intent)
        }
    }
}
