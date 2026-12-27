package com.dominik.control.kidshield.dashboard.ui.composable.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.*
import com.dominik.control.kidshield.dashboard.ui.composable.components.DailyBreakdownCard
import com.dominik.control.kidshield.dashboard.ui.composable.components.TodayActivityHeroCard
import com.dominik.control.kidshield.dashboard.ui.composable.components.WeeklyStepsChartCard
import com.dominik.control.kidshield.dashboard.ui.controller.MotionActivityViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale


sealed interface ActivityEvent {
    val timestamp: Long

    data class StepBurst(
        val deltaSteps: Long,
        override val timestamp: Long
    ) : ActivityEvent

    data class MotionTrigger(
        override val timestamp: Long
    ) : ActivityEvent
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MotionActivityScreen(
    viewModel: MotionActivityViewModel,
    onNavigateToSettings: () -> Unit,
    onBackClick: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var selectedDayKey by remember { mutableStateOf<String?>(null) }

    val numberFmt = remember { NumberFormat.getNumberInstance() }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    LaunchedEffect(Unit) {
//        viewModel.pullOnLaunch()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Physical Activity") },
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
            return@Scaffold
        }

        if (state.dailySummaries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No step or motion activity recorded yet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Scaffold
        }

        val todaySummary = state.dailySummaries.firstOrNull { it.displayDate == "Today" }
            ?: state.dailySummaries.first()
        val chartDays = state.dailySummaries.take(7).reversed()
        val visibleDays = if (selectedDayKey != null) {
            state.dailySummaries.filter { it.dayKey == selectedDayKey }
        } else {
            state.dailySummaries
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "hero") {
                TodayActivityHeroCard(
                    summary = todaySummary,
                    goal = state.dailyStepGoal,
                    numberFmt = numberFmt
                )
            }

            if (chartDays.size > 1) {
                item(key = "chart") {
                    WeeklyStepsChartCard(
                        days = chartDays,
                        selectedDayKey = selectedDayKey,
                        numberFmt = numberFmt,
                        onSelectDay = { clickedKey ->
                            selectedDayKey = if (selectedDayKey == clickedKey) null else clickedKey
                        }
                    )
                }
            }

            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (selectedDayKey != null) "Filtered Day Log" else "Daily Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (selectedDayKey != null) {
                        AssistChip(
                            onClick = { selectedDayKey = null },
                            label = { Text("Show all days") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.FilterAltOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }

            items(visibleDays, key = { it.dayKey }) { day ->
                DailyBreakdownCard(
                    summary = day,
                    numberFmt = numberFmt,
                    timeFmt = timeFmt
                )
            }
        }
    }
}
