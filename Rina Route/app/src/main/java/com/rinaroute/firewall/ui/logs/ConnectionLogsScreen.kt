package com.rinaroute.firewall.ui.logs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.rinaroute.firewall.ui.components.SearchBar
import com.rinaroute.firewall.ui.theme.Emerald500
import com.rinaroute.firewall.vpn.VpnController
import com.rinaroute.firewall.vpn.VpnState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConnectionLogsScreen(
    viewModel: ConnectionLogsViewModel = viewModel()
) {
    val logs by viewModel.logs.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val filter by viewModel.selectedFilter.collectAsState()
    val liveStream by viewModel.liveStream.collectAsState()
    val vpnState by VpnController.vpnState.collectAsState()

    val isRunning = vpnState is VpnState.Running

    // Freeze the visible list while the stream is paused.
    var frozenLogs by remember { mutableStateOf<List<ConnectionLog>>(emptyList()) }
    LaunchedEffect(liveStream, logs) {
        if (liveStream) frozenLogs = logs
    }
    val displayLogs = if (liveStream) logs else frozenLogs

    // Auto-scroll to live: while streaming, keep the newest entry pinned on top.
    val listState = rememberLazyListState()
    LaunchedEffect(displayLogs, liveStream) {
        if (liveStream && displayLogs.isNotEmpty()) listState.scrollToItem(0)
    }

    var selectedLog by remember { mutableStateOf<ConnectionLog?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Header + stream toggle + clear
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Connection Logs",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                LiveStreamToggle(live = liveStream && isRunning, enabled = isRunning) {
                    viewModel.toggleLiveStream()
                }
                IconButton(onClick = { viewModel.clearLogs() }) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Clear logs",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        SearchBar(
            query = searchQuery,
            onQueryChange = { viewModel.searchQuery.value = it },
            placeholder = "Search app, package, or IP..."
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Filter chips (wrapping, like the template's flex-wrap row)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            LogFilter.values().forEach { logFilter ->
                FilterPill(
                    label = logFilter.displayName,
                    selected = filter == logFilter,
                    onClick = { viewModel.selectedFilter.value = logFilter }
                )
            }
        }

        if (displayLogs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isRunning) "No packets match active filter." else "Enable firewall to capture traffic logs",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(displayLogs, key = { it.id }) { log ->
                    PacketCard(log = log, onClick = { selectedLog = log })
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }

    selectedLog?.let { log ->
        PacketDetailSheet(
            log = log,
            appIsAllowed = log.isAllowed,
            onToggleRule = { viewModel.togglePackageRule(log.packageName, log.isAllowed) },
            onDismiss = { selectedLog = null }
        )
    }
}

@Composable
private fun LiveStreamToggle(live: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = if (live) Emerald500.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
        border = if (live) BorderStroke(1.dp, Emerald500.copy(alpha = 0.25f)) else null,
        enabled = enabled,
        onClick = onToggle
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .alpha(if (enabled) 1f else 0.45f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (live) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (live) "LIVE" else "PAUSED",
                color = if (live) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = if (selected) Emerald500 else MaterialTheme.colorScheme.surface,
        border = if (!selected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
        onClick = onClick
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}
