package com.dominik.control.kidshield.dashboard.utils

import com.dominik.control.kidshield.dashboard.data.model.domain.AppChangeType
import com.dominik.control.kidshield.dashboard.data.model.domain.AppInfoDiffEntity
import com.dominik.control.kidshield.dashboard.data.model.domain.SigMotionEntity
import com.dominik.control.kidshield.dashboard.ui.controller.AlertType
import com.dominik.control.kidshield.dashboard.ui.controller.SafetyAlertItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun buildRecentAlerts(
    sigMotions: List<SigMotionEntity>,
    diffs: List<AppInfoDiffEntity>,
    nowMs: Long = System.currentTimeMillis(),
    motionLookbackMs: Long = 10 * 60 * 60_000L,       // 10 hours
    motionCooldownMs: Long = 60 * 60_000L,            // 1 hour rolling merge window
    appInstallLookbackMs: Long = 24 * 60 * 60_000L    // 24h
): List<SafetyAlertItem> {
    val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
    val maxAllowedTs = nowMs + 60_000L
    val motionCutoff = nowMs - motionLookbackMs
    val appCutoff = nowMs - appInstallLookbackMs

    val recentMotions = sigMotions
        .filter { it.timestamp in motionCutoff..maxAllowedTs }
        .sortedBy { it.timestamp }

    val motionClusters = mutableListOf<MutableList<SigMotionEntity>>()
    for (motion in recentMotions) {
        val current = motionClusters.lastOrNull()
        if (current == null || (motion.timestamp - current.first().timestamp) >= motionCooldownMs) {
            motionClusters.add(mutableListOf(motion))
        } else {
            current.add(motion)
        }
    }

    val motionAlerts = motionClusters.map { cluster ->
        val firstTs = cluster.first().timestamp
        val latestTs = cluster.last().timestamp
        val count = cluster.size

        val (title, description) = if (count == 1) {
            "Significant motion" to "Motion sensor triggered at ${timeFmt.format(Date(firstTs))}"
        } else {
            "Repeated motion ($count triggers)" to
                    "Active between ${timeFmt.format(Date(firstTs))} and ${timeFmt.format(Date(latestTs))}"
        }

        SafetyAlertItem(
            id = "motion_$firstTs",
            title = title,
            description = description,
            timestampMs = latestTs,
            alertType = AlertType.MOTION
        )
    }

    val installAlerts = diffs
        .filter {
            it.changeType == AppChangeType.ADDED &&
                    it.lastUpdateTime in appCutoff..maxAllowedTs
        }
        .map { diff ->
            SafetyAlertItem(
                id = "install_${diff.id}_${diff.packageName}_${diff.lastUpdateTime}",
                title = "New app installed",
                description = diff.appName.ifBlank { diff.packageName },
                timestampMs = diff.lastUpdateTime,
                alertType = AlertType.APP_INSTALL
            )
        }

    return (motionAlerts + installAlerts).sortedByDescending { it.timestampMs }
}
