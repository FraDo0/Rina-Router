package com.rinaroute.firewall.firewall

import com.rinaroute.firewall.apps.InstalledApp
import com.rinaroute.firewall.data.FirewallRuleEntity

class AppRuleManager {

    /**
     * Calculates which packages MUST be routed into the VPN dead-end interface to block their internet access.
     */
    fun calculatePackagesToBlock(
        allInstalledApps: List<InstalledApp>,
        dbRules: List<FirewallRuleEntity>,
        mode: FirewallMode
    ): Set<String> {
        val allPackageNames = allInstalledApps.map { it.packageName }.toSet()
        val dbRulesMap = dbRules.associateBy { it.packageName }

        return when (mode) {
            FirewallMode.BLOCK_SELECTED -> {
                // In Block Selected mode: block only packages explicitly set to isAllowed == false
                allPackageNames.filter { pkg ->
                    val rule = dbRulesMap[pkg]
                    rule != null && !rule.isAllowed
                }.toSet()
            }
            FirewallMode.ALLOW_SELECTED -> {
                // In Allow Selected mode: block all packages EXCEPT those explicitly set to isAllowed == true
                allPackageNames.filter { pkg ->
                    val rule = dbRulesMap[pkg]
                    rule == null || !rule.isAllowed
                }.toSet()
            }
        }
    }

    /**
     * Determines whether a package is allowed to connect based on DB rules and mode.
     */
    fun isPackageAllowed(
        packageName: String,
        dbRulesMap: Map<String, FirewallRuleEntity>,
        mode: FirewallMode
    ): Boolean {
        val rule = dbRulesMap[packageName]
        return when (mode) {
            FirewallMode.BLOCK_SELECTED -> {
                rule?.isAllowed ?: true
            }
            FirewallMode.ALLOW_SELECTED -> {
                rule?.isAllowed ?: false
            }
        }
    }

    /**
     * Determines if a UID is allowed based on package mapping and mode.
     */
    fun isUidAllowed(
        uidPackages: List<String>,
        dbRulesMap: Map<String, FirewallRuleEntity>,
        mode: FirewallMode
    ): Boolean {
        if (uidPackages.isEmpty()) {
            return mode == FirewallMode.BLOCK_SELECTED
        }
        return uidPackages.any { isPackageAllowed(it, dbRulesMap, mode) }
    }
}
