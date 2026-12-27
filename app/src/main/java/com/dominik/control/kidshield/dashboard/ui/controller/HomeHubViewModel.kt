package com.dominik.control.kidshield.dashboard.ui.controller

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dominik.control.kidshield.dashboard.data.model.domain.AppInfoDiffEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.AppInfoEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.HourlyStatsEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.PointEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.SigMotionEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.StepCountEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.UsageStatsEntity
import com.dominik.control.kidshield.dashboard.data.repository.AppInfoDiffRepository
import com.dominik.control.kidshield.dashboard.data.repository.AppInfoRepository
import com.dominik.control.kidshield.dashboard.data.repository.HourlyStatsRepository
import com.dominik.control.kidshield.dashboard.data.repository.RouteRepository
import com.dominik.control.kidshield.dashboard.data.repository.SigMotionRepository
import com.dominik.control.kidshield.dashboard.data.repository.StepCountRepository
import com.dominik.control.kidshield.dashboard.data.repository.UsageStatsRepository
import com.dominik.control.kidshield.dashboard.utils.buildAppItemUiStates
import com.dominik.control.kidshield.dashboard.utils.buildDailySummaries
import com.dominik.control.kidshield.dashboard.utils.buildRecentAlerts
import com.dominik.control.kidshield.dashboard.utils.classifyCurrentActivity
import com.dominik.control.kidshield.dashboard.utils.generalHourlyHeatmap
import com.dominik.control.kidshield.dashboard.utils.mostUsedApp
import com.dominik.control.kidshield.dashboard.utils.mostUsedAppName
import com.dominik.control.kidshield.dashboard.utils.peakUsageHour
import com.dominik.control.kidshield.dashboard.utils.reverseGeocode
import com.dominik.control.kidshield.dashboard.utils.totalScreenTime
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Date

data class HomeHubUiState(
    val installedApps: List<AppInfoEntity> = emptyList(),
    val diffs: List<AppInfoDiffEntity> = emptyList(),
    val usageStats: List<UsageStatsEntity> = emptyList(),
    val hourlyStats: List<HourlyStatsEntity> = emptyList(),
    val points: List<PointEntity> = emptyList(),
    val steps: List<StepCountEntity> = emptyList(),
    val sigMotions: List<SigMotionEntity> = emptyList(),

    val location: String = "-",

    val deviceStatus: DeviceStatusUiModel = DeviceStatusUiModel(),
    val locationSummary: LocationSummaryUiModel = LocationSummaryUiModel(),
    val usageSummary: UsageSummaryUiState = UsageSummaryUiState(),
    val motionSummary: MotionSummaryUiModel = MotionSummaryUiModel(),
    val installedAppsCount: Int? = null,
    val recentAlerts: List<SafetyAlertItem> = emptyList(),

    val loading: Boolean = false,
)

data class DeviceStatusUiModel(
    val deviceLabel: String? = null,
    val lastSyncTimeEpochMs: Long = 0L
)

data class LocationSummaryUiModel(
    val currentAddress: String = "",
    val lat: Double = 0.0,
    val lon: Double = 0.0,
    val lastFixTimeMs: Long = 0L
)

data class UsageSummaryUiState(
    val selectedDateEpochMillis: Long = System.currentTimeMillis(),
    val totalScreenTimeMs: Long = 0L,
    val topAppName: String = "-",
    val peakHour: Int = 0,
    val phoneWideHourly: List<HourlyStatsEntity> = emptyList(),
    val appUsages: List<AppItemUiState> = emptyList(),
    val isLoading: Boolean = false
)

data class MotionSummaryUiModel(
    val currentActivity: String = "idle",
    val stepCountToday: Long = 0L,
    val dailyStepGoal: Long = 8_000L,
    val lastMotionTimeMs: Long = 0L
)

data class SafetyAlertItem(
    val id: String,
    val title: String,
    val description: String,
    val timestampMs: Long,
    val alertType: AlertType
)

enum class AlertType {
    APP_INSTALL, MOTION
}

