package com.rinaroute.firewall.ui.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rinaroute.firewall.ui.components.SectionLabel
import com.rinaroute.firewall.ui.components.tactileClick
import com.rinaroute.firewall.ui.theme.rinaColors

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel()
) {
    val c = rinaColors()
    val firewallMode by viewModel.firewallMode.collectAsState()
    val autoStartBoot by viewModel.autoStartBoot.collectAsState()
    val context = LocalContext.current

    var showResetDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // ── Firewall Mode ──
        SectionLabel(text = "FIREWALL MODE", modifier = Modifier.padding(bottom = 6.dp))
        GroupCard {
            ModeRadioRow(
                title = "Block Selected Applications",
                description = "Allow internet for all apps except those marked blocked.",
                selected = firewallMode == "BLOCK_SELECTED",
                onClick = { viewModel.setFirewallMode("BLOCK_SELECTED") }
            )
            CardDivider()
            ModeRadioRow(
                title = "Allow Selected Applications Only",
                description = "Strict mode. Deny all apps except those explicitly allowed.",
                selected = firewallMode == "ALLOW_SELECTED",
                onClick = { viewModel.setFirewallMode("ALLOW_SELECTED") }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // ── Network & Startup ──
        SectionLabel(text = "NETWORK & STARTUP", modifier = Modifier.padding(bottom = 6.dp))
        GroupCard {
            IconActionRow(
                icon = Icons.Default.Security,
                iconTint = c.emerald,
                iconBg = c.emeraldSoft,
                title = "Enable Always-On Protection",
                description = "Set Rina Route as Always-on VPN with \"Block connections without VPN\"",
                onClick = { context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS)) }
            )
            CardDivider()
            IconSwitchRow(
                icon = Icons.Default.PowerSettingsNew,
                iconTint = c.emerald,
                iconBg = c.emeraldSoft,
                title = "Auto-Start on Boot",
                description = "Launch firewall when device boots",
                checked = autoStartBoot,
                onCheckedChange = { viewModel.setAutoStartBoot(it) }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // ── Maintenance ──
        SectionLabel(text = "MAINTENANCE", modifier = Modifier.padding(bottom = 6.dp))
        GroupCard {
            IconActionRow(
                icon = Icons.Default.DeleteSweep,
                iconTint = c.rose,
                iconBg = c.roseSoft,
                title = "Clear Logs & Counters",
                description = "Reset active telemetry stats",
                onClick = { viewModel.clearStatsAndLogs() }
            )
            CardDivider()
            IconActionRow(
                icon = Icons.Default.Autorenew,
                iconTint = c.emerald,
                iconBg = c.emeraldSoft,
                title = "Reset App Rules",
                description = "Restore default allow/block rules",
                onClick = { showResetDialog = true }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // ── Version card ──
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = c.surface,
            border = BorderStroke(1.dp, c.hairline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconTile(
                    icon = Icons.Default.Info,
                    tint = c.emerald,
                    bg = c.emeraldSoft
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Rina Router v1.0.0",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary
                    )
                    Text(
                        text = "Local VPN App-Level Firewall",
                        fontSize = 10.5.sp,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = c.surface,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            title = { Text("Reset Firewall Rules?") },
            text = { Text("This will delete all custom package allow/block rules. Are you sure?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetAllRules()
                    showResetDialog = false
                }) {
                    Text("Reset", color = c.rose)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", color = c.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun GroupCard(content: @Composable () -> Unit) {
    val c = rinaColors()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = c.surface,
        border = BorderStroke(1.dp, c.hairline)
    ) {
        Column { content() }
    }
}

@Composable
private fun CardDivider() {
    val c = rinaColors()
    HorizontalDivider(color = c.hairline)
}

/** 32dp rounded icon tile used by every settings row. */
@Composable
private fun IconTile(
    icon: ImageVector,
    tint: Color,
    bg: Color
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun ModeRadioRow(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = rinaColors()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClick(onClick)
            .padding(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .border(
                    width = 2.dp,
                    color = if (selected) c.emerald else c.textSecondary.copy(alpha = 0.4f),
                    shape = CircleShape
                )
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(c.emerald)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary
            )
            Text(
                text = description,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                color = c.textSecondary,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun IconActionRow(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    val c = rinaColors()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClick(onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(icon = icon, tint = iconTint, bg = iconBg)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = description,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                color = c.textSecondary,
                modifier = Modifier.padding(top = 1.dp)
            )
        }
    }
}

@Composable
private fun IconSwitchRow(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val c = rinaColors()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClick { onCheckedChange(!checked) }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(icon = icon, tint = iconTint, bg = iconBg)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = description,
                fontSize = 11.sp,
                color = c.textSecondary,
                modifier = Modifier.padding(top = 1.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = c.emerald,
                checkedBorderColor = c.emerald,
                uncheckedThumbColor = c.textPrimary,
                uncheckedTrackColor = c.subtle,
                uncheckedBorderColor = c.hairline
            )
        )
    }
}
