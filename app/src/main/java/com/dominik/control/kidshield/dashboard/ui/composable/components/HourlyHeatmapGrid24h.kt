package com.dominik.control.kidshield.dashboard.ui.composable.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dominik.control.kidshield.dashboard.data.model.domain.HourlyStatsEntity
import com.dominik.control.kidshield.dashboard.data.model.dto.HourlyStatsDto
import com.dominik.control.kidshield.dashboard.utils.formatDurationShort

@Composable
fun HourlyHeatmapGrid24h(hourlyStats: List<HourlyStatsEntity>) {
    val map = remember(hourlyStats) { hourlyStats.associateBy { it.hour } }
    val maxTime = remember(hourlyStats) { (hourlyStats.maxOfOrNull { it.totalTime } ?: 1L).coerceAtLeast(1L) }

    LazyVerticalGrid(
        columns = GridCells.Fixed(6),
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        userScrollEnabled = false
    ) {
        items(24) { hour ->
            val total = map[hour]?.totalTime ?: 0L
            val fraction = total.toFloat() / maxTime
            val bgAlpha = if (total == 0L) 0.08f else (0.2f + 0.8f * fraction)

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = bgAlpha),
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier.padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "${hour}:00",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (total > 0L) formatDurationShort(total) else "-",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
