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
    val statusColor = if (isCurrent) stepDef.activeColor else TimelineColors.green
    val title = stepDef.getTitle(role, serviceModel)
    val description = stepDef.getDescription(role, serviceModel)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(vertical = 4.dp)
        ) {
            // Timeline indicator column
            TimelineIndicatorColumn(
                isCompleted = isCompleted,
                isActive = isCurrent,
                statusColor = statusColor,
                showLine = !isLast,
                isExpanded = isExpanded
            )

            Spacer(Modifier.width(12.dp))

            // Content column
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = if (!isLast && !isExpanded) 24.dp else 0.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isCompleted || isCurrent)
                            MaterialTheme.colorScheme.onSurface
                        else
                            Color.LightGray
                    )
                    Icon(
                        if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = statusColor
                    )
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
                if (isCurrent && !isExpanded) {
                    Text(
                        text = "● Sasa hivi",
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
                    if (!isLast) {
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
                        .padding(bottom = if (!isLast) 24.dp else 8.dp),
                    color = statusColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        expandedContent()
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
