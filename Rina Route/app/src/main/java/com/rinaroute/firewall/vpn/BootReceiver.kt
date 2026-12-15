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
            // goAsync keeps the process alive until the async pref read and
            // service start finish, instead of letting the receiver die first.
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val prefs = PreferencesRepository(context)
                    val autoStart = prefs.autoStartOnBootFlow.first()
                    val wasActive = prefs.isVpnActiveFlow.first()
                    if (autoStart || wasActive) {
                        VpnController.startVpn(context)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
