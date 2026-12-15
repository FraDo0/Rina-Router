package com.rinaroute.firewall.ui.dashboard

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rinaroute.firewall.firewall.ConnectionLog
import com.rinaroute.firewall.ui.components.PacketCard
import com.rinaroute.firewall.ui.components.PacketDetailSheet
import com.rinaroute.firewall.ui.theme.Emerald500
import com.rinaroute.firewall.ui.theme.Sky500
import com.rinaroute.firewall.ui.theme.SkySoft
import com.rinaroute.firewall.ui.theme.Teal600
import com.rinaroute.firewall.vpn.VpnState
import java.text.NumberFormat
import java.util.Locale

@Composable
fun DashboardScreen(
    onRequestVpnPermission: () -> Unit,
    onNavigateLogs: () -> Unit = {},
    viewModel: DashboardViewModel = viewModel()
) {
    val vpnState by viewModel.vpnState.collectAsState()
    val mode by viewModel.modeFlow.collectAsState()
    val totalRequests by viewModel.totalConnections.collectAsState()
    val blockedRequests by viewModel.blockedConnections.collectAsState()
    val allowedRequests by viewModel.allowedConnections.collectAsState()
    val recentLogs by viewModel.recentLogs.collectAsState()

    val isRunning = vpnState is VpnState.Running
    val isStarting = vpnState is VpnState.Starting
    val orbActive = isRunning || isStarting

    var selectedLog by remember { mutableStateOf<ConnectionLog?>(null) }

    // 15-second throughput buckets (KB/s), summed from intercepted packet sizes.
    val sparkData = remember(recentLogs) {
        val now = System.currentTimeMillis()
        val buckets = LongArray(15)
        recentLogs.forEach { log ->
            val secondsAgo = ((now - log.timestamp) / 1000L).toInt()
            if (secondsAgo in 0..14) buckets[14 - secondsAgo] += log.bytes
        }
        buckets.map { (it / 1024L).toInt() }
    }

    // Rolling 3-second MB/s headline, from the same live log feed.
    val throughputLabel = remember(recentLogs, isRunning) {
        if (!isRunning) {
            "0.00 MB/s"
        } else {
            val cutoff = System.currentTimeMillis() - 3000
            val bytes = recentLogs.filter { it.timestamp >= cutoff }.sumOf { it.bytes }
            val mbps = bytes / 3.0 / (1024.0 * 1024.0)
            String.format(Locale.US, "%.2f MB/s", mbps)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            HeroCard(
                vpnState = vpnState,
                orbActive = orbActive,
                sparkData = sparkData,
                throughputLabel = throughputLabel,
                onToggleVpn = {
                    if (isRunning || isStarting) {
                        viewModel.stopVpn()
                    } else {
                        onRequestVpnPermission()
                    }
                }
            )
        }

        item {
            BentoMetrics(
                total = totalRequests,
                allowed = allowedRequests,
                blocked = blockedRequests
            )
        }

        item {
            ModeSegmentedPill(
                mode = mode,
                onModeSelected = { viewModel.setFirewallMode(it) }
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Attempts",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                if (isRunning) {
                    LiveTag()
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "All Logs →",
                    color = Emerald500,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable(onClick = onNavigateLogs)
                )
            }
        }

        if (recentLogs.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = "Awaiting outbound network packets...",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            items(recentLogs.take(5), key = { it.id }) { log ->
                PacketCard(log = log, onClick = { selectedLog = log })
            }
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    selectedLog?.let { log ->
        PacketDetailSheet(
            log = log,
            appIsAllowed = log.isAllowed,
            onToggleRule = { viewModel.togglePackageRule(log.packageName, !log.isAllowed) },
            onDismiss = { selectedLog = null }
        )
    }
}

// ---------------------------------------------------------------------------
// Hero: shield core orb + telemetry + sparkline
// ---------------------------------------------------------------------------

@Composable
private fun HeroCard(
    vpnState: VpnState,
    orbActive: Boolean,
    sparkData: List<Int>,
    throughputLabel: String,
    onToggleVpn: () -> Unit
) {
    val heading = when (vpnState) {
        is VpnState.Running -> "Shield Armed"
        is VpnState.Starting -> "Starting Shield..."
        is VpnState.Error -> "Shield Error"
        else -> "Firewall Paused"
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box {
            // Ambient corner glow
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(130.dp)
                    .alpha(0.5f)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                (if (orbActive) Emerald500 else MaterialTheme.colorScheme.error).copy(alpha = 0.18f),
                                Color.Transparent
                            )
                        ),
                        CircleShape
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShieldOrb(active = orbActive, onToggle = onToggleVpn)

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = heading,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Emerald500.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = throughputLabel,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                color = Emerald500,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // Sparkline
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        SparklineCanvas(
                            data = sparkData,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShieldOrb(active: Boolean, onToggle: () -> Unit) {
    val infinite = rememberInfiniteTransition(label = "orb")
    val sonarProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400), RepeatMode.Restart),
        label = "sonar"
    )
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(14000), RepeatMode.Restart),
        label = "orbit"
    )

    val orbGradient = if (active) {
        Brush.verticalGradient(listOf(Emerald500, Teal600))
    } else {
        Brush.verticalGradient(listOf(MaterialTheme.colorScheme.error, com.rinaroute.firewall.ui.theme.Crimson600))
    }
    val ringColor = if (active) Emerald500 else MaterialTheme.colorScheme.error

    Box(
        modifier = Modifier.size(92.dp),
        contentAlignment = Alignment.Center
    ) {
        // Sonar ping ring (active only)
        if (active) {
            val clamped = minOf(sonarProgress, 0.8f) / 0.8f
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .graphicsLayer {
                        scaleX = 0.92f + clamped * 0.46f
                        scaleY = 0.92f + clamped * 0.46f
                        alpha = 0.65f * (1f - clamped)
                    }
                    .border(2.dp, ringColor.copy(alpha = 0.5f), CircleShape)
            )
        }

        // Dashed orbit ring
        Canvas(
            modifier = Modifier
                .size(92.dp)
                .rotate(if (active) orbitAngle else 0f)
        ) {
            val ringPath = Path().apply {
                addOval(
                    androidx.compose.ui.geometry.Rect(
                        left = 1.dp.toPx(),
                        top = 1.dp.toPx(),
                        right = size.width - 1.dp.toPx(),
                        bottom = size.height - 1.dp.toPx()
                    )
                )
            }
            drawPath(
                path = ringPath,
                color = ringColor.copy(alpha = if (active) 0.35f else 0.25f),
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(6.dp.toPx(), 6.dp.toPx())
                    )
                )
            )
        }

        // Orb surface
        Column(
            modifier = Modifier
                .size(74.dp)
                .clip(CircleShape)
                .background(orbGradient)
                .clickable(onClick = onToggle),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.PowerSettingsNew,
                contentDescription = if (active) "Disarm firewall" else "Arm firewall",
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when {
                    active -> "ARMED"
                    else -> "PAUSED"
                },
                color = Color.White,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.2.sp
            )
        }
    }
}

