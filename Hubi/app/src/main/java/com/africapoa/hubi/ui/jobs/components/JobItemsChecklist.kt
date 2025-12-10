package com.africapoa.hubi.ui.jobs.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.ui.jobs.JobItemState
import com.africapoa.hubi.ui.jobs.TimelineColors

/**
 * Checklist showing job items/subservices with progress.
 * Used in IN_PROGRESS step on both customer and provider sides.
 */
@Composable
fun JobItemsChecklist(
    items: List<JobItemState>,
    color: Color,
    title: String = "Huduma zinazofanywa:",
    onToggleItem: ((itemId: Int, newStatus: String) -> Unit)? = null,  // null = read-only
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.Bold
        )

        // Progress bar
        val completedCount = items.count { it.isCompleted }
        val progress = completedCount.toFloat() / items.size

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp),
                color = color,
                trackColor = color.copy(alpha = 0.2f)
            )
            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }

        // Items list
        items.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (onToggleItem != null) {
                            Modifier.clickable {
                                val newStatus = when (item.status) {
                                    "pending" -> "in_progress"
                                    "in_progress" -> "completed"
                                    else -> "pending"
                                }
                                onToggleItem(item.id, newStatus)
                            }
                        } else Modifier
                    )
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = when {
                        item.isCompleted -> Icons.Default.CheckCircle
                        item.isInProgress -> Icons.Default.AutoMode
                        onToggleItem != null -> Icons.Default.RadioButtonUnchecked  // Interactive mode
                        else -> Icons.Default.Circle  // Read-only mode: simple bullet
                    },
                    contentDescription = null,
                    tint = when {
                        item.isCompleted -> TimelineColors.green
                        item.isInProgress -> color
                        else -> if (onToggleItem != null) Color.Gray else color.copy(alpha = 0.5f)
                    },
                    modifier = Modifier.size(if (onToggleItem != null) 20.dp else 8.dp)
                )
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (item.isCompleted) Color.Gray else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (item.price > 0) {
                    Text(
                        text = "TSh ${"%,d".format(item.price)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
            }
        }
    }
}
