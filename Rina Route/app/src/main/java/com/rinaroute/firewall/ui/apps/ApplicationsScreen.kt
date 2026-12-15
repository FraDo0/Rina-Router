package com.rinaroute.firewall.ui.apps

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rinaroute.firewall.ui.components.AppItem
import com.rinaroute.firewall.ui.components.FilterPill
import com.rinaroute.firewall.ui.components.SearchBar
import com.rinaroute.firewall.ui.components.tactileClick
import com.rinaroute.firewall.ui.theme.rinaColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApplicationsScreen(
    viewModel: ApplicationsViewModel = viewModel()
) {
    val c = rinaColors()
    val appItems by viewModel.appItems.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val filter by viewModel.selectedFilter.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val counts by viewModel.categoryCounts.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Search + compact bulk actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SearchBar(
                query = searchQuery,
                onQueryChange = { viewModel.searchQuery.value = it },
                placeholder = "Search apps...",
                modifier = Modifier.weight(1f)
            )

            BulkActionButton(
                label = "Allow",
                icon = { Icon(Icons.Default.Check, contentDescription = null, tint = c.emerald, modifier = Modifier.size(14.dp)) },
                onClick = { viewModel.allowAllFiltered() }
            )
            BulkActionButton(
                label = "Block",
                icon = { Icon(Icons.Default.Block, contentDescription = null, tint = c.rose, modifier = Modifier.size(14.dp)) },
                onClick = { viewModel.blockAllFiltered() }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Wrapping filter chips with live counts
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AppFilter.values().forEach { f ->
                FilterPill(
                    label = f.name.lowercase().replaceFirstChar { it.uppercase() },
                    count = counts[f],
                    isActive = filter == f,
                    onClick = { viewModel.selectedFilter.value = f }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when {
            isLoading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = c.emerald)
            }

            appItems.isEmpty() -> Box(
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
                        text = "No matching packages found.",
                        modifier = Modifier
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        fontSize = 12.5.sp,
                        color = c.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(appItems, key = { it.app.packageName }) { item ->
                    AppItem(
                        app = item.app,
                        isAllowed = item.isAllowed,
                        onToggleAccess = { newIsAllowed ->
                            viewModel.toggleAppAccess(item.app.packageName, newIsAllowed)
                        }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun BulkActionButton(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val c = rinaColors()
    Surface(
        modifier = Modifier.tactileClick(onClick),
        shape = RoundedCornerShape(14.dp),
        color = c.surface,
        border = BorderStroke(1.dp, c.hairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon()
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary
            )
        }
    }
}
