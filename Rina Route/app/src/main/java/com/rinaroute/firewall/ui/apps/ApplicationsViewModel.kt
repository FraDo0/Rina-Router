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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppFilter {
    ALL, USER, SYSTEM, BLOCKED, ALLOWED
}

data class AppRuleItem(
    val app: InstalledApp,
    val isAllowed: Boolean
)

data class AppFilterCounts(
    val all: Int = 0,
    val user: Int = 0,
    val system: Int = 0,
    val blocked: Int = 0,
    val allowed: Int = 0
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

    /** Counts for the filter chips, always over the full (unfiltered) list. */
    val filterCounts: StateFlow<AppFilterCounts> = combine(
        _installedApps,
        dbRulesFlow,
        modeFlow
    ) { apps, dbRules, modeString ->
        val mode = if (modeString == "ALLOW_SELECTED") FirewallMode.ALLOW_SELECTED else FirewallMode.BLOCK_SELECTED
        val dbRulesMap = dbRules.associateBy { it.packageName }

        var user = 0
        var system = 0
        var blocked = 0
        var allowed = 0
        apps.forEach { installedApp ->
            val isAllowed = appRuleManager.isPackageAllowed(installedApp.packageName, dbRulesMap, mode)
            if (installedApp.isSystemApp) system++ else user++
            if (isAllowed) allowed++ else blocked++
        }
        AppFilterCounts(all = apps.size, user = user, system = system, blocked = blocked, allowed = allowed)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppFilterCounts()
    )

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

    fun allowAll() {
        viewModelScope.launch(Dispatchers.IO) {
            val rules = _installedApps.value.map {
                FirewallRuleEntity(packageName = it.packageName, isAllowed = true)
            }
            firewallDao.insertOrUpdateRules(rules)
            VpnController.reloadRules(getApplication())
        }
    }

    fun blockAll() {
        viewModelScope.launch(Dispatchers.IO) {
            val rules = _installedApps.value.map {
                FirewallRuleEntity(packageName = it.packageName, isAllowed = false)
            }
            firewallDao.insertOrUpdateRules(rules)
            VpnController.reloadRules(getApplication())
        }
    }
}
