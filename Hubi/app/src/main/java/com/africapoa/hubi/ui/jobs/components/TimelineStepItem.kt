package com.africapoa.hubi.ui.jobs.components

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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.ui.jobs.TimelineColors
import com.africapoa.hubi.ui.jobs.TimelineStepDef
import com.africapoa.hubi.ui.jobs.JobRole

/**
 * Visual timeline step component with expandable details.
 * Only current and completed steps can show expanded actions.
 */
@Composable
fun TimelineStepItem(
    stepDef: TimelineStepDef,
    role: JobRole,
    serviceModel: String,
    isCompleted: Boolean,
    isCurrent: Boolean,
    isExpanded: Boolean,
    isLast: Boolean,
    onToggleExpand: () -> Unit,
    expandedContent: @Composable () -> Unit
) {
    val statusColor = when {
        isCurrent -> stepDef.activeColor
        isCompleted -> TimelineColors.green
        else -> Color.LightGray
    }
    val title = stepDef.getTitle(role, serviceModel)
    val description = stepDef.getDescription(role, serviceModel)

    // Only allow expanding current or completed steps
    val canExpand = isCurrent || isCompleted
    val showExpanded = isExpanded && canExpand

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (canExpand) Modifier.clickable(onClick = onToggleExpand) else Modifier)
                .padding(vertical = 8.dp)
        ) {
            // Timeline indicator column
            TimelineIndicatorColumn(
                isCompleted = isCompleted,
                isActive = isCurrent,
                statusColor = statusColor,
                showLine = !isLast,
                isExpanded = showExpanded
            )

            Spacer(Modifier.width(12.dp))

            // Content column
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = if (!isLast && !showExpanded) 16.dp else 0.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            isCurrent -> MaterialTheme.colorScheme.onSurface
                            isCompleted -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        }
                    )
                    if (canExpand) {
                        Icon(
                            if (showExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = statusColor
                        )
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = when {
                        isCurrent || isCompleted -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    }
                )
                if (isCurrent) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "● Sasa hivi",
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Expandable detail section - only for current/completed steps
        AnimatedVisibility(
            visible = showExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                // Left spacing to align with content
                Spacer(Modifier.width(52.dp))

                // Detail content - no card, flows naturally
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = if (!isLast) 16.dp else 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    expandedContent()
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
