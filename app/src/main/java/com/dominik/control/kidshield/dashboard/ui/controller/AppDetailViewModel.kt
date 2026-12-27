package com.dominik.control.kidshield.dashboard.ui.controller

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dominik.control.kidshield.dashboard.data.model.domain.AppInfoDiffEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.AppInfoEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.HourlyStatsEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.UploadStatusType
import com.dominik.control.kidshield.dashboard.data.model.domain.UsageStatsEntity
import com.dominik.control.kidshield.dashboard.data.repository.AppInfoDiffRepository
import com.dominik.control.kidshield.dashboard.data.repository.AppInfoRepository
import com.dominik.control.kidshield.dashboard.data.repository.HourlyStatsRepository
import com.dominik.control.kidshield.dashboard.data.repository.UsageStatsRepository
import com.dominik.control.kidshield.dashboard.utils.buildAppItemUiStates
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Date

data class AppDetailUiState(
    val installedApps: List<AppInfoEntity> = emptyList(),
    val diffs: List<AppInfoDiffEntity> = emptyList(),
    val usageStats: List<UsageStatsEntity> = emptyList(),
    val hourlyStats: List<HourlyStatsEntity> = emptyList(),

    val appItem: AppItemUiState = AppItemUiState(),
    val timestamp: Long = 0L,
    val packageName: String = "",

    val loading: Boolean = false,
)

data class AppItemUiState(
    val packageName: String = "",
    val appName: String = "",
    val totalTimeInForeground: Long = 0L,
    val totalTimeVisible: Long = 0L,
    val hourlyStats: List<HourlyStatsEntity> = emptyList(),
    val appInfo: AppInfoEntity = AppInfoEntity(
        id = 0,
        referenceNumber = 0,
        appName = "",
        packageName = "",
        versionName = "",
        versionCode = 0,
        firstInstallTime = 0,
        lastUpdateTime = 0,
        isSystemApp = false,
        status = UploadStatusType.UPLOADED
    ),
    val recentDiffs: List<AppInfoDiffEntity> = emptyList()
)

@HiltViewModel
class AppDetailViewModel@Inject constructor(
    private val appInfoRepository: AppInfoRepository,
    private val appInfoDiffRepository: AppInfoDiffRepository,
    private val hourlyStatsRepository: HourlyStatsRepository,
    private val usageStatsRepository: UsageStatsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppDetailUiState())
    val uiState: StateFlow<AppDetailUiState> = _uiState.asStateFlow()

    fun pullOnLaunch(timestamp: Long, packageName: String){
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, packageName = packageName) }
            val date = Date(timestamp)
            getAppInfo()
            getAppInfoDiff()
            getHourlyStats(date)
            getUsageStats(date)

            val apps = buildAppItemUiStates(
                hourlyStats = uiState.value.hourlyStats,
                appInfos = uiState.value.installedApps,
                usageStats = uiState.value.usageStats,
                diffs = uiState.value.diffs
            )
            val appItem = apps.filter { it.packageName == packageName }.getOrElse(0){AppItemUiState()}
            _uiState.update { it.copy(appItem = appItem) }

            _uiState.update { it.copy(loading = false, timestamp = timestamp) }
        }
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
