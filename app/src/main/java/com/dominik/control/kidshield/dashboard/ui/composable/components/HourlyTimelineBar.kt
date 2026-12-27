package com.dominik.control.kidshield.dashboard.ui.composable.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dominik.control.kidshield.dashboard.data.model.domain.HourlyStatsEntity
import com.dominik.control.kidshield.dashboard.data.model.dto.HourlyStatsDto

@Composable
fun HourlyTimelineBar(
    hourlyData: List<HourlyStatsEntity>,
    height: Dp,
    modifier: Modifier = Modifier
) {
    val map = remember(hourlyData) { hourlyData.associateBy { it.hour } }
    val maxTime = remember(hourlyData) {
        (hourlyData.maxOfOrNull { it.totalTime } ?: 1L).coerceAtLeast(1L)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        verticalAlignment = Alignment.CenterVertically
    ) {
        (0..23).forEach { hour ->
            val totalTime = map[hour]?.totalTime ?: 0L
            val fraction = (totalTime.toFloat() / maxTime).coerceIn(0f, 1f)
            val fillAlpha = if (totalTime == 0L) 0.05f else (0.15f + 0.85f * fraction)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 0.5.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = fillAlpha))
            )
        }
    }
}
