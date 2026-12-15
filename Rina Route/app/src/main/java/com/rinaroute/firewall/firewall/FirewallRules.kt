package com.rinaroute.firewall.firewall

enum class FirewallMode {
    BLOCK_SELECTED,
    ALLOW_SELECTED
}

data class FirewallRules(
    val mode: FirewallMode = FirewallMode.BLOCK_SELECTED,
    val selectedPackages: Set<String> = emptySet()
)
