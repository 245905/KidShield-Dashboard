package com.dominik.control.kidshield.dashboard.ui.controller

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dominik.control.kidshield.dashboard.data.model.domain.AppInfoDiffEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.PointEntity
import com.dominik.control.kidshield.dashboard.data.model.dto.PointDto
import com.dominik.control.kidshield.dashboard.data.repository.RouteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

data class LocationMapUiState(
    val showSystemApps: Boolean = false,
    val tab: Tab = Tab.InstalledApps,

    val allPoints2: List<PointEntity> = emptyList(),
    val auditDiffs: List<AppInfoDiffEntity> = emptyList(),

    val loading: Boolean = false,

    val allPoints: List<PointDto> = emptyList(),
    val filteredPoints: List<PointDto> = emptyList(),
    val activeTimeRange: LocationTimeRange = LocationTimeRange.Today,

    // Hour window filtering (0..24 representing hours of the selected day)
    val hourRange: ClosedFloatingPointRange<Float> = 0f..24f,

    // Summary Metrics
    val totalDistanceMeters: Double = 0.0,
    val averageSpeedKmh: Float = 0f,
    val selectedPoint: PointDto? = null,
    val isLoading: Boolean = false
)

sealed interface LocationTimeRange {
    data object Today : LocationTimeRange
    data object Yesterday : LocationTimeRange
    data class SpecificDate(val epochDayMs: Long) : LocationTimeRange
    data class CustomRange(val startMs: Long, val endMs: Long) : LocationTimeRange
}


fun hoursAgo(h: Long): Long = System.currentTimeMillis() - (h * 3600 * 1000L)
fun minutesAgo(m: Long): Long = System.currentTimeMillis() - (m * 60 * 1000L)

