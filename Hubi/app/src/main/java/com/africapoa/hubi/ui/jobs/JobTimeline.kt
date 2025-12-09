package com.africapoa.hubi.ui.jobs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.data.booking.JobStatus
import com.africapoa.hubi.ui.jobs.components.*

/**
 * Main unified timeline component for both customer and provider job views.
 *
 * This component handles:
 * - Displaying timeline steps with appropriate text for role and service model
 * - Expandable step details with action buttons
 * - Party info card with call/navigate actions
 * - Job items checklist (for IN_PROGRESS step)
 * - Cost breakdown
 * - Rating input (for PROVIDER_COMPLETED step, customer only)
 */
@Composable
fun JobTimeline(
    job: UnifiedJobState,
    actions: TimelineActions,
    modifier: Modifier = Modifier,
    // Optional: Rating state for customer confirmation
    rating: Int = 0,
    onRatingChange: ((Int) -> Unit)? = null,
    review: String = "",
    onReviewChange: ((String) -> Unit)? = null
) {
    var expandedStepIndex by remember { mutableStateOf<Int?>(null) }

    // Get applicable steps for this role
    val steps = TimelineStepDefinitions.getStepsForRole(job.role)
    val currentStepIndex = steps.indexOfFirst { it.status == job.status }

    // Auto-expand current step when status changes
    LaunchedEffect(job.status) {
        expandedStepIndex = currentStepIndex.takeIf { it >= 0 }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Party info card (who you're dealing with)
        PartyInfoCard(
            party = job.otherParty,
            role = job.role,
            onCall = actions.onCall,
            onNavigate = actions.onNavigate
        )

        // Job description if available
        if (!job.description.isNullOrBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Maelezo",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = job.description,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // Timeline steps
        steps.forEachIndexed { index, stepDef ->
            val isCompleted = index < currentStepIndex
            val isCurrent = index == currentStepIndex
            val isExpanded = expandedStepIndex == index

            TimelineStepItem(
                stepDef = stepDef,
                role = job.role,
                serviceModel = job.serviceModel,
                isCompleted = isCompleted,
                isCurrent = isCurrent,
                isExpanded = isExpanded,
                isLast = index == steps.lastIndex,
                onToggleExpand = {
                    expandedStepIndex = if (isExpanded) null else index
                },
                expandedContent = {
                    StepExpandedContent(
                        stepDef = stepDef,
                        job = job,
                        actions = actions,
                        isCurrent = isCurrent,
                        rating = rating,
                        onRatingChange = onRatingChange,
                        review = review,
                        onReviewChange = onReviewChange
                    )
                }
            )
        }

        // Cost breakdown (always visible at bottom)
        if (job.pricing.serviceTotal > 0) {
            CostBreakdown(
                pricing = job.pricing,
                role = job.role
            )
        }
    }
}

/**
 * Content shown when a step is expanded.
 */
@Composable
private fun StepExpandedContent(
    stepDef: TimelineStepDef,
    job: UnifiedJobState,
    actions: TimelineActions,
    isCurrent: Boolean,
    rating: Int,
    onRatingChange: ((Int) -> Unit)?,
    review: String,
    onReviewChange: ((String) -> Unit)?
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Step detail title
        Text(
            text = stepDef.getDetailTitle(job.role, job.serviceModel),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        // Step-specific content
        when (stepDef.status) {
            JobStatus.IN_PROGRESS -> {
                // Show job items checklist
                if (job.items.isNotEmpty()) {
                    JobItemsChecklist(
                        items = job.items,
                        color = stepDef.activeColor,
                        onToggleItem = if (job.role is JobRole.Provider) {
                            actions.onUpdateItemStatus
                        } else null
                    )
                }
            }
            JobStatus.PROVIDER_COMPLETED -> {
                // Customer rating/review input
                if (job.role is JobRole.Customer && onRatingChange != null) {
                    CustomerConfirmationContent(
                        rating = rating,
                        onRatingChange = onRatingChange,
                        review = review,
                        onReviewChange = onReviewChange,
                        onConfirm = if (rating > 0) {
                            { actions.onConfirmJob?.invoke(rating, review.takeIf { it.isNotBlank() }) }
                        } else null,
                        isConfirming = actions.isConfirming
                    )
                }
            }
            else -> {}
        }

        // Action buttons for current step
        if (isCurrent) {
            StepActionButtons(
                job = job,
                actions = actions,
                currentStep = stepDef.status
            )
        }
    }
}

/**
 * Customer confirmation content with rating and optional review.
 */
@Composable
private fun CustomerConfirmationContent(
    rating: Int,
    onRatingChange: (Int) -> Unit,
    review: String,
    onReviewChange: ((String) -> Unit)?,
    onConfirm: (() -> Unit)?,
    isConfirming: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Tathimini huduma",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )

        StarRatingInput(
            rating = rating,
            onRatingChange = onRatingChange
        )

        if (onReviewChange != null) {
            OutlinedTextField(
                value = review,
                onValueChange = onReviewChange,
                label = { Text("Maoni (hiari)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4
            )
        }

        if (onConfirm != null) {
            TimelineActionButton(
                text = "Thibitisha",
                onClick = onConfirm,
                isLoading = isConfirming,
                color = TimelineColors.blue
            )
        } else {
            Text(
                text = "Chagua nyota kuendelea",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
