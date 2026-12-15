package com.rinaroute.firewall.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.rinaroute.firewall.firewall.ConnectionLog
import com.rinaroute.firewall.ui.theme.rinaColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Spring-like active press compression (prototype's .btn-tactile: scale 0.965),
 * with the ripple removed to match the flat tactile feel of the web design.
 */
fun Modifier.tactileClick(onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1f,
        label = "tactilePress"
    )
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
}

/** Vertical gradient squircle behind app icons (prototype's 40dp rounded-[14px] tile). */
@Composable
fun SquircleAppIcon(icon: android.graphics.drawable.Drawable?, size: Int = 40) {
    val c = rinaColors()
    val fallback = rememberVectorPainter(Icons.Default.Android)
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size * 0.35f).dp))
            .background(c.elevated),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Image(
                painter = rememberAsyncImagePainter(icon),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size((size * 0.7f).dp)
            )
        } else {
            Icon(
                painter = fallback,
                contentDescription = null,
                tint = c.emerald,
                modifier = Modifier.size((size * 0.55f).dp)
            )
        }
    }
}

/** BLOCK/ALLOW badge — soft accent bg, hairline border, extrabold uppercase. */
@Composable
fun StatusBadge(isAllowed: Boolean) {
    val c = rinaColors()
    val tint = if (isAllowed) c.emerald else c.rose
    val bg = if (isAllowed) c.emeraldSoft else c.roseSoft
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f))
    ) {
        Text(
            text = if (isAllowed) "ALLOW" else "BLOCK",
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            color = tint
        )
    }
}

/** ALLOWED/BLOCKED pill with leading status dot (app list rows). */
@Composable
fun StatusPill(isAllowed: Boolean) {
    val c = rinaColors()
    val tint = if (isAllowed) c.emerald else c.rose
    Surface(
        shape = CircleShape,
        color = if (isAllowed) c.emeraldSoft else c.roseSoft,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(tint)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (isAllowed) "ALLOWED" else "BLOCKED",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp,
                color = tint
            )
        }
    }
}

/** Small mono protocol chip ("TCP"/"UDP") in an elevated tile. */
@Composable
fun ProtocolChip(protocol: String) {
    val c = rinaColors()
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = c.elevated
    ) {
        Text(
            text = protocol,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            color = c.textSecondary
        )
    }
}

/** IPv6 marker chip in sky blue. */
@Composable
fun V6Chip() {
    val c = rinaColors()
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = c.skySoft
    ) {
        Text(
            text = "IPv6",
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = c.sky
        )
    }
}

fun ConnectionLog.isIpv6(): Boolean = destAddress.count { it == ':' } >= 2

/**
 * Packet row from the prototype: BLOCK/ALLOW badge, app name, protocol chip,
 * IPv6 chip, mono destination socket and mono timestamp.
 */
@Composable
fun PacketCard(
    log: ConnectionLog,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = rinaColors()
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .tactileClick(onClick),
        shape = RoundedCornerShape(16.dp),
        color = c.surface,
        border = BorderStroke(1.dp, c.hairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusBadge(isAllowed = log.isAllowed)

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = log.appName,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    ProtocolChip(protocol = log.protocol)
                    if (log.isIpv6()) {
                        Spacer(modifier = Modifier.width(4.dp))
                        V6Chip()
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${log.destAddress}:${log.destPort}",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = timeFormat.format(Date(log.timestamp)),
                fontSize = 10.5.sp,
                fontFamily = FontFamily.Monospace,
                color = c.textSecondary
            )
        }
    }
}

/**
 * Packet detail bottom sheet (prototype's #packet-sheet): app identity,
 * mono telemetry rows and an allow/block action button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PacketDetailSheet(
    log: ConnectionLog,
    appIcon: android.graphics.drawable.Drawable?,
    appIsAllowed: Boolean,
    onToggleRule: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val c = rinaColors()
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp)
        ) {
            // Grabber
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(c.textSecondary.copy(alpha = 0.3f))
                    .align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SquircleAppIcon(icon = appIcon)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = log.appName,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = log.packageName,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (log.isAllowed) c.emeraldSoft else c.roseSoft
                ) {
                    Text(
                        text = if (log.isAllowed) "ALLOWED" else "BLOCKED",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                        color = if (log.isAllowed) c.emerald else c.rose
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = c.elevated
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    SheetRow("Destination Socket", "${log.destAddress}:${log.destPort}")
                    Spacer(modifier = Modifier.height(8.dp))
                    SheetRow(
                        "Transport / Stack",
                        "${log.protocol} • ${if (log.isIpv6()) "IPv6 Dual-Stack" else "IPv4"}"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SheetRow("Intercept Timestamp", timeFormat.format(Date(log.timestamp)))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .tactileClick { onToggleRule(!appIsAllowed) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (appIsAllowed) c.rose else c.emerald
                ) {
                    Text(
                        text = if (appIsAllowed) "Block All Traffic for App" else "Allow Traffic for App",
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    modifier = Modifier.tactileClick(onDismiss),
                    shape = RoundedCornerShape(16.dp),
                    color = c.elevated
                ) {
                    Text(
                        text = "Close",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetRow(label: String, value: String) {
    val c = rinaColors()
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontFamily = FontFamily.Monospace,
            color = c.textSecondary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontSize = 11.5.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            color = c.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Filter pill with mono count ("All 392"), active = emerald bg white text. */
@Composable
fun FilterPill(
    label: String,
    count: Int? = null,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val c = rinaColors()
    Surface(
        modifier = Modifier.tactileClick(onClick),
        shape = CircleShape,
        color = if (isActive) c.emerald else c.surface,
        border = if (isActive) null else BorderStroke(1.dp, c.hairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isActive) Color.White else c.textSecondary
            )
            if (count != null) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = count.toString(),
                    fontSize = 9.5.sp,
                    fontFamily = FontFamily.Monospace,
                    color = if (isActive) Color.White.copy(alpha = 0.85f) else c.textSecondary
                )
            }
        }
    }
}

/** Uppercase section label ("FIREWALL MODE"). */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val c = rinaColors()
    Text(
        text = text,
        modifier = modifier.padding(horizontal = 4.dp),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = c.textSecondary
    )
}
