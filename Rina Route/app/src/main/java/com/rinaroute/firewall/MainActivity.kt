package com.rinaroute.firewall

import android.Manifest
import android.app.Activity
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import com.rinaroute.firewall.ui.MainScreen
import com.rinaroute.firewall.ui.theme.RinaRouteTheme
import com.rinaroute.firewall.vpn.VpnController

class MainActivity : ComponentActivity() {

    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            VpnController.startVpn(this)
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
            androidx.compose.runtime.remember { com.rinaroute.firewall.ui.theme.ThemeController.initialize(systemDark) }
            RinaRouteTheme {
                MainScreen(
                    onRequestVpnPermission = { requestVpnPermission() }
                )
            }
        }
    }

    fun requestVpnPermission() {
        val intent = VpnService.prepare(this)
        if (intent != null) {
            vpnPermissionLauncher.launch(intent)
        } else {
            VpnController.startVpn(this)
        }
    }
}
