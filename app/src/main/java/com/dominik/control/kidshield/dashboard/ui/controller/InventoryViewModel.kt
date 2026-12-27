package com.dominik.control.kidshield.dashboard.ui.controller

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dominik.control.kidshield.dashboard.data.model.domain.AppInfoDiffEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.AppInfoEntity
import com.dominik.control.kidshield.dashboard.data.repository.AppInfoDiffRepository
import com.dominik.control.kidshield.dashboard.data.repository.AppInfoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Tab {
    InstalledApps,
    AuditLog
}

data class InventoryUiState(
    val showSystemApps: Boolean = false,
    val tab: Tab = Tab.InstalledApps,

    val installedApps: List<AppInfoEntity> = emptyList(),
    val auditDiffs: List<AppInfoDiffEntity> = emptyList(),

    val loading: Boolean = false,
)

@HiltViewModel
class InventoryViewModel@Inject constructor(
    private val appInfoRepository: AppInfoRepository,
    private val appInfoDiffRepository: AppInfoDiffRepository
) : ViewModel(){

    private val _uiState = MutableStateFlow(InventoryUiState())
    val uiState: StateFlow<InventoryUiState> = _uiState.asStateFlow()

    init {
        pullOnLaunch()
    }

    private suspend fun downloadFreshInfo(){
        appInfoRepository.updateLocalAppInfos()
        appInfoDiffRepository.updateLocalAppInfoDiffs()
    }

    fun pullOnLaunch(){
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true) }
            downloadFreshInfo()
            getAppInfo()
            getAppInfoDiff()
            _uiState.update { it.copy(loading = false) }
        }
    }

    private fun showInstalledTabsScreen(){
        _uiState.update { it.copy(tab = Tab.InstalledApps) }
    }

    private fun showAuditLogScreen(){
        _uiState.update { it.copy(tab = Tab.AuditLog) }
    }

    fun toggleScreen(){
        if(uiState.value.tab==Tab.InstalledApps)
            showAuditLogScreen()
        else
            showInstalledTabsScreen()

    }

    fun toggleShowSystemApps(){
        _uiState.update { it.copy(showSystemApps = !uiState.value.showSystemApps) }
    }

    private suspend fun getAppInfo(){
        _uiState.update { it.copy(installedApps = appInfoRepository.getAllAppInfos()) }
    }

    private suspend fun getAppInfoDiff(){
        _uiState.update { it.copy(auditDiffs = appInfoDiffRepository.getAllAppInfoDiffs()) }
    }

}
