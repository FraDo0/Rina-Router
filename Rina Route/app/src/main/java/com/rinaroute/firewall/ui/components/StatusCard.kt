package com.rinaroute.firewall.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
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
import com.rinaroute.firewall.ui.theme.Emerald500
import com.rinaroute.firewall.ui.theme.Rose500
import com.rinaroute.firewall.ui.theme.Rose600
import com.rinaroute.firewall.ui.theme.Teal600
import com.rinaroute.firewall.ui.theme.rinaColors
import com.rinaroute.firewall.vpn.VpnState

/**
 * Hero shield core from the prototype: an interactive orb with an outward
 * sonar pulse and slowly rotating dashed orbit ring when armed, plus the
 * telemetry readout with a live packet-velocity sparkline.
 */
@Composable
fun StatusCard(
    vpnState: VpnState,
    sparkHistory: List<Int>,
    onToggleVpn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = rinaColors()
    val isRunning = vpnState is VpnState.Running
    val isStarting = vpnState is VpnState.Starting

    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ShieldOrb(
                isRunning = isRunning,
                isStarting = isStarting,
                onToggleVpn = onToggleVpn
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            isRunning -> "Shield Armed"
                            isStarting -> "Arming Shield…"
                            else -> "Firewall Paused"
                        },
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val rate = if (isRunning) sparkHistory.lastOrNull() ?: 0 else 0
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isRunning) c.emeraldSoft else c.elevated
                    ) {
                        Text(
                            text = "$rate pkts/s",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            color = if (isRunning) c.emerald else c.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                SparklineCanvas(
                    history = sparkHistory,
                    active = isRunning,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                )
            }
        }
    }
}

@Composable
private fun ShieldOrb(
    isRunning: Boolean,
    isStarting: Boolean,
    onToggleVpn: () -> Unit
) {
    val c = rinaColors()
    val armed = isRunning

    val sonarTransition = rememberInfiniteTransition(label = "sonar")
    val sonarProgress by sonarTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = androidx.compose.animation.core.CubicBezierEasing(0.16f, 1f, 0.3f, 1f))
        ),
        label = "sonarProgress"
    )
    val orbitTransition = rememberInfiniteTransition(label = "orbit")
    val orbitAngle by orbitTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(animation = tween(14000, easing = LinearEasing)),
        label = "orbitAngle"
    )

    Box(
        modifier = Modifier
            .size(92.dp)
            .tactileClick(onToggleVpn),
        contentAlignment = Alignment.Center
    ) {
        // Sonar ping ring (only while armed)
        if (armed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 0.92f + (sonarProgress * 0.46f)
                        scaleY = 0.92f + (sonarProgress * 0.46f)
                        alpha = (0.65f * (1f - sonarProgress)).coerceIn(0f, 1f)
                    }
                    .clip(CircleShape)
                    .background(Color.Transparent)
                    .border(2.dp, c.emerald.copy(alpha = 0.5f), CircleShape)
            )
        }

        // Dashed orbit ring — rotating while armed, static rose while paused
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = if (armed) orbitAngle else 0f }
        ) {
            drawCircle(
                color = if (armed) c.emerald.copy(alpha = 0.35f) else c.rose.copy(alpha = 0.25f),
                radius = size.minDimension / 2f - 1.dp.toPx(),
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f))
                )
            )
        }

        // Orb surface
        Box(
            modifier = Modifier
                .size(74.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        if (armed) listOf(Emerald500, Teal600)
                        else listOf(Rose500, Rose600)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(modifier = Modifier.size(24.dp)) {
                    // Power icon: arc + vertical line
                    val stroke = 2.4.dp.toPx()
                    val arcRadius = size.minDimension * 0.34f
                    drawArc(
                        color = Color.White,
                        startAngle = -215f,
                        sweepAngle = 250f,
                        useCenter = false,
                        topLeft = Offset(center.x - arcRadius, center.y - arcRadius * 0.9f),
                        size = androidx.compose.ui.geometry.Size(arcRadius * 2, arcRadius * 2),
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(center.x, center.y - arcRadius * 1.25f),
                        end = Offset(center.x, center.y + arcRadius * 0.15f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when {
                        armed -> "ARMED"
                        isStarting -> "ARMING"
                        else -> "PAUSED"
                    },
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun SparklineCanvas(
    history: List<Int>,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val c = rinaColors()
    val lineColor = if (active) c.emerald else c.textSecondary.copy(alpha = 0.4f)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = c.elevated
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            if (history.size < 2) return@Canvas
            val maxV = (history.maxOrNull() ?: 30).coerceAtLeast(30)
            val w = size.width
            val h = size.height
            val step = w / (history.size - 1)

            val points = history.mapIndexed { idx, v ->
                Offset(idx * step, h - ((v.toFloat() / maxV) * (h - 4f)) - 2f)
            }

            val linePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
            }

            // Area fill gradient (35% -> 0% emerald)
            drawPath(
                path = Path().apply {
                    addPath(linePath)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                },
                brush = Brush.verticalGradient(
                    listOf(lineColor.copy(alpha = 0.35f), lineColor.copy(alpha = 0f))
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}
