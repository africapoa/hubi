package com.africapoa.hubi.ui.jobs.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.data.booking.JobStatus
import com.africapoa.hubi.ui.jobs.*

/**
 * Primary action button for timeline steps.
 */
@Composable
fun TimelineActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    color: Color = MaterialTheme.colorScheme.primary
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontWeight = FontWeight.Bold)
    }
}

/**
 * Secondary action button (outlined style).
 */
@Composable
fun TimelineSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isLoading: Boolean = false,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(12.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text)
    }
}

/**
 * Get the appropriate action buttons for a timeline step based on role and status.
 */
@Composable
fun StepActionButtons(
    job: UnifiedJobState,
    actions: TimelineActions,
    currentStep: JobStatus,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (job.role) {
            is JobRole.Customer -> CustomerStepActions(job, actions, currentStep)
            is JobRole.Provider -> ProviderStepActions(job, actions, currentStep)
        }
    }
}

@Composable
private fun CustomerStepActions(
    job: UnifiedJobState,
    actions: TimelineActions,
    currentStep: JobStatus
) {
    when (currentStep) {
        JobStatus.ACCEPTED -> {
            // Customer actions for ACCEPTED step
            if (job.isAtLocation && actions.onCustomerEnRoute != null) {
                TimelineActionButton(
                    text = "Ninaanza safari",
                    onClick = actions.onCustomerEnRoute,
                    icon = Icons.Default.DirectionsCar,
                    isLoading = actions.isEnRouteLoading,
                    color = TimelineColors.purple
                )
            }
        }
        JobStatus.EN_ROUTE -> {
            // View live path or mark arrived (at_location)
            if (actions.onViewLivePath != null && !job.isAtLocation) {
                TimelineSecondaryButton(
                    text = "Tazama safari",
                    onClick = actions.onViewLivePath,
                    icon = Icons.Default.Map
                )
            }
            if (job.isAtLocation && actions.onCustomerArrived != null) {
                TimelineActionButton(
                    text = "Nimefika",
                    onClick = actions.onCustomerArrived,
                    icon = Icons.Default.LocationOn,
                    isLoading = actions.isArrivedLoading,
                    color = TimelineColors.cyan
                )
            }
        }
        JobStatus.ARRIVED -> {
            // View live path (for home_visit)
            if (actions.onViewLivePath != null && !job.isAtLocation) {
                TimelineSecondaryButton(
                    text = "Tazama eneo",
                    onClick = actions.onViewLivePath,
                    icon = Icons.Default.Map
                )
            }
        }
        JobStatus.PROVIDER_COMPLETED -> {
            // Customer confirms job completion
            // Note: The actual confirmation UI with rating is handled by the parent component
        }
        else -> {}
    }
}

@Composable
private fun ProviderStepActions(
    job: UnifiedJobState,
    actions: TimelineActions,
    currentStep: JobStatus
) {
    when (currentStep) {
        JobStatus.ACCEPTED -> {
            // Provider starts journey (home_visit) or waits for customer (at_location)
            if (!job.isAtLocation && actions.onProviderEnRoute != null) {
                TimelineActionButton(
                    text = "Ninaanza safari",
                    onClick = actions.onProviderEnRoute,
                    icon = Icons.Default.DirectionsCar,
                    isLoading = actions.isEnRouteLoading,
                    color = TimelineColors.purple
                )
            }
        }
        JobStatus.EN_ROUTE -> {
            // Provider marks arrived - only for home_visit (provider is traveling)
            // For at_location, the customer is traveling so provider waits
            if (!job.isAtLocation && actions.onProviderArrived != null) {
                TimelineActionButton(
                    text = "Nimefika",
                    onClick = actions.onProviderArrived,
                    icon = Icons.Default.LocationOn,
                    isLoading = actions.isArrivedLoading,
                    color = TimelineColors.cyan
                )
            }
        }
        JobStatus.ARRIVED -> {
            // Provider starts job
            if (actions.onStartJob != null) {
                TimelineActionButton(
                    text = "Anza kazi",
                    onClick = actions.onStartJob,
                    icon = Icons.Default.PlayArrow,
                    isLoading = actions.isStartingJob,
                    color = TimelineColors.orange
                )
            }
        }
        JobStatus.IN_PROGRESS -> {
            // Provider completes job (only if all items done or no items)
            if (actions.onCompleteJob != null) {
                val canComplete = job.items.isEmpty() || job.allItemsCompleted
                TimelineActionButton(
                    text = "Nimekamilisha",
                    onClick = actions.onCompleteJob,
                    icon = Icons.Default.CheckCircle,
                    isLoading = actions.isCompletingJob,
                    enabled = canComplete,
                    color = TimelineColors.blue
                )
                if (!canComplete) {
                    Text(
                        text = "Kamilisha huduma zote kwanza",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                }
            }
        }
        JobStatus.CLIENT_CONFIRMED -> {
            // Provider confirms payment received
            if (actions.onConfirmPayment != null) {
                TimelineActionButton(
                    text = "Nimepokea malipo",
                    onClick = actions.onConfirmPayment,
                    icon = Icons.Default.Payments,
                    isLoading = actions.isConfirmingPayment,
                    color = TimelineColors.green
                )
            }
        }
        else -> {}
    }
}
