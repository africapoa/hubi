package com.africapoa.hubi.ui.screens.timeline

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Shared timeline components used by both JobStatusScreen (customer) and ProviderJobDetailScreen (provider).
 */

// ============================================================================
// Status Color Mapping
// ============================================================================

object TimelineColors {
    val green = Color(0xFF4CAF50)      // ACCEPTED, completed states
    val purple = Color(0xFF9C27B0)     // EN_ROUTE
    val cyan = Color(0xFF00BCD4)       // ARRIVED
    val orange = Color(0xFFFF9800)     // IN_PROGRESS
    val blue = Color(0xFF2196F3)       // COMPLETED/AWAITING
    val gray = Color.LightGray         // Inactive/pending

    fun forStatus(status: String): Color = when (status.lowercase()) {
        "accepted" -> green
        "en_route" -> purple
        "arrived" -> cyan
        "in_progress" -> orange
        "provider_completed", "completed", "client_confirmed" -> blue
        else -> gray
    }
}

// ============================================================================
// Timeline Step Indicator (Visual Component)
// ============================================================================

/**
 * Core timeline step visual - circle indicator with connecting line.
 * Used by both customer and provider timelines.
 */
@Composable
fun TimelineStepIndicator(
    title: String,
    description: String,
    statusColor: Color,
    isCompleted: Boolean,
    isActive: Boolean,
    showLine: Boolean,
    isExpanded: Boolean,
    isClickable: Boolean = false,
    onClick: (() -> Unit)? = null,
    currentLabel: String? = null,  // e.g. "Sasa hivi" when active and not expanded
    detailContent: @Composable () -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isClickable && onClick != null) {
                        Modifier.clickable(onClick = onClick)
                    } else Modifier
                )
                .padding(vertical = 4.dp)
        ) {
            // Timeline indicator column
            TimelineIndicatorColumn(
                isCompleted = isCompleted,
                isActive = isActive,
                statusColor = statusColor,
                showLine = showLine,
                isExpanded = isExpanded
            )

            Spacer(Modifier.width(12.dp))

            // Content column
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = if (showLine && !isExpanded) 24.dp else 0.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isCompleted || isActive)
                            MaterialTheme.colorScheme.onSurface
                        else
                            Color.LightGray
                    )
                    if (isClickable) {
                        Icon(
                            if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = statusColor
                        )
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
                if (isActive && !isExpanded && currentLabel != null) {
                    Text(
                        text = "● $currentLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Expandable detail section
        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                // Left column with connecting line
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(40.dp)
                ) {
                    if (showLine) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(if (isCompleted) TimelineColors.green else Color.LightGray)
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                // Detail content with colored background
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = if (showLine) 24.dp else 8.dp),
                    color = statusColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        detailContent()
                    }
                }
            }
        }
    }
}

/**
 * The visual circle and line indicator for timeline steps.
 */
@Composable
private fun TimelineIndicatorColumn(
    isCompleted: Boolean,
    isActive: Boolean,
    statusColor: Color,
    showLine: Boolean,
    isExpanded: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(40.dp)
    ) {
        // Circle indicator
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(
                    color = when {
                        isActive -> statusColor
                        isCompleted -> TimelineColors.green
                        else -> Color.Transparent
                    },
                    shape = CircleShape
                )
                .border(
                    width = 2.dp,
                    color = when {
                        isCompleted -> TimelineColors.green
                        isActive -> statusColor
                        else -> Color.LightGray
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isCompleted && !isActive) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            } else if (isActive) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(Color.White, CircleShape)
                )
            }
        }

        // Connecting line
        if (showLine) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(if (isExpanded) 8.dp else 48.dp)
                    .background(if (isCompleted) TimelineColors.green else Color.LightGray)
            )
        }
    }
}

// ============================================================================
// Job Items Checklist (Subservices)
// ============================================================================

/**
 * Generic interface for job items that can be displayed in the checklist.
 */
interface JobItemData {
    val id: Int
    val name: String
    val status: String  // "pending", "in_progress", "completed"
}

/**
 * Checklist showing job items/subservices with progress.
 * Used in IN_PROGRESS step on both customer and provider sides.
 */
@Composable
fun JobItemsChecklist(
    items: List<JobItemData>,
    color: Color,
    title: String = "Huduma zinazofanywa:",
    onToggleItem: ((itemId: Int, newStatus: String) -> Unit)? = null  // null = read-only
) {
    if (items.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.Bold
        )

        // Progress bar
        val completedCount = items.count { it.status == "completed" }
        val progress = if (items.isNotEmpty()) completedCount.toFloat() / items.size else 0f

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
                    imageVector = when (item.status) {
                        "completed" -> Icons.Default.CheckCircle
                        "in_progress" -> Icons.Default.AutoMode
                        else -> Icons.Default.RadioButtonUnchecked
                    },
                    contentDescription = null,
                    tint = when (item.status) {
                        "completed" -> TimelineColors.green
                        "in_progress" -> color
                        else -> Color.Gray
                    },
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (item.status == "completed") Color.Gray else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

// ============================================================================
// Cost Breakdown Section
// ============================================================================

/**
 * Displays cost breakdown with service items, platform fee, and payment status.
 */
@Composable
fun CostBreakdownSection(
    serviceTotal: Int,
    platformFee: Int,
    platformFeeStatus: String?,
    showPaymentBadge: Boolean = true,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Service total
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Huduma",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "TSh ${"%,d".format(serviceTotal)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // Platform fee
        if (platformFee > 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Ada ya jukwaa",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TSh ${"%,d".format(platformFee)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                    if (showPaymentBadge && platformFeeStatus != null) {
                        Surface(
                            color = if (platformFeeStatus == "paid") TimelineColors.green.copy(alpha = 0.1f)
                                    else TimelineColors.orange.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = if (platformFeeStatus == "paid") "Imelipwa" else "Inasubiri",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (platformFeeStatus == "paid") TimelineColors.green else TimelineColors.orange,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider()

        // Total
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Jumla",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "TSh ${"%,d".format(serviceTotal + platformFee)}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

// ============================================================================
// Star Rating Input
// ============================================================================

/**
 * Star rating input component for reviews.
 */
@Composable
fun StarRatingInput(
    rating: Int,
    onRatingChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        (1..5).forEach { star ->
            IconButton(
                onClick = { onRatingChange(star) },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = if (star <= rating) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = "$star stars",
                    tint = if (star <= rating) Color(0xFFFFC107) else Color.Gray,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}
