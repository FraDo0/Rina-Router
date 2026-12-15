package com.rinaroute.firewall.vpn

sealed class VpnState {
    object Stopped : VpnState()
    object Starting : VpnState()
    data class Running(val startTimeMillis: Long = System.currentTimeMillis()) : VpnState()
    data class Error(val message: String) : VpnState()
}
