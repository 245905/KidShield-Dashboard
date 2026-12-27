package com.dominik.control.kidshield.dashboard.ui.controller

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dominik.control.kidshield.dashboard.data.model.domain.SigMotionEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.StepCountEntity
import com.dominik.control.kidshield.dashboard.data.repository.SigMotionRepository
import com.dominik.control.kidshield.dashboard.data.repository.StepCountRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.dominik.control.kidshield.dashboard.ui.composable.screen.ActivityEvent
import com.dominik.control.kidshield.dashboard.utils.buildDailySummaries

data class MotionActivityUiState(
    val stepCounts: List<StepCountEntity> = emptyList(),
    val sigMotions: List<SigMotionEntity> = emptyList(),
    val dailySummaries: List<DailyActivitySummary> = emptyList(),
    val dailyStepGoal: Long = 8_000L,

    val loading: Boolean = false,
)

data class DailyActivitySummary(
    val dayKey: String,           // "yyyy-MM-dd"
    val displayDate: String,      // "Today", "Yesterday", "Mon, Dec 7"
    val shortWeekday: String,     // "Mon", "Tue", ...
    val totalSteps: Long,
    val motionCount: Int,
    val events: List<ActivityEvent>
)

@HiltViewModel
class MotionActivityViewModel@Inject constructor(
    private val stepCountRepository: StepCountRepository,
    private val sigMotionRepository: SigMotionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MotionActivityUiState())
    val uiState: StateFlow<MotionActivityUiState> = _uiState.asStateFlow()

    init {
        pullOnLaunch()
    }

    private suspend fun downloadFreshInfo(){
        stepCountRepository.updateLocalStepCounts()
        sigMotionRepository.updateLocalSigMotions()
    }

    fun pullOnLaunch(){
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true) }
            downloadFreshInfo()
            getSigMotion()
            getStepCounts()
            calculateSummary()
            _uiState.update { it.copy(loading = false) }
        }
    }

    private fun calculateSummary(){
        _uiState.update { it.copy(
            dailySummaries = buildDailySummaries(
                uiState.value.stepCounts, uiState.value.sigMotions)
        ) }
    }

    private suspend fun getSigMotion(){
        _uiState.update { it.copy(sigMotions = sigMotionRepository.getAllSigMotions()) }
    }

    private suspend fun getStepCounts(){
        _uiState.update { it.copy(stepCounts = stepCountRepository.getAllStepCounts()) }
    }
}