@Composable
private fun SparklineCanvas(data: List<Int>, modifier: Modifier = Modifier) {
    val lineColor = Emerald500
    Canvas(modifier = modifier) {
        if (data.size < 2) return@Canvas
        val max = maxOf(data.max(), 6)
        val w = size.width
        val h = size.height
        val step = w / (data.size - 1)

        val points = data.mapIndexed { i, v ->
            Offset(i * step, h - (v.toFloat() / max) * (h - 4f) - 2f)
        }

        val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        val areaPath = Path().apply {
            addPath(linePath)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }

        drawPath(
            areaPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.35f), Color.Transparent),
                endY = h
            )
        )
        drawPath(
            linePath,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

// ---------------------------------------------------------------------------
// Bento metrics
// ---------------------------------------------------------------------------

@Composable
private fun BentoMetrics(total: Long, allowed: Long, blocked: Long) {
    val blockFraction = if (total > 0) (blocked.toFloat() / total).coerceIn(0.001f, 0.999f) else 0.001f
    val animatedBlockFraction by animateFloatAsState(blockFraction, tween(500), label = "ratio")
    val fmt = remember { NumberFormat.getIntegerInstance() }

    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        // Blocked hero tile (7 cols)
        Surface(
            modifier = Modifier
                .weight(7f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Blocked",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    val pct = if (total > 0) (blocked * 100 / total) else 0L
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)) {
                        Text(
                            text = "$pct%",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Text(
                    text = fmt.format(blocked),
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Ratio bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(animatedBlockFraction)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.error)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f - animatedBlockFraction)
                            .fillMaxHeight()
                            .background(Emerald500)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Right stack (5 cols)
        Column(
            modifier = Modifier
                .weight(5f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BentoTile(
                label = "Allowed",
                value = fmt.format(allowed),
                valueColor = Emerald500,
                icon = { Icon(Icons.Filled.Check, null, tint = Emerald500, modifier = Modifier.size(10.dp)) }
            )
            BentoTile(
                label = "Total",
                value = fmt.format(total),
                valueColor = MaterialTheme.colorScheme.onSurface,
                icon = { Icon(Icons.Filled.Public, null, tint = Sky500, modifier = Modifier.size(10.dp)) }
            )
        }
    }
}

@Composable
private fun BentoTile(
    label: String,
    value: String,
    valueColor: Color,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (label == "Allowed") Emerald500.copy(alpha = 0.15f) else SkySoft),
                    contentAlignment = Alignment.Center
                ) {
                    icon()
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                color = valueColor,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Mode segmented pill
// ---------------------------------------------------------------------------

@Composable
private fun ModeSegmentedPill(mode: String, onModeSelected: (String) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(modifier = Modifier.padding(6.dp)) {
            ModeSegment(
                label = "Block Selected",
                icon = { Icon(Icons.Filled.Block, null, tint = Color.White, modifier = Modifier.size(14.dp)) },
                selected = mode != "ALLOW_SELECTED",
                onClick = { onModeSelected("BLOCK_SELECTED") },
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            ModeSegment(
                label = "Allow Selected",
                icon = { Icon(Icons.Filled.CheckCircle, null, tint = Color.White, modifier = Modifier.size(14.dp)) },
                selected = mode == "ALLOW_SELECTED",
                onClick = { onModeSelected("ALLOW_SELECTED") },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ModeSegment(
    label: String,
    icon: @Composable () -> Unit,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Emerald500 else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(6.dp))
            if (selected) icon()
        }
    }
}

@Composable
fun LiveTag() {
    val pulse = rememberInfiniteTransition(label = "liveTag")
    val dotAlpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "liveTagAlpha"
    )
    Surface(shape = CircleShape, color = Emerald500.copy(alpha = 0.15f)) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Emerald500)
                    .alpha(dotAlpha)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "LIVE",
                color = Emerald500,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
