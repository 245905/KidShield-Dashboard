package com.dominik.control.kidshield.dashboard.ui.composable.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dominik.control.kidshield.dashboard.ui.controller.AlertType
import com.dominik.control.kidshield.dashboard.ui.controller.DeviceStatusUiModel
import com.dominik.control.kidshield.dashboard.ui.controller.HomeHubViewModel
import com.dominik.control.kidshield.dashboard.ui.controller.LocationSummaryUiModel
import com.dominik.control.kidshield.dashboard.ui.controller.MotionSummaryUiModel
import com.dominik.control.kidshield.dashboard.ui.controller.SafetyAlertItem
import com.dominik.control.kidshield.dashboard.ui.controller.UsageSummaryUiState
import com.dominik.control.kidshield.dashboard.utils.formatAlertTimestamp
import com.dominik.control.kidshield.dashboard.utils.formatCoordinates
import com.dominik.control.kidshield.dashboard.utils.formatDurationMs
import com.dominik.control.kidshield.dashboard.utils.formatPeakHour
import com.dominik.control.kidshield.dashboard.utils.formatRelativeTime
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val GreenAccent = Color(0xFF4CAF50)
private val AmberAccent = Color(0xFFF59E0B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeHubScreen(
    viewModel: HomeHubViewModel,
    onNavigateToUsage: () -> Unit,
    onNavigateToLocation: () -> Unit,
    onNavigateToMotion: () -> Unit,
    onNavigateToInventory: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val numberFmt = remember { NumberFormat.getNumberInstance() }

    LaunchedEffect(Unit) {
//        viewModel.pullOnLaunch()
    }

    val recentInstallCount = remember(state.recentAlerts) {
        state.recentAlerts.count { it.alertType == AlertType.APP_INSTALL }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Kid Shield", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.pullOnLaunch() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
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
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "hero") {
                DailySnapshotHeroCard(
                    status = state.deviceStatus,
                    screenTimeMs = state.usageSummary.totalScreenTimeMs,
                    stepsToday = state.motionSummary.stepCountToday,
                    alertCount = state.recentAlerts.size,
                    numberFmt = numberFmt,
                    onScreenTimeClick = onNavigateToUsage,
                    onStepsClick = onNavigateToMotion
                )
            }

            item(key = "location") {
                HomeSummaryCard(
                    title = "Last Known Location",
                    icon = Icons.Default.Place,
                    actionText = "Map",
                    onClick = onNavigateToLocation
                ) {
                    LocationCardContent(state.locationSummary)
                }
            }

            item(key = "usage") {
                HomeSummaryCard(
                    title = "Screen Time & Apps",
                    icon = Icons.Default.BarChart,
                    actionText = "Analytics",
                    onClick = onNavigateToUsage
                ) {
                    UsageCardContent(state.usageSummary)
                }
            }

            item(key = "motion") {
                HomeSummaryCard(
                    title = "Motion & Activity",
                    icon = Icons.Default.DirectionsRun,
                    actionText = "Details",
                    onClick = onNavigateToMotion
                ) {
                    MotionCardContent(state.motionSummary, numberFmt)
                }
            }

            item(key = "inventory") {
                InventoryQuickLinkCard(
                    installedAppsCount = state.installedAppsCount,
                    recentInstallAlerts = recentInstallCount,
                    onClick = onNavigateToInventory
                )
            }

            item(key = "alerts_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Recent Alerts",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (state.recentAlerts.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "${state.recentAlerts.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            if (state.recentAlerts.isEmpty()) {
                item(key = "alerts_empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = GreenAccent.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, GreenAccent.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = GreenAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "All quiet — no recent alerts recorded",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            } else {
                items(state.recentAlerts, key = { it.id }) { alert ->
                    SafetyAlertRow(
                        alert = alert,
                        onClick = {
                            when (alert.alertType) {
                                AlertType.APP_INSTALL -> onNavigateToInventory()
                                AlertType.MOTION -> onNavigateToMotion()
                            }
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

private enum class SyncFreshness(val label: String) {
    LIVE("LIVE"),
    RECENT("RECENT"),
    STALE("DELAYED"),
    NO_DATA("NO DATA")
}

@Composable
private fun syncFreshnessFor(epochMs: Long, nowMs: Long = System.currentTimeMillis()): Pair<SyncFreshness, Color> {
    if (epochMs <= 0L) return SyncFreshness.NO_DATA to MaterialTheme.colorScheme.onSurfaceVariant
    val ageMinutes = ((nowMs - epochMs).coerceAtLeast(0L)) / 60_000L
    return when {
        ageMinutes < 15 -> SyncFreshness.LIVE to GreenAccent
        ageMinutes < 60 -> SyncFreshness.RECENT to MaterialTheme.colorScheme.primary
        else -> SyncFreshness.STALE to AmberAccent
    }
}

@Composable
private fun DailySnapshotHeroCard(
    status: DeviceStatusUiModel,
    screenTimeMs: Long,
    stepsToday: Long,
    alertCount: Int,
    numberFmt: NumberFormat,
    onScreenTimeClick: () -> Unit,
    onStepsClick: () -> Unit
) {
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val (freshness, statusColor) = syncFreshnessFor(status.lastSyncTimeEpochMs)
    val syncText = if (status.lastSyncTimeEpochMs > 0L) {
        "Last data ${formatRelativeTime(status.lastSyncTimeEpochMs)} · ${timeFmt.format(Date(status.lastSyncTimeEpochMs))}"
    } else {
        "Waiting for first device report"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhoneAndroid,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = status.deviceLabel?.takeIf { it.isNotBlank() } ?: "Monitored Device",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = syncText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = statusColor.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = freshness.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f))
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroStatCell(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onScreenTimeClick)
                        .padding(vertical = 4.dp),
                    label = "Screen today",
                    value = formatDurationMs(screenTimeMs)
                )
                HeroStatCell(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onStepsClick)
                        .padding(vertical = 4.dp),
                    label = "Steps today",
                    value = numberFmt.format(stepsToday)
                )
                HeroStatCell(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 4.dp),
                    label = "Alerts",
                    value = "$alertCount",
                    valueColor = if (alertCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun HeroStatCell(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HomeSummaryCard(
    title: String,
    icon: ImageVector,
    actionText: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = actionText,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun LocationCardContent(location: LocationSummaryUiModel) {
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val hasCoords = location.lat != 0.0 || location.lon != 0.0
    val ageMinutes = if (location.lastFixTimeMs > 0L) {
        ((System.currentTimeMillis() - location.lastFixTimeMs).coerceAtLeast(0L)) / 60_000L
    } else {
        Long.MAX_VALUE
    }
    val fixColor = when {
        location.lastFixTimeMs <= 0L -> MaterialTheme.colorScheme.onSurfaceVariant
        ageMinutes < 30 -> MaterialTheme.colorScheme.primary
        else -> AmberAccent
    }

    val addressLabel = when {
        location.currentAddress.isNotBlank() -> location.currentAddress
        hasCoords -> "Address unavailable"
        else -> "Waiting for first GPS fix"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(fixColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.MyLocation,
                contentDescription = null,
                tint = fixColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = addressLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (hasCoords) {
                Text(
                    text = formatCoordinates(location.lat, location.lon),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (location.lastFixTimeMs > 0L) {
                Text(
                    text = "Fixed ${formatRelativeTime(location.lastFixTimeMs)} · ${timeFmt.format(Date(location.lastFixTimeMs))}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = fixColor
                )
            }
        }
    }
}

@Composable
private fun UsageCardContent(usage: UsageSummaryUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column {
                Text(
                    text = "Total Today",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatDurationMs(usage.totalScreenTimeMs),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Most Used",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = usage.topAppName.ifBlank { "No usage yet" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (usage.appUsages.isNotEmpty()) {
                InfoChip(text = "${usage.appUsages.size} apps used")
            }
            val peakLabel = formatPeakHour(usage.peakHour)
            if (peakLabel != null) {
                InfoChip(text = "Peak $peakLabel")
            }
        }
    }
}

@Composable
private fun InfoChip(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun MotionCardContent(
    motion: MotionSummaryUiModel,
    numberFmt: NumberFormat
) {
    val activityKey = motion.currentActivity.trim().lowercase(Locale.getDefault())
    val (activityIcon, activityColor) = when {
        activityKey.contains("run") || activityKey.contains("vigorous") || activityKey.contains("high") ->
            Icons.Default.DirectionsRun to GreenAccent
        activityKey.contains("walk") || activityKey.contains("active") || activityKey.contains("mov") ->
            Icons.Default.DirectionsWalk to MaterialTheme.colorScheme.primary
        else ->
            Icons.Default.DirectionsWalk to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val goal = motion.dailyStepGoal.coerceAtLeast(1L)
    val progress by animateFloatAsState(
        targetValue = (motion.stepCountToday.toFloat() / goal).coerceIn(0f, 1f),
        label = "homeStepProgress"
    )
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = numberFmt.format(motion.stepCountToday),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "/ ${numberFmt.format(goal)} steps",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }

            Surface(
                shape = CircleShape,
                color = activityColor.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = activityIcon,
                        contentDescription = null,
                        tint = activityColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = motion.currentActivity.replaceFirstChar {
                            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = activityColor
                    )
                }
            }
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
        )

        val lastMoveText = if (motion.lastMotionTimeMs > 0L) {
            "Last steps ${formatRelativeTime(motion.lastMotionTimeMs)} · ${timeFmt.format(Date(motion.lastMotionTimeMs))}"
        } else {
            "No steps recorded yet today"
        }
        Text(
            text = lastMoveText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun InventoryQuickLinkCard(
    installedAppsCount: Int?,
    recentInstallAlerts: Int,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Apps,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "App Inventory & Audit Log",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    val subtitle = if (installedAppsCount != null) {
                        "$installedAppsCount installed apps · update history"
                    } else {
                        "Installed apps and recent update history"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (recentInstallAlerts > 0) {
                    Surface(
                        shape = CircleShape,
                        color = GreenAccent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "$recentInstallAlerts new",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = GreenAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SafetyAlertRow(
    alert: SafetyAlertItem,
    onClick: () -> Unit
) {
    val (icon, accentColor) = when (alert.alertType) {
        AlertType.APP_INSTALL -> Icons.Default.GetApp to GreenAccent
        AlertType.MOTION -> Icons.Default.DirectionsRun to MaterialTheme.colorScheme.tertiary
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = accentColor.copy(alpha = 0.08f)
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = alert.title,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = alert.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formatAlertTimestamp(alert.timestampMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
