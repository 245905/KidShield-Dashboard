package com.dominik.control.kidshield.dashboard.ui.composable.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dominik.control.kidshield.dashboard.ui.controller.LocationMapViewModel
import com.dominik.control.kidshield.dashboard.ui.controller.LocationTimeRange
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationMapScreen(
    viewModel: LocationMapViewModel,
    onBackClick: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()) }
    var showDatePicker by remember { mutableStateOf(false) }
    val state by viewModel.uiState.collectAsState()

    val defaultLatLng = remember(state.filteredPoints) {
        state.filteredPoints.lastOrNull()?.let { LatLng(it.lat, it.lon) } ?: LatLng(51.7592, 19.4560)
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(defaultLatLng, 15f)
    }

    // Recenter camera when points change
    LaunchedEffect(state.filteredPoints) {
        viewModel.pullOnLaunch()

        if (state.filteredPoints.isNotEmpty()) {
            if (state.filteredPoints.size == 1) {
                val p = state.filteredPoints.first()
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(LatLng(p.lat, p.lon), 16f),
                    800
                )
            } else {
                val builder = LatLngBounds.builder()
                state.filteredPoints.forEach { builder.include(LatLng(it.lat, it.lon)) }
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngBounds(builder.build(), 120),
                    800
                )
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Route & Location History") },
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // --- Map View Layer ---
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = false,
                    compassEnabled = true,
                    myLocationButtonEnabled = false
                )
            ) {
                val polylineCoords = state.filteredPoints.map { LatLng(it.lat, it.lon) }

                if (polylineCoords.size > 1) {
                    Polyline(
                        points = polylineCoords,
                        color = MaterialTheme.colorScheme.primary,
                        width = 12f
                    )
                }

                // Start Marker
                state.filteredPoints.firstOrNull()?.let { start ->
                    Marker(
                        state = MarkerState(position = LatLng(start.lat, start.lon)),
                        title = "Trip Start",
                        snippet = dateFormatter.format(Date(start.fixTime))
                    )
                }

                // End / Current Marker
                state.filteredPoints.lastOrNull()?.let { latest ->
                    Marker(
                        state = MarkerState(position = LatLng(latest.lat, latest.lon)),
                        title = "Latest Position",
                        snippet = "Speed: ${latest.speed} m/s"
                    )
                }
            }

            // --- Floating Top Selector Sheet ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    shadowElevation = 6.dp
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        // Date Preset Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = state.activeTimeRange is LocationTimeRange.Today,
                                onClick = { viewModel.onTimeRangeSelected(LocationTimeRange.Today) },
                                label = { Text("Today") }
                            )
                            FilterChip(
                                selected = state.activeTimeRange is LocationTimeRange.Yesterday,
                                onClick = { viewModel.onTimeRangeSelected(LocationTimeRange.Yesterday) },
                                label = { Text("Yesterday") }
                            )
                            IconButton(onClick = { showDatePicker = true }) {
                                Icon(
                                    Icons.Default.DateRange,
                                    contentDescription = "Select Specific Date",
                                    tint = if (state.activeTimeRange is LocationTimeRange.SpecificDate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Hour Window Range Slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Hour Filter",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${formatHourLabel(state.hourRange.start)} - ${formatHourLabel(state.hourRange.endInclusive)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            RangeSlider(
                                value = state.hourRange,
                                onValueChange = { viewModel.onHourRangeChanged(it) },
                                valueRange = 0f..24f,
                                steps = 23
                            )
                        }
                    }
                }
            }

            // --- Empty State Warning Overlay ---
            if (state.filteredPoints.isEmpty()) {
                Card(
                    modifier = Modifier.align(Alignment.Center),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.LocationOff, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("No GPS records found for this time window.")
                    }
                }
            }

            // --- Bottom Stats Sheet ---
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(12.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Filtered Route Metrics",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${state.filteredPoints.size} points",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatItem(
                            label = "Distance",
                            value = if (state.totalDistanceMeters >= 1000) {
                                String.format(Locale.getDefault(), "%.2f km", state.totalDistanceMeters / 1000)
                            } else {
                                String.format(Locale.getDefault(), "%.0f m", state.totalDistanceMeters)
                            },
                            icon = Icons.Default.Straighten
                        )
                        StatItem(
                            label = "Avg Speed",
                            value = String.format(Locale.getDefault(), "%.1f km/h", state.averageSpeedKmh),
                            icon = Icons.Default.Speed
                        )
                        StatItem(
                            label = "Status",
                            value = if (state.filteredPoints.isNotEmpty()) "Tracked" else "No Data",
                            icon = Icons.Default.GpsFixed
                        )
                    }
                }
            }
        }
    }

    // Material 3 Date Picker Dialog
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { ms ->
                            viewModel.onTimeRangeSelected(LocationTimeRange.SpecificDate(ms))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private fun formatHourLabel(hourFloat: Float): String {
    val hour = hourFloat.toInt().coerceIn(0, 24)
    return String.format(Locale.getDefault(), "%02d:00", hour)
}

@Composable
private fun StatItem(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}