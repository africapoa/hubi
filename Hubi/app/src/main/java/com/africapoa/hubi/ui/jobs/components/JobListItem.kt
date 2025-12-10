package com.africapoa.hubi.ui.jobs.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.data.booking.JobStatus
import com.africapoa.hubi.ui.design.HubiSpacing
import com.africapoa.hubi.utils.Lang

/**
 * Status colors used across job/booking list items.
 * Single source of truth for status → color mapping.
 */
object JobStatusColors {
    fun getColor(status: JobStatus): Color = when (status) {
        JobStatus.REQUESTED -> Color(0xFF9E9E9E)       // Gray
        JobStatus.ACCEPTED -> Color(0xFF2196F3)        // Blue (primary)
        JobStatus.EN_ROUTE -> Color(0xFF9C27B0)        // Purple
        JobStatus.ARRIVED -> Color(0xFF00BCD4)         // Cyan
        JobStatus.IN_PROGRESS -> Color(0xFF2196F3)     // Blue
        JobStatus.PROVIDER_COMPLETED -> Color(0xFFFF9800) // Orange
        JobStatus.CLIENT_CONFIRMED -> Color(0xFFFF5722)   // Deep Orange
        JobStatus.COMPLETED -> Color(0xFF4CAF50)       // Green
        JobStatus.CANCELLED -> Color(0xFFF44336)       // Red
        JobStatus.DISPUTED -> Color(0xFFF44336)        // Red
    }

    fun getColorFromString(status: String): Color = when (status.lowercase()) {
        "requested" -> Color(0xFF9E9E9E)
        "accepted" -> Color(0xFF2196F3)
        "en_route" -> Color(0xFF9C27B0)
        "arrived" -> Color(0xFF00BCD4)
        "in_progress" -> Color(0xFF2196F3)
        "provider_completed" -> Color(0xFFFF9800)
        "client_confirmed" -> Color(0xFFFF5722)
        "completed" -> Color(0xFF4CAF50)
        "cancelled", "disputed" -> Color(0xFFF44336)
        else -> Color(0xFF9E9E9E)
    }

    /**
     * Progress-based color (for provider view briefcase icon).
     * Gray (stages 1-3) -> Orange (stages 4-6) -> Green (stages 7-8)
     */
    fun getProgressColor(status: String): Color {
        val stage = when (status.lowercase()) {
            "requested" -> 1
            "accepted" -> 2
            "en_route" -> 3
            "arrived" -> 4
            "in_progress" -> 5
            "provider_completed" -> 6
            "client_confirmed" -> 7
            "completed" -> 8
            else -> 0
        }
        return when (stage) {
            in 1..3 -> Color(0xFF9E9E9E)  // Gray
            in 4..6 -> Color(0xFFFF9800)  // Orange
            else -> Color(0xFF4CAF50)     // Green
        }
    }
}

/**
 * Status label text in Swahili.
 */
object JobStatusLabels {
    fun getLabel(status: JobStatus): String = when (status) {
        JobStatus.REQUESTED -> Lang.str("myBookings.status.requested")
        JobStatus.ACCEPTED -> Lang.str("myBookings.status.accepted")
        JobStatus.EN_ROUTE -> Lang.str("myBookings.status.enRoute")
        JobStatus.ARRIVED -> Lang.str("myBookings.status.arrived")
        JobStatus.IN_PROGRESS -> Lang.str("myBookings.status.inProgress")
        JobStatus.PROVIDER_COMPLETED -> Lang.str("myBookings.status.providerCompleted")
        JobStatus.CLIENT_CONFIRMED -> Lang.str("myBookings.status.clientConfirmed")
        JobStatus.COMPLETED -> Lang.str("myBookings.status.completed")
        JobStatus.CANCELLED -> Lang.str("myBookings.status.cancelled")
        JobStatus.DISPUTED -> Lang.str("myBookings.status.disputed")
    }

    fun getLabelFromString(status: String): String = when (status.lowercase()) {
        "requested" -> "Ombi Jipya"
        "accepted" -> "Imekubaliwa"
        "en_route" -> "Njiani"
        "arrived" -> "Amefika"
        "in_progress" -> "Inaendelea"
        "provider_completed" -> "Inasubiri"
        "client_confirmed" -> "Thibitisha"
        "completed" -> "Imekamilika"
        "cancelled" -> "Imefutwa"
        "disputed" -> "Mzozo"
        else -> status
    }
}

/**
 * Unified job list item that can be used by both customer and provider list screens.
 * Configurable for different use cases via parameters.
 */
@Composable
fun JobListItem(
    // Core content
    name: String,
    category: String,
    status: JobStatus,
    // Optional details
    subtitle: String? = null,
    dateTime: String? = null,
    // Leading indicator
    showStatusStrip: Boolean = true,
    avatarContent: @Composable (() -> Unit)? = null,
    // Trailing content
    trailingContent: @Composable (() -> Unit)? = null,
    // Actions
    onClick: (() -> Unit)? = null,
    // Visual
    showDivider: Boolean = true,
    modifier: Modifier = Modifier
) {
    val statusColor = JobStatusColors.getColor(status)
    val statusLabel = JobStatusLabels.getLabel(status)

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(vertical = HubiSpacing.sm, horizontal = HubiSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left status indicator strip
            if (showStatusStrip) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(statusColor)
                )
                Spacer(Modifier.width(HubiSpacing.md))
            }

            // Avatar or icon
            if (avatarContent != null) {
                avatarContent()
                Spacer(Modifier.width(HubiSpacing.md))
            }

            // Main content
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = category,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                subtitle?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                dateTime?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                }
            }

            // Status label or custom trailing content
            if (trailingContent != null) {
                trailingContent()
            } else {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (onClick != null) {
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = HubiSpacing.lg),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
        }
    }
}

/**
 * Status chip for use in cards or headers.
 */
@Composable
fun JobStatusChip(
    status: JobStatus,
    modifier: Modifier = Modifier
) {
    val color = JobStatusColors.getColor(status)
    val label = JobStatusLabels.getLabel(status)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.15f)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Empty state for job/booking lists.
 */
@Composable
fun JobListEmptyState(
    icon: ImageVector = Icons.Default.Work,
    title: String,
    message: String? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(HubiSpacing.lg),
            modifier = Modifier.padding(HubiSpacing.xxl)
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            message?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
