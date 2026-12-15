package com.rinaroute.firewall.apps

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppRepository(private val context: Context) {

    companion object {
        // Full package scans (labels + icons for every installed app) are
        // expensive, and establish() can run several times in quick succession
        // (rule reloads, TUN revives, system restarts). Serve a short-lived
        // snapshot instead of rescanning on every attempt — repeated scans
        // showed up as CPU burn / device heat on ColorOS devices.
        @Volatile
        private var cachedApps: List<InstalledApp>? = null

        @Volatile
        private var cachedAt: Long = 0L

        private const val CACHE_TTL_MS = 30_000L
    }

    suspend fun getInstalledApps(): List<InstalledApp> {
        val now = System.currentTimeMillis()
        return cachedApps?.takeIf { now - cachedAt < CACHE_TTL_MS } ?: scanInstalledApps().also { fresh ->
            cachedApps = fresh
            cachedAt = now
        }
    }

    private suspend fun scanInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPackage = context.packageName

        val packages = try {
            pm.getInstalledApplications(PackageManager.GET_META_DATA)
        } catch (e: Exception) {
            emptyList()
        }

        packages
            .filter { it.packageName != selfPackage }
            .map { appInfo ->
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val label = try {
                    pm.getApplicationLabel(appInfo).toString()
                } catch (e: Exception) {
                    appInfo.packageName
                }
                val icon = try {
                    pm.getApplicationIcon(appInfo)
                } catch (e: Exception) {
                    null
                }

                InstalledApp(
                    packageName = appInfo.packageName,
                    appName = label,
                    isSystemApp = isSystem,
                    icon = icon,
                    uid = appInfo.uid,
                    isAllowed = true
                )
            }
            .sortedBy { it.appName.lowercase() }
    }
}
