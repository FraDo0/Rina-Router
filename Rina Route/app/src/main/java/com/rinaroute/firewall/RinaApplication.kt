package com.rinaroute.firewall

import android.app.Application
import com.rinaroute.firewall.apps.AppRepository
import com.rinaroute.firewall.data.FirewallDatabase
import com.rinaroute.firewall.data.PreferencesRepository

class RinaApplication : Application() {

    lateinit var appRepository: AppRepository
        private set

    lateinit var firewallDatabase: FirewallDatabase
        private set

    lateinit var preferencesRepository: PreferencesRepository
        private set

    override fun onCreate() {
        super.onCreate()
        appRepository = AppRepository(this)
        firewallDatabase = FirewallDatabase.getDatabase(this)
        preferencesRepository = PreferencesRepository(this)
    }
}
