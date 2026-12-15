package com.rinaroute.firewall.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rinaroute.firewall.ui.apps.ApplicationsScreen
import com.rinaroute.firewall.ui.components.tactileClick
import com.rinaroute.firewall.ui.dashboard.DashboardScreen
import com.rinaroute.firewall.ui.logs.ConnectionLogsScreen
import com.rinaroute.firewall.ui.settings.SettingsScreen
import com.rinaroute.firewall.ui.theme.RinaRouteTheme
import com.rinaroute.firewall.ui.theme.rinaColors
import com.rinaroute.firewall.vpn.VpnController
import com.rinaroute.firewall.vpn.VpnState

enum class NavigationTab(val title: String, val icon: ImageVector) {
    DASHBOARD("Dashboard", Icons.Default.Dashboard),
    APPS("Apps", Icons.Default.Apps),
    LOGS("Logs", Icons.Outlined.Article),
    SETTINGS("Settings", Icons.Default.Settings)
}

@Composable
fun MainScreen(
    onRequestVpnPermission: () -> Unit
) {
    // Obsidian <-> Emerald toggle; follows the system until the user flips it.
    val systemDark = isSystemInDarkTheme()
    var darkMode by rememberSaveable { mutableStateOf(systemDark) }

    RinaRouteTheme(darkTheme = darkMode) {
        val c = rinaColors()
        var selectedTab by remember { mutableStateOf(NavigationTab.DASHBOARD) }
        val vpnState by VpnController.vpnState.collectAsState()
        val isRunning = vpnState is VpnState.Running

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.canvas)
        ) {
            // Ambient background glows (top-left emerald, bottom-right rose)
            Box(
                modifier = Modifier
                    .offset(x = (-40).dp, y = (-60).dp)
                    .size(280.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(c.emerald.copy(alpha = if (c.isDark) 0.08f else 0.16f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 40.dp, y = 60.dp)
                    .size(280.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(c.rose.copy(alpha = if (c.isDark) 0.05f else 0.12f), Color.Transparent)
                        )
                    )
            )

            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // ── Glass header ──
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding(),
                    color = c.glass
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Router-node emblem
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(listOf(c.emerald, com.rinaroute.firewall.ui.theme.Teal600))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Text(
                            text = "Rina Router",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.2).sp,
                            color = c.textPrimary
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        // ON / OFF live pill
                        Surface(
                            shape = CircleShape,
                            color = if (isRunning) c.emeraldSoft else c.roseSoft,
                            border = BorderStroke(
                                1.dp,
                                (if (isRunning) c.emerald else c.rose).copy(alpha = 0.25f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isRunning) c.emerald else c.rose)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isRunning) "ON" else "OFF",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = if (isRunning) c.emerald else c.rose
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        // Theme toggle (Obsidian <-> Emerald)
                        Surface(
                            modifier = Modifier.tactileClick { darkMode = !darkMode },
                            shape = CircleShape,
                            color = c.elevated,
                            border = BorderStroke(1.dp, c.hairline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (darkMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                                    contentDescription = "Toggle theme",
                                    tint = c.emerald,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (darkMode) "Obsidian" else "Emerald",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = c.textPrimary
                                )
                            }
                        }
                    }
                }

                // ── Body ──
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    when (selectedTab) {
                        NavigationTab.DASHBOARD -> DashboardScreen(
                            onRequestVpnPermission = onRequestVpnPermission,
                            onOpenLogs = { selectedTab = NavigationTab.LOGS }
                        )
                        NavigationTab.APPS -> ApplicationsScreen()
                        NavigationTab.LOGS -> ConnectionLogsScreen()
                        NavigationTab.SETTINGS -> SettingsScreen()
                    }
                }

                // ── Floating glass dock ──
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = c.glass,
                        border = BorderStroke(1.dp, c.hairline),
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            NavigationTab.values().forEach { tab ->
                                DockButton(
                                    tab = tab,
                                    isActive = selectedTab == tab,
                                    onClick = { selectedTab = tab },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockButton(
    tab: NavigationTab,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = rinaColors()
    Surface(
        modifier = modifier.tactileClick(onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (isActive) c.emerald else Color.Transparent,
        shadowElevation = if (isActive) 2.dp else 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = tab.icon,
                contentDescription = tab.title,
                tint = if (isActive) Color.White else c.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = tab.title,
                fontSize = 10.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                letterSpacing = (-0.1).sp,
                color = if (isActive) Color.White else c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
