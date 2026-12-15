package com.rinaroute.firewall.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "firewall_settings")

class PreferencesRepository(private val context: Context) {

    companion object {
        val KEY_FIREWALL_MODE = stringPreferencesKey("firewall_mode") // "BLOCK_SELECTED" or "ALLOW_SELECTED"
        val KEY_VPN_ACTIVE = booleanPreferencesKey("vpn_active")
        val KEY_IPV6_ENABLED = booleanPreferencesKey("ipv6_enabled")
        val KEY_BLOCK_SYSTEM_APPS = booleanPreferencesKey("block_system_apps_default")
        val KEY_AUTO_START_BOOT = booleanPreferencesKey("auto_start_boot")
        val KEY_LOG_BLOCKED_ONLY = booleanPreferencesKey("log_blocked_only")
    }

    val firewallModeFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_FIREWALL_MODE] ?: "BLOCK_SELECTED"
    }

    val isVpnActiveFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_VPN_ACTIVE] ?: false
    }

    val isIpv6EnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_IPV6_ENABLED] ?: true
    }

    val autoStartOnBootFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_AUTO_START_BOOT] ?: false
    }

    val logBlockedOnlyFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_LOG_BLOCKED_ONLY] ?: false
    }

    suspend fun setFirewallMode(mode: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_FIREWALL_MODE] = mode
        }
    }

    suspend fun setVpnActive(active: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_VPN_ACTIVE] = active
        }
    }

    suspend fun setIpv6Enabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_IPV6_ENABLED] = enabled
        }
    }

    suspend fun setAutoStartOnBoot(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AUTO_START_BOOT] = enabled
        }
    }

    suspend fun setLogBlockedOnly(blockedOnly: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LOG_BLOCKED_ONLY] = blockedOnly
        }
    }
}
