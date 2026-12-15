package com.rinaroute.firewall.ui.dashboard

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rinaroute.firewall.firewall.ConnectionLog
import com.rinaroute.firewall.ui.components.PacketCard
import com.rinaroute.firewall.ui.components.PacketDetailSheet
import com.rinaroute.firewall.ui.components.StatusCard
import com.rinaroute.firewall.ui.components.tactileClick
import com.rinaroute.firewall.ui.theme.rinaColors
import java.util.Locale

private fun formatCount(value: Long): String = String.format(Locale.US, "%,d", value)

@Composable
fun DashboardScreen(
    onRequestVpnPermission: () -> Unit,
    onOpenLogs: () -> Unit,
    viewModel: DashboardViewModel = viewModel()
) {
    val c = rinaColors()
    val vpnState by viewModel.vpnState.collectAsState()
    val mode by viewModel.modeFlow.collectAsState()
    val totalRequests by viewModel.totalConnections.collectAsState()
    val blockedRequests by viewModel.blockedConnections.collectAsState()
    val allowedRequests by viewModel.allowedConnections.collectAsState()
    val recentLogs by viewModel.recentLogs.collectAsState()
    val sparkHistory by viewModel.sparkHistory.collectAsState()

    val isRunning = vpnState is com.rinaroute.firewall.vpn.VpnState.Running

    var sheetLog by remember { mutableStateOf<ConnectionLog?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))

            // Hero Shield Core & Live Sparkline Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(c.surface)
            ) {
                // Ambient emerald glow bleeding from the top-right corner
                Box(
                    modifier = Modifier
                        .offset(x = 60.dp, y = (-60).dp)
                        .size(160.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(c.emerald.copy(alpha = 0.15f), Color.Transparent)
                            )
                        )
                )

                StatusCard(
                    vpnState = vpnState,
                    sparkHistory = sparkHistory,
                    onToggleVpn = {
                        if (vpnState is com.rinaroute.firewall.vpn.VpnState.Running ||
                            vpnState is com.rinaroute.firewall.vpn.VpnState.Starting
                        ) {
                            viewModel.stopVpn()
                        } else {
                            onRequestVpnPermission()
                        }
                    },
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        item {
            // Asymmetric Bento Metrics Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BlockedTile(
                    blocked = blockedRequests,
                    total = totalRequests,
                    modifier = Modifier.weight(7f)
                )

                Column(
                    modifier = Modifier.weight(5f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SmallStatTile(
                        label = "Allowed",
                        value = formatCount(allowedRequests),
                        valueColor = c.emerald,
                        chipIcon = { tint ->
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(11.dp)
                            )
                        },
                        chipColor = c.emerald,
                        chipBg = c.emeraldSoft,
                        modifier = Modifier.weight(1f)
                    )
                    SmallStatTile(
                        label = "Total",
                        value = formatCount(totalRequests),
                        valueColor = c.textPrimary,
                        chipIcon = { tint ->
                            Icon(
                                imageVector = Icons.Default.Public,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(11.dp)
                            )
                        },
                        chipColor = c.sky,
                        chipBg = c.skySoft,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            // Protection Mode Segmented Pill
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = c.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, c.hairline)
            ) {
                Row(modifier = Modifier.padding(6.dp)) {
                    SegmentedModeButton(
                        label = "Block Selected",
                        icon = { tint ->
                            Icon(
                                imageVector = Icons.Default.Block,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        isActive = mode == "BLOCK_SELECTED",
                        onClick = { viewModel.setFirewallMode("BLOCK_SELECTED") },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    SegmentedModeButton(
                        label = "Allow Selected",
                        icon = { tint ->
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        isActive = mode == "ALLOW_SELECTED",
                        onClick = { viewModel.setFirewallMode("ALLOW_SELECTED") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            // Recent Attempts header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Attempts",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (isRunning) {
                    LiveTag()
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = "All Logs →",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.emerald,
                    modifier = Modifier.tactileClick(onOpenLogs)
                )
            }
        }

        if (recentLogs.isEmpty()) {
            item {
                EmptyStateCard(
                    text = if (isRunning) "Awaiting outbound network packets…" else "Arm the shield to start capturing traffic."
                )
            }
        } else {
            items(recentLogs.take(5), key = { it.id }) { log ->
                PacketCard(log = log, onClick = { sheetLog = log })
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    sheetLog?.let { log ->
        PacketDetailSheet(
            log = log,
            appIcon = null,
            appIsAllowed = log.isAllowed,
            onToggleRule = { allowed ->
                log.packageName.let { pkg ->
                    if (!pkg.startsWith("uid_")) {
                        viewModel.setAppAllowed(pkg, allowed)
                    }
                }
                sheetLog = null
            },
            onDismiss = { sheetLog = null }
        )
    }
}

@Composable
private fun BlockedTile(
    blocked: Long,
    total: Long,
    modifier: Modifier = Modifier
) {
    val c = rinaColors()
    val blockPct = if (total > 0) (blocked.toFloat() / total.toFloat()) else 0f
    val animatedPct by animateFloatAsState(
        targetValue = blockPct,
        animationSpec = tween(500),
        label = "ratioBar"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = c.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, c.hairline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(c.rose)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Blocked",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textSecondary,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = c.roseSoft
                ) {
                    Text(
                        text = "%.1f%%".format(Locale.US, blockPct * 100f),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = c.rose
                    )
                }
            }

            Text(
                text = formatCount(blocked),
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.3).sp,
                color = c.rose,
                modifier = Modifier.padding(vertical = 10.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Ratio bar: blocked (rose) vs allowed (emerald)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(c.elevated)
            ) {
                Box(
                    modifier = Modifier
                        .weight(animatedPct.coerceIn(0.005f, 1f))
                        .fillMaxSize()
                        .background(c.rose)
                )
                Box(
                    modifier = Modifier
                        .weight((1f - animatedPct).coerceIn(0.005f, 1f))
                        .fillMaxSize()
                        .background(c.emerald)
                )
            }
        }
    }
}

@Composable
private fun SmallStatTile(
    label: String,
    value: String,
    valueColor: Color,
    chipIcon: @Composable (Color) -> Unit,
    chipColor: Color,
    chipBg: Color,
    modifier: Modifier = Modifier
) {
    val c = rinaColors()
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = c.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, c.hairline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textSecondary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = chipBg,
                    modifier = Modifier.size(16.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) { chipIcon(chipColor) }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.2).sp,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SegmentedModeButton(
    label: String,
    icon: @Composable (Color) -> Unit,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = rinaColors()
    Surface(
        modifier = modifier.tactileClick(onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) c.emerald else Color.Transparent,
        shadowElevation = if (isActive) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.1).sp,
                color = if (isActive) Color.White else c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(4.dp))
            icon(if (isActive) Color.White else c.textSecondary)
        }
    }
}

@Composable
fun LiveTag() {
    val c = rinaColors()
    Surface(
        shape = CircleShape,
        color = c.emeraldSoft
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PulsingDot(color = c.emerald, modifier = Modifier.size(6.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "LIVE",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = c.emerald
            )
        }
    }
}

@Composable
fun PulsingDot(color: Color, modifier: Modifier = Modifier) {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "ping")
    val alpha by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = tween(800),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "pingAlpha"
    )
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(color)
            .alpha(alpha)
    )
}

@Composable
private fun EmptyStateCard(text: String) {
    val c = rinaColors()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = c.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, c.hairline)
    ) {
        Text(
            text = text,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp, horizontal = 16.dp),
            fontSize = 12.sp,
            color = c.textSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}