@HiltViewModel
class HomeHubViewModel@Inject constructor(
    private val appInfoRepository: AppInfoRepository,
    private val appInfoDiffRepository: AppInfoDiffRepository,
    private val hourlyStatsRepository: HourlyStatsRepository,
    private val usageStatsRepository: UsageStatsRepository,
    private val routeRepository: RouteRepository,
    private val stepCountRepository: StepCountRepository,
    private val sigMotionRepository: SigMotionRepository,
    @ApplicationContext private val context: Context
) : ViewModel(){

    private val _uiState = MutableStateFlow(
        HomeHubUiState(
            deviceStatus = DeviceStatusUiModel(

            ),
            locationSummary = LocationSummaryUiModel(
                currentAddress = "Near Central Park, Main St 12",

            ),
            usageSummary = UsageSummaryUiState(),
            motionSummary = MotionSummaryUiModel(
                currentActivity = "Walking",
                stepCountToday = 6420L
            ),
            recentAlerts = listOf(
                SafetyAlertItem(
                    id = "1",
                    title = "Arrived at Safe Zone",
                    description = "Alex entered School Zone",
                    timestampMs = System.currentTimeMillis() - 3600000L * 2,
                    alertType = AlertType.APP_INSTALL
                ),
                SafetyAlertItem(
                    id = "2",
                    title = "New App Installed",
                    description = "Spotify was installed from Play Store",
                    timestampMs = System.currentTimeMillis() - 3600000L * 5,
                    alertType = AlertType.APP_INSTALL
                )
            )
        )
    )

    val uiState: StateFlow<HomeHubUiState> = _uiState.asStateFlow()

    fun pullOnLaunch(){
        viewModelScope.launch {
            val date = Date(System.currentTimeMillis())
            _uiState.update { it.copy(loading = true) }
            downloadFreshInfo(date)
            _uiState.update { it.copy(installedApps = appInfoRepository.getAllAppInfos()) }
            _uiState.update { it.copy(diffs = appInfoDiffRepository.getAllAppInfoDiffs()) }
            _uiState.update { it.copy(hourlyStats = hourlyStatsRepository.getAllHourlyStatsByDate(date)) }
            _uiState.update { it.copy(usageStats = usageStatsRepository.getAllUsageStatsByDate(date)) }
            _uiState.update { it.copy(points = routeRepository.getAllPoints()) }
            _uiState.update { it.copy(steps = stepCountRepository.getAllStepCounts()) }
            _uiState.update { it.copy(sigMotions = sigMotionRepository.getAllSigMotions()) }
            val point = uiState.value.points.maxByOrNull { it.fixTime }!!
            val location = reverseGeocode(context,point.lat,point.lon)
            _uiState.update { it.copy(location = location.let { "-" }) }
            _uiState.value = generateHubState()
            _uiState.update { it.copy(loading = false) }
        }
    }

    private suspend fun downloadFreshInfo(date: Date){
        appInfoRepository.updateLocalAppInfos()
        appInfoDiffRepository.updateLocalAppInfoDiffs()
        usageStatsRepository.updateLocalUsageStats(date)
        hourlyStatsRepository.updateLocalHourlyStats(date)
        routeRepository.updateLocalPoints()
        stepCountRepository.updateLocalStepCounts()
        sigMotionRepository.updateLocalSigMotions()
    }

    private fun generateHubState(): HomeHubUiState {

        val point = uiState.value.points.maxByOrNull { it.fixTime }

        val apps = buildAppItemUiStates(
            hourlyStats = uiState.value.hourlyStats,
            appInfos = uiState.value.installedApps,
            usageStats = uiState.value.usageStats,
            diffs = uiState.value.diffs
        )
        val hourly = generalHourlyHeatmap(uiState.value.hourlyStats)
        val topPackage = mostUsedApp(uiState.value.usageStats) ?:"-"

        val alerts = buildRecentAlerts(
            sigMotions = uiState.value.sigMotions,
            diffs = uiState.value.diffs
        )

        val dailySummaries = buildDailySummaries(uiState.value.steps, uiState.value.sigMotions)

        val lastMotionMs = uiState.value.steps.maxOfOrNull { it.timestamp } ?: 0L
        val lastFixMs = point?.fixTime ?: 0L
        val lastAlertMs = alerts.maxOfOrNull { it.timestampMs } ?: 0L
        val freshestSignalMs = maxOf(lastFixMs, lastMotionMs, lastAlertMs)

        val activity = classifyCurrentActivity(uiState.value.steps)

        return HomeHubUiState(
            deviceStatus = DeviceStatusUiModel(
                deviceLabel = null,
                lastSyncTimeEpochMs = freshestSignalMs,
            ),
            locationSummary = LocationSummaryUiModel(
                currentAddress = uiState.value.location,
                lat = point?.lat ?: 0.0,
                lon = point?.lon ?: 0.0,
                lastFixTimeMs = lastFixMs
            ),
            usageSummary = UsageSummaryUiState(
                selectedDateEpochMillis = System.currentTimeMillis(),
                totalScreenTimeMs = totalScreenTime(uiState.value.usageStats),
                topAppName = mostUsedAppName(uiState.value.installedApps,topPackage),
                peakHour = peakUsageHour(hourly),
                phoneWideHourly = hourly,
                appUsages = apps
            ),
            motionSummary = MotionSummaryUiModel(
                currentActivity = activity.label,
                stepCountToday = dailySummaries.firstOrNull()?.totalSteps ?: 0L,
                lastMotionTimeMs = lastMotionMs
            ),
            installedAppsCount = uiState.value.installedApps.size,
            recentAlerts = alerts,
            loading = false
        )
    }

}