@HiltViewModel
class LocationMapViewModel@Inject constructor(
    private val routeRepository: RouteRepository,
) : ViewModel() {

    private val rawPoints = mutableListOf<PointDto>(
        PointDto(51.746514, 19.4500813, 0f, 1773851415469L, 1773851468248L),
        PointDto(51.746514, 19.4500813, 0f, 1773851535474L, 1773851535521L),
        PointDto(51.7464744, 19.4500724, 0f, 1773851603578L, 1773851603837L),
        PointDto(51.7464744, 19.4500724, 0f, 1773851655479L, 1773851655512L),
        PointDto(51.7465006, 19.4500845, 0f, 1773852885296L, 1773852885513L),
        PointDto(51.7465073, 19.4500805, 0f, 1773854167678L, 1773854167870L),
        PointDto(51.7465136, 19.4500692, 0f, 1773855495621L, 1773855495665L),
        PointDto(51.7467519, 19.450044, 1.2f, 1773856150836L, 1773856240167L),
        PointDto(51.7467935, 19.4502472, 2.5f, 1773856212322L, 1773856267295L),
        PointDto(51.7465335, 19.4500793, 0.5f, 1773859258641L, 1773859258840L),
        PointDto(51.746504, 19.4500998, 0f, 1773860546620L, 1773860546883L),
        PointDto(51.7465335, 19.4500793, 0f, 1773861931169L, 1773861931198L),
        PointDto(51.7450, 19.4480, 0f, hoursAgo(28), hoursAgo(28) + 500),
        PointDto(51.7455, 19.4490, 1.2f, hoursAgo(28), hoursAgo(28) + 400),
        PointDto(51.7460, 19.4500, 1.4f, hoursAgo(28), hoursAgo(28) + 300),
        PointDto(51.7465, 19.4510, 0f, hoursAgo(27), hoursAgo(27) + 200), // Park stop

        // --- TODAY: MORNING COMMUTE (Piotrkowska Center) ---
        PointDto(51.7500, 19.4560, 0f, hoursAgo(5), hoursAgo(5) + 100),       // Home / Dorm
        PointDto(51.7530, 19.4570, 1.3f, hoursAgo(5), hoursAgo(5) + 250),   // Walking down Piotrkowska
        PointDto(51.7560, 19.4580, 1.5f, hoursAgo(4), hoursAgo(4) + 300),
        PointDto(51.7600, 19.4590, 0f, hoursAgo(4), hoursAgo(4) + 150),       // School / Class arrival
        PointDto(51.7600, 19.4590, 0f, hoursAgo(3), hoursAgo(3) + 100),       // Staying at school

        // --- TODAY: AFTERNOON TRANSIT (Bus/Car to Manufaktura) ---
        PointDto(51.7620, 19.4550, 8.5f, hoursAgo(2), hoursAgo(2) + 400),     // Boarded vehicle
        PointDto(51.7680, 19.4450, 11.2f, hoursAgo(2), hoursAgo(2) + 350), // Moving fast toward center
        PointDto(51.7740, 19.4380, 6.0f, hoursAgo(1), hoursAgo(1) + 200), // Slowing down near Zachodnia
        PointDto(51.7790, 19.4340, 0f, hoursAgo(1), hoursAgo(1) + 150),     // Arrived at Manufaktura Mall

        // --- TODAY: RECENT MOVEMENT (Last Hour - Active Walking) ---
        PointDto(51.7792, 19.4345, 0.8f, minutesAgo(50), minutesAgo(50) + 200),
        PointDto(51.7795, 19.4350, 1.1f, minutesAgo(35), minutesAgo(35) + 150),
        PointDto(51.7800, 19.4360, 1.2f, minutesAgo(20), minutesAgo(20) + 100),
        PointDto(51.7805, 19.4365, 0f, minutesAgo(5), minutesAgo(5) + 50)
    )


    private val _uiState = MutableStateFlow(LocationMapUiState())
    val uiState: StateFlow<LocationMapUiState> = _uiState.asStateFlow()

    private suspend fun downloadFreshInfo(){
        routeRepository.updateLocalPoints()
    }

    fun pullOnLaunch(){
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true) }
            downloadFreshInfo()
            getPoints()
            setInitialPoints(uiState.value.allPoints)
            Log.d("points", "pullOnLaunch: ${uiState.value.allPoints2}")
            _uiState.update { it.copy(loading = false) }
        }
    }

    private fun setInitialPoints(points: List<PointDto>) {
        rawPoints.clear()
        rawPoints.addAll(points)
        applyFilters(_uiState.value.activeTimeRange, _uiState.value.hourRange)
    }

    fun onTimeRangeSelected(range: LocationTimeRange) {
        applyFilters(range, 0f..24f)
    }

    fun onHourRangeChanged(newHourRange: ClosedFloatingPointRange<Float>) {
        applyFilters(_uiState.value.activeTimeRange, newHourRange)
    }

    private fun applyFilters(
        timeRange: LocationTimeRange,
        hourRange: ClosedFloatingPointRange<Float>
    ) {
        val (startMs, endMs) = getTimeBounds(timeRange)

        val dateFiltered = rawPoints.filter { it.fixTime in startMs..endMs }

        val startHour = hourRange.start
        val endHour = hourRange.endInclusive

        val finalFiltered = dateFiltered.filter { point ->
            val cal = Calendar.getInstance().apply { timeInMillis = point.fixTime }
            val pointHourDecimal = cal.get(Calendar.HOUR_OF_DAY) + (cal.get(Calendar.MINUTE) / 60f)
            pointHourDecimal in startHour..endHour
        }.sortedBy { it.fixTime }

        val distance = calculateHaversineTotalDistance(finalFiltered)
        val avgSpeed = if (finalFiltered.isNotEmpty()) {
            finalFiltered.map { it.speed }.average().toFloat() * 3.6f
        } else 0f

        _uiState.value = _uiState.value.copy(
            allPoints = rawPoints,
            filteredPoints = finalFiltered,
            activeTimeRange = timeRange,
            hourRange = hourRange,
            totalDistanceMeters = distance,
            averageSpeedKmh = avgSpeed
        )
    }

    private fun getTimeBounds(range: LocationTimeRange): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        return when (range) {
            is LocationTimeRange.Today -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis
                val end = System.currentTimeMillis()
                start to end
            }
            is LocationTimeRange.Yesterday -> {
                cal.add(Calendar.DAY_OF_YEAR, -1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                val end = cal.timeInMillis
                start to end
            }
            is LocationTimeRange.SpecificDate -> {
                cal.timeInMillis = range.epochDayMs
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                val start = cal.timeInMillis
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                val end = cal.timeInMillis
                start to end
            }
            is LocationTimeRange.CustomRange -> range.startMs to range.endMs
        }
    }

    private fun calculateHaversineTotalDistance(points: List<PointDto>): Double {
        if (points.size < 2) return 0.0
        var total = 0.0
        for (i in 0 until points.size - 1) {
            total += haversine(
                points[i].lat, points[i].lon,
                points[i + 1].lat, points[i + 1].lon
            )
        }
        return total
    }

    private fun haversine(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2)
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
    }

    private suspend fun getPoints(){
        _uiState.update { it.copy(allPoints2 = routeRepository.getAllPoints()) }
    }
}
