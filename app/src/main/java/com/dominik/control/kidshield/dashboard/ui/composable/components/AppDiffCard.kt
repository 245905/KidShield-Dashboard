package com.dominik.control.kidshield.dashboard.ui.composable.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dominik.control.kidshield.dashboard.data.model.domain.AppChangeType
import com.dominik.control.kidshield.dashboard.data.model.domain.AppInfoDiffEntity
import com.dominik.control.kidshield.dashboard.utils.formatDate

@Composable
fun AppDiffCard(diff: AppInfoDiffEntity) {
    val (icon, typeColor, subtitle) = when (diff.changeType) {
        AppChangeType.ADDED -> Triple(
            Icons.Default.AddCircle,
            Color(0xFF4CAF50),
            "Added"
        )
        AppChangeType.REMOVED -> Triple(
            Icons.Default.Delete,
            MaterialTheme.colorScheme.error,
            "Removed (v${diff.oldVersionName})"
        )
        AppChangeType.UPDATED -> Triple(
            Icons.Default.Update,
            MaterialTheme.colorScheme.primary,
            "v${diff.oldVersionName} → latest"
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = typeColor.copy(alpha = 0.1f)
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = diff.changeType.name,
                tint = typeColor
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = diff.appName,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = formatDate(diff.lastUpdateTime),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
