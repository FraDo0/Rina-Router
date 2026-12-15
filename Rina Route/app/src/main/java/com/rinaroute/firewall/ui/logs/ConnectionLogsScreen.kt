package com.rinaroute.firewall.ui.logs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rinaroute.firewall.firewall.ConnectionLog
import com.rinaroute.firewall.ui.components.PacketCard
import com.rinaroute.firewall.ui.components.PacketDetailSheet
import com.rinaroute.firewall.ui.dashboard.PulsingDot
import com.rinaroute.firewall.ui.components.SearchBar
import com.rinaroute.firewall.ui.components.FilterPill
import com.rinaroute.firewall.ui.components.tactileClick
import com.rinaroute.firewall.ui.theme.rinaColors
import com.rinaroute.firewall.vpn.VpnController
import com.rinaroute.firewall.vpn.VpnState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConnectionLogsScreen(
    viewModel: ConnectionLogsViewModel = viewModel()
) {
    val c = rinaColors()
    val logs by viewModel.logs.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val filter by viewModel.selectedFilter.collectAsState()
    val isLive by viewModel.isLive.collectAsState()
    val vpnState by VpnController.vpnState.collectAsState()
    val isRunning = vpnState is VpnState.Running

    var sheetLog by remember { mutableStateOf<ConnectionLog?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Header & stream controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Connection Logs",
                fontSize = 15.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.2).sp,
                color = c.textPrimary,
                modifier = Modifier.weight(1f)
            )

            // LIVE / PAUSED toggle
            Surface(
                modifier = Modifier.tactileClick { viewModel.toggleLiveStream() },
                shape = CircleShape,
                color = if (isLive) c.emeraldSoft else c.surface,
                border = BorderStroke(
                    1.dp,
                    if (isLive) c.emerald.copy(alpha = 0.25f) else c.hairline
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isLive) {
                        PulsingDot(color = c.emerald, modifier = Modifier.size(6.dp))
                    } else {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(c.textSecondary)
                        )
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isLive) "LIVE" else "PAUSED",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = if (isLive) c.emerald else c.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = { viewModel.clearLogs() },
                modifier = Modifier.size(36.dp),
                colors = IconButtonDefaults.iconButtonColors(contentColor = c.textSecondary)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Clear logs",
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        SearchBar(
            query = searchQuery,
            onQueryChange = { viewModel.searchQuery.value = it },
            placeholder = "Search app, package, or IP..."
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Wrapping filter chips
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LogFilter.values().forEach { f ->
                FilterPill(
                    label = when (f) {
                        LogFilter.ALL -> "All"
                        LogFilter.BLOCKED -> "Blocked"
                        LogFilter.ALLOWED -> "Allowed"
                        LogFilter.IPV6 -> "IPv6"
                        LogFilter.TCP -> "TCP"
                    },
                    isActive = filter == f,
                    onClick = { viewModel.selectedFilter.value = f }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (logs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = c.surface,
                    border = BorderStroke(1.dp, c.hairline)
                ) {
                    Text(
                        text = when {
                            !isRunning -> "Arm the shield to start capturing traffic."
                            isLive -> "No packets match active filter."
                            else -> "Live packet capture paused."
                        },
                        modifier = Modifier
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        fontSize = 12.5.sp,
                        color = c.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(logs, key = { it.id }) { log ->
                    PacketCard(log = log, onClick = { sheetLog = log })
                }

                item {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    sheetLog?.let { log ->
        PacketDetailSheet(
            log = log,
            appIcon = null,
            appIsAllowed = log.isAllowed,
            onToggleRule = { allowed ->
                if (!log.packageName.startsWith("uid_")) {
                    viewModel.setAppAllowed(log.packageName, allowed)
                }
                sheetLog = null
            },
            onDismiss = { sheetLog = null }
        )
    }
}
