package com.rinaroute.firewall.vpn

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rinaroute.firewall.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val prefs = PreferencesRepository(context)
            CoroutineScope(Dispatchers.IO).launch {
                val autoStart = prefs.autoStartOnBootFlow.first()
                val wasActive = prefs.isVpnActiveFlow.first()
                if (autoStart || wasActive) {
                    VpnController.startVpn(context)
                }
            }
        }
    }
}
