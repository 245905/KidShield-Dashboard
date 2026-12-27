package com.dominik.control.kidshield.dashboard.ui.controller

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dominik.control.kidshield.dashboard.data.model.domain.AppInfoDiffEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.AppInfoEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.HourlyStatsEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.UsageStatsEntity
import com.dominik.control.kidshield.dashboard.data.repository.AppInfoDiffRepository
import com.dominik.control.kidshield.dashboard.data.repository.AppInfoRepository
import com.dominik.control.kidshield.dashboard.data.repository.HourlyStatsRepository
import com.dominik.control.kidshield.dashboard.data.repository.UsageStatsRepository
import com.dominik.control.kidshield.dashboard.utils.buildAppItemUiStates
import com.dominik.control.kidshield.dashboard.utils.generalHourlyHeatmap
import com.dominik.control.kidshield.dashboard.utils.mostUsedApp
import com.dominik.control.kidshield.dashboard.utils.mostUsedAppName
import com.dominik.control.kidshield.dashboard.utils.peakUsageHour
import com.dominik.control.kidshield.dashboard.utils.totalScreenTime
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Date

data class DailyDashboardUiState(
    val installedApps: List<AppInfoEntity> = emptyList(),
    val diffs: List<AppInfoDiffEntity> = emptyList(),
    val usageStats: List<UsageStatsEntity> = emptyList(),
    val hourlyStats: List<HourlyStatsEntity> = emptyList(),

    val selectedDateEpochMillis: Long = System.currentTimeMillis(),
    val totalScreenTimeMs: Long = 0L,
    val mostUsedAppName: String = "-",
    val peakUsageHour: Int = 0,

    val phoneWideHourly: List<HourlyStatsEntity> = emptyList(),
    val appUsages: List<AppItemUiState> = emptyList(),

    val loading: Boolean = false,
)

@HiltViewModel
class DailyDashboardViewModel@Inject constructor(
    private val appInfoRepository: AppInfoRepository,
    private val appInfoDiffRepository: AppInfoDiffRepository,
    private val hourlyStatsRepository: HourlyStatsRepository,
    private val usageStatsRepository: UsageStatsRepository
) : ViewModel(){

    private val _uiState = MutableStateFlow(DailyDashboardUiState())
    val uiState: StateFlow<DailyDashboardUiState> = _uiState.asStateFlow()

    init {
        pullOnLaunch()
    }

    fun pullOnLaunch(){
        viewModelScope.launch {
            val date = Date(uiState.value.selectedDateEpochMillis)
            _uiState.update { it.copy(loading = true) }
            downloadFreshInfo(date)
            getAppInfo()
            getAppInfoDiff()
            getHourlyStats(date)
            getUsageStats(date)
            _uiState.value = generateDashboardState(uiState.value.selectedDateEpochMillis)
            _uiState.update { it.copy(loading = false) }
        }
    }

    private suspend fun downloadFreshInfo(date: Date){
        appInfoRepository.updateLocalAppInfos()
        appInfoDiffRepository.updateLocalAppInfoDiffs()
        usageStatsRepository.updateLocalUsageStats(date)
        hourlyStatsRepository.updateLocalHourlyStats(date)
    }

    fun onDateChange(newEpochMs: Long) {
        _uiState.update { it.copy(selectedDateEpochMillis = newEpochMs) }
        pullOnLaunch()
    }

    private fun generateDashboardState(epochMs: Long): DailyDashboardUiState {
        val apps = buildAppItemUiStates(
            hourlyStats = uiState.value.hourlyStats,
            appInfos = uiState.value.installedApps,
            usageStats = uiState.value.usageStats,
            diffs = uiState.value.diffs
        )

        val hourly = generalHourlyHeatmap(uiState.value.hourlyStats)
        val topPackage = mostUsedApp(uiState.value.usageStats)?:"-"

        return DailyDashboardUiState(
            installedApps = uiState.value.installedApps,
            diffs = uiState.value.diffs,
            usageStats = uiState.value.usageStats,
            hourlyStats = uiState.value.hourlyStats,

            selectedDateEpochMillis = epochMs,
            totalScreenTimeMs = totalScreenTime(uiState.value.usageStats),
            mostUsedAppName = mostUsedAppName(uiState.value.installedApps,topPackage),
            peakUsageHour = peakUsageHour(hourly),

            phoneWideHourly = hourly,
            appUsages = apps
        )
    }

    private suspend fun getAppInfo(){
        _uiState.update { it.copy(installedApps = appInfoRepository.getAllAppInfos()) }
    }

    private suspend fun getAppInfoDiff(){
        _uiState.update { it.copy(diffs = appInfoDiffRepository.getAllAppInfoDiffs()) }
    }

    private suspend fun getHourlyStats(date: Date){
        _uiState.update { it.copy(hourlyStats = hourlyStatsRepository.getAllHourlyStatsByDate(date)) }
    }

    private suspend fun getUsageStats(date: Date){
        _uiState.update { it.copy(usageStats = usageStatsRepository.getAllUsageStatsByDate(date)) }
    }

}
