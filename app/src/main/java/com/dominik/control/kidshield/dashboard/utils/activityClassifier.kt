package com.dominik.control.kidshield.dashboard.utils

import com.dominik.control.kidshield.dashboard.data.model.domain.StepCountEntity

enum class ActivityState(val label: String) {
    IDLE("Idle"),
    WALKING("Walking"),
    RUNNING("Running")
}

data class ActivityThresholds(
    val walkingMinSpm: Double = 30.0,
    val runningMinSpm: Double = 130.0,
    val windowMs: Long = 3 * 60_000L,      // Rolling lookback window (3 min)
    val staleAfterMs: Long = 3 * 60_000L,  // Force Idle if no positive steps within 3 min
    val bucketDurationMs: Long = 60_000L   // Expected delta slot length (1 min)
)

fun classifyCurrentActivity(
    steps: List<StepCountEntity>,
    nowMs: Long = System.currentTimeMillis(),
    config: ActivityThresholds = ActivityThresholds()
): ActivityState {
    val windowStart = nowMs - config.windowMs
    val maxAllowedTs = nowMs + config.bucketDurationMs // Tolerates slight phone-to-phone clock drift

    val recent = steps
        .filter { it.steps > 0L && it.timestamp in windowStart..maxAllowedTs }
        .sortedBy { it.timestamp }

    val latest = recent.lastOrNull() ?: return ActivityState.IDLE

    if ((nowMs - latest.timestamp).coerceAtLeast(0L) > config.staleAfterMs) {
        return ActivityState.IDLE
    }

    val firstTimestamp = recent.first().timestamp
    val totalSteps = recent.sumOf { it.steps }

    val effectiveSpanMs = maxOf(
        (latest.timestamp - firstTimestamp) + config.bucketDurationMs,
        nowMs - firstTimestamp,
        config.bucketDurationMs
    )
    val stepsPerMinute = totalSteps / (effectiveSpanMs / 60_000.0)

    return when {
        stepsPerMinute >= config.runningMinSpm -> ActivityState.RUNNING
        stepsPerMinute >= config.walkingMinSpm -> ActivityState.WALKING
        else -> ActivityState.IDLE
    }
}
