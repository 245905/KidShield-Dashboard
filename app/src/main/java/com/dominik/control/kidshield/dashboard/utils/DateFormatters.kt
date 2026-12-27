package com.dominik.control.kidshield.dashboard.utils

import java.text.SimpleDateFormat
import java.time.ZoneId
import java.util.Date
import java.util.Locale

fun formatDateTime(timestampMillis: Long): String {
    val date = Date(timestampMillis)
    val format = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale("pl", "PL"))
    return format.format(date)
}

fun formatDate(epochMs: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    return sdf.format(Date(epochMs))
}

fun formatDurationMs(ms: Long): String {
    if (ms <= 0L) return "0s"
    val seconds = ms / 1000
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val remainingSecs = seconds % 60
    return buildString {
        if (hours > 0) append("${hours}h ")
        if (minutes > 0 || hours > 0) append("${minutes}m ")
        if (hours == 0L && minutes == 0L) append("${remainingSecs}s")
    }.trim()
}

fun formatDurationShort(ms: Long): String {
    val mins = ms / (1000 * 60)
    return if (mins >= 60) "${mins / 60}h" else "${mins}m"
}

fun Date.toDayBounds(zoneId: ZoneId = ZoneId.systemDefault()): Pair<Date, Date> {
    val localDate = this.toInstant().atZone(zoneId).toLocalDate()
    val startOfDay = Date.from(localDate.atStartOfDay(zoneId).toInstant())
    val nextDayStart = Date.from(localDate.plusDays(1).atStartOfDay(zoneId).toInstant())
    return startOfDay to nextDayStart
}
