package com.dominik.control.kidshield.dashboard.utils

import com.dominik.control.kidshield.dashboard.data.model.domain.AppInfoDiffEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.AppInfoEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.HourlyStatsEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.SigMotionEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.StepCountEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.UsageStatsEntity
import com.dominik.control.kidshield.dashboard.ui.composable.screen.ActivityEvent
import com.dominik.control.kidshield.dashboard.ui.controller.AppItemUiState
import com.dominik.control.kidshield.dashboard.ui.controller.DailyActivitySummary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun totalScreenTime(usageStats: List<UsageStatsEntity>): Long{
    return usageStats.sumOf { it.totalTimeInForeground }
}

fun mostUsedApp(usageStats: List<UsageStatsEntity>): String?{
    val mostUsed = usageStats.maxByOrNull { it.totalTimeInForeground }
    return mostUsed?.packageName
}

fun mostUsedAppName(appInfos: List<AppInfoEntity>, mostUsed: String?): String{
    return appInfos.find { it.packageName == mostUsed }?.appName ?: "-"
}

fun peakUsageHour(hourlyStats: List<HourlyStatsEntity>): Int{
    val peakHour = hourlyStats.maxByOrNull { it.totalTime }
    return peakHour?.hour ?: 0
}

fun generalHourly(hourlyStats: List<HourlyStatsEntity>): List<HourlyStatsEntity>{
    return hourlyStats
        .filter { it.packageName != null }
        .groupBy { it.hour }
        .map { (hour, statsInHour) ->
            HourlyStatsEntity(
                date = statsInHour.first().date,
                hour = hour,
                totalTime = statsInHour.sumOf { it.totalTime },
                packageName = null,
                status = statsInHour.first().status
            )
        }
}

fun generalHourlyHeatmap(hourlyStats: List<HourlyStatsEntity>): List<HourlyStatsEntity>{
    return hourlyStats
        .filter { it.packageName == null }
        .groupBy { it.hour }
        .map { (_, entries) -> entries.maxBy { it.date } }
        .sortedBy { it.hour }
}

fun buildAppItemUiStates(
    hourlyStats: List<HourlyStatsEntity>,
    appInfos: List<AppInfoEntity>,
    usageStats: List<UsageStatsEntity>,
    diffs: List<AppInfoDiffEntity>
): List<AppItemUiState> {
    val appInfoByPackage = appInfos.associateBy { it.packageName }
    val usageByPackage = usageStats
        .groupBy { it.packageName }
        .mapValues { (_, stats) -> stats.maxBy { it.date } }
    val diffsByPackage = diffs.groupBy { it.packageName }

    return hourlyStats
        .filter { it.packageName != null }
        .groupBy { it.packageName!! }
        .mapNotNull { (packageName, appHourlyStats) ->
            // AppInfoEntity is non-nullable in AppItemUiState, so skip packages without appInfo
            val appInfo = appInfoByPackage[packageName] ?: return@mapNotNull null
            val usage = usageByPackage[packageName]
            val referenceStat = appHourlyStats.first()

            val statsByHour = appHourlyStats
                .groupBy { it.hour }
                .mapValues { (_, entries) -> entries.maxBy { it.date } }

            val full24Hours = (0..23).map { hour ->
                statsByHour[hour] ?: HourlyStatsEntity(
                    date = referenceStat.date,
                    hour = hour,
                    totalTime = 0L,
                    packageName = packageName,
                    status = referenceStat.status
                )
            }

            val recentDiffs = diffsByPackage[packageName]
                ?.sortedByDescending { it.lastUpdateTime }
                ?.take(5)
                .orEmpty()

            AppItemUiState(
                packageName = packageName,
                appName = appInfo.appName,
                totalTimeInForeground = usage?.totalTimeInForeground ?: 0L,
                totalTimeVisible = usage?.totalTimeVisible ?: 0L,
                hourlyStats = full24Hours,
                appInfo = appInfo,
                recentDiffs = recentDiffs
            )
        }
        .sortedBy { it.totalTimeVisible }
        .reversed()
}

fun buildDailySummaries(
    stepDtos: List<StepCountEntity>,
    motionDtos: List<SigMotionEntity>
): List<DailyActivitySummary> {
    val dayKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val fullDateFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    val weekdayFmt = SimpleDateFormat("EEE", Locale.getDefault())

    val cal = Calendar.getInstance()

    fun hourOfDay(timestamp: Long): Int {
        cal.timeInMillis = timestamp
        return cal.get(Calendar.HOUR_OF_DAY)
    }

    fun hourStartTimestamp(timestamp: Long): Long {
        cal.timeInMillis = timestamp
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    val stepsByDay = stepDtos
        .filter { it.steps > 0L }
        .groupBy { dayKeyFmt.format(Date(it.timestamp)) }

    val motionsByDay = motionDtos
        .groupBy { dayKeyFmt.format(Date(it.timestamp)) }

    return (0..6).map { daysAgo ->
        val date = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -daysAgo)
        }.time
        val key = dayKeyFmt.format(date)

        val label = when (daysAgo) {
            0 -> "Today"
            1 -> "Yesterday"
            else -> fullDateFmt.format(date)
        }

        val daySteps = stepsByDay[key].orEmpty()
        val dayMotions = motionsByDay[key].orEmpty()

        val hourlySteps = daySteps
            .groupBy { hourOfDay(it.timestamp) }
            .mapValues { (_, entries) ->
                ActivityEvent.StepBurst(
                    deltaSteps = entries.sumOf { it.steps },
                    timestamp = hourStartTimestamp(entries.first().timestamp)
                )
            }

        val hourlyMotions = dayMotions
            .groupBy { hourOfDay(it.timestamp) }
            .mapValues { (_, entries) ->
                ActivityEvent.MotionTrigger(
                    timestamp = hourStartTimestamp(entries.first().timestamp)
                )
            }

        val hourlyEvents = (hourlySteps.keys + hourlyMotions.keys)
            .sortedDescending()
            .flatMap { hour ->
                listOfNotNull(hourlySteps[hour], hourlyMotions[hour])
            }

        DailyActivitySummary(
            dayKey = key,
            displayDate = label,
            shortWeekday = weekdayFmt.format(date),
            totalSteps = daySteps.sumOf { it.steps },
            motionCount = dayMotions.size,
            events = hourlyEvents
        )
    }
}
