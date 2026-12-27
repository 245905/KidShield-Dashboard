package com.dominik.control.kidshield.dashboard.ui.composable.screen


import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dominik.control.kidshield.dashboard.data.model.domain.AppInfoDiffEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.AppInfoEntity
import com.dominik.control.kidshield.dashboard.ui.composable.components.AppDiffCard

import com.dominik.control.kidshield.dashboard.ui.controller.InventoryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppInventoryScreen(
    viewModel: InventoryViewModel,
    onBackClick: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val tabs = listOf("Installed Apps", "Audit Log")

    LaunchedEffect(true) {
//        viewModel.pullOnLaunch()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("App Inventory & Changes") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        }
    ) { padding ->
        if (state.loading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                TabRow(selectedTabIndex = state.tab.ordinal) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = state.tab.ordinal == index,
                            onClick = { viewModel.toggleScreen() },
                            text = { Text(title) }
                        )
                    }
                }

                when (state.tab.ordinal) {
                    0 -> InstalledAppsTab(state.installedApps, state.showSystemApps) { viewModel.toggleShowSystemApps() }
                    1 -> AuditLogTab(state.auditDiffs)
                }
            }
        }
    }
}

@Composable
private fun InstalledAppsTab(
    apps: List<AppInfoEntity>,
    showSystemApps: Boolean,
    onToggleInstalledApps: () -> Unit
) {
    val filteredApps = remember(apps, showSystemApps) {
        if (showSystemApps) apps else apps.filter { !it.isSystemApp }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Total Apps: ${filteredApps.size}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Show System Apps", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = showSystemApps,
                    onCheckedChange = { onToggleInstalledApps() }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filteredApps, key = { it.packageName }) { app ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (app.isSystemApp) Icons.Default.Android else Icons.Default.Person,
                            contentDescription = null,
                            tint = if (app.isSystemApp) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.appName, fontWeight = FontWeight.Bold)
                            Text(
                                app.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("v${app.versionName ?: "N/A"}", style = MaterialTheme.typography.labelMedium)
                            Text(
                                if (app.isSystemApp) "System" else "User",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditLogTab(diffs: List<AppInfoDiffEntity>) {

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(diffs, key = { it.id }) { diff ->
            AppDiffCard(diff)
        }
    }
}
