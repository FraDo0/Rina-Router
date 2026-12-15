package com.rinaroute.firewall.ui.apps

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rinaroute.firewall.RinaApplication
import com.rinaroute.firewall.apps.InstalledApp
import com.rinaroute.firewall.data.FirewallRuleEntity
import com.rinaroute.firewall.firewall.AppRuleManager
import com.rinaroute.firewall.firewall.FirewallMode
import com.rinaroute.firewall.vpn.VpnController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppFilter {
    ALL, USER, SYSTEM, BLOCKED, ALLOWED
}

data class AppRuleItem(
    val app: InstalledApp,
    val isAllowed: Boolean
)

class ApplicationsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RinaApplication
    private val appRepository = app.appRepository
    private val firewallDao = app.firewallDatabase.firewallDao()
    private val preferencesRepository = app.preferencesRepository
    private val appRuleManager = AppRuleManager()

    private val _installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val searchQuery = MutableStateFlow("")
    val selectedFilter = MutableStateFlow(AppFilter.ALL)
    val isLoading = MutableStateFlow(true)

    val modeFlow = preferencesRepository.firewallModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "BLOCK_SELECTED")

    private val dbRulesFlow = firewallDao.getAllRulesFlow()

    // Effective rule state for every installed app (unfiltered) — feeds the
    // category counts shown on the filter chips.
    private val allItems: StateFlow<List<AppRuleItem>> = combine(
        _installedApps,
        dbRulesFlow,
        modeFlow
    ) { apps, dbRules, modeString ->
        val mode = if (modeString == "ALLOW_SELECTED") FirewallMode.ALLOW_SELECTED else FirewallMode.BLOCK_SELECTED
        val dbRulesMap = dbRules.associateBy { it.packageName }
        apps.map { installedApp ->
            AppRuleItem(
                installedApp,
                appRuleManager.isPackageAllowed(installedApp.packageName, dbRulesMap, mode)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categoryCounts: StateFlow<Map<AppFilter, Int>> = allItems
        .map { items ->
            mapOf(
                AppFilter.ALL to items.size,
                AppFilter.USER to items.count { !it.app.isSystemApp },
                AppFilter.SYSTEM to items.count { it.app.isSystemApp },
                AppFilter.BLOCKED to items.count { !it.isAllowed },
                AppFilter.ALLOWED to items.count { it.isAllowed }
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val appItems: StateFlow<List<AppRuleItem>> = combine(
        _installedApps,
        dbRulesFlow,
        modeFlow,
        searchQuery,
        selectedFilter
    ) { apps, dbRules, modeString, query, filter ->
        val mode = if (modeString == "ALLOW_SELECTED") FirewallMode.ALLOW_SELECTED else FirewallMode.BLOCK_SELECTED
        val dbRulesMap = dbRules.associateBy { it.packageName }

        val items = apps.map { installedApp ->
            val isAllowed = appRuleManager.isPackageAllowed(installedApp.packageName, dbRulesMap, mode)
            AppRuleItem(installedApp, isAllowed)
        }

        items.filter { item ->
            val matchesQuery = query.isEmpty() ||
                    item.app.appName.contains(query, ignoreCase = true) ||
                    item.app.packageName.contains(query, ignoreCase = true)

            val matchesFilter = when (filter) {
                AppFilter.ALL -> true
                AppFilter.USER -> !item.app.isSystemApp
                AppFilter.SYSTEM -> item.app.isSystemApp
                AppFilter.BLOCKED -> !item.isAllowed
                AppFilter.ALLOWED -> item.isAllowed
            }

            matchesQuery && matchesFilter
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadInstalledApps()
    }

    fun loadInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            isLoading.value = true
            val apps = appRepository.getInstalledApps()
            _installedApps.value = apps
            isLoading.value = false
        }
    }

    fun toggleAppAccess(packageName: String, newIsAllowed: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            firewallDao.insertOrUpdateRule(
                FirewallRuleEntity(packageName = packageName, isAllowed = newIsAllowed)
            )
            VpnController.reloadRules(getApplication())
        }
    }

    /** Applies to the currently filtered list, like the prototype's bulk actions. */
    fun allowAllFiltered() {
        setAllowedFor(appItems.value, true)
    }

    fun blockAllFiltered() {
        setAllowedFor(appItems.value, false)
    }

    private fun setAllowedFor(items: List<AppRuleItem>, allowed: Boolean) {
        if (items.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val rules = items.map {
                FirewallRuleEntity(packageName = it.app.packageName, isAllowed = allowed)
            }
            firewallDao.insertOrUpdateRules(rules)
            VpnController.reloadRules(getApplication())
        }
    }
}
