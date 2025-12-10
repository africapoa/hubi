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
    // Get applicable steps for this role
    val steps = TimelineStepDefinitions.getStepsForRole(job.role)
    // For customer: CLIENT_CONFIRMED maps to PROVIDER_COMPLETED (customer is waiting)
    val effectiveStatus = if (job.role is JobRole.Customer && job.status == JobStatus.CLIENT_CONFIRMED) {
        JobStatus.PROVIDER_COMPLETED
    } else {
        job.status
    }
    val currentStepIndex = steps.indexOfFirst { it.status == effectiveStatus }

    // Start with current step expanded
    var expandedStepIndex by remember { mutableStateOf(currentStepIndex.takeIf { it >= 0 }) }

    // Update expanded step when status changes
    LaunchedEffect(job.status) {
        expandedStepIndex = currentStepIndex.takeIf { it >= 0 }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Job info card at top: party info + service items + pricing
        JobInfoCard(
            job = job,
            onCall = actions.onCall,
            onPhotoClick = actions.onPhotoClick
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
    }
}

/**
 * Content shown when a step is expanded.
 * Only shows action buttons for current step.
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
    // Only show content for current step
    if (!isCurrent) return

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                // Customer view - show payment info and rating
                if (job.role is JobRole.Customer) {
                    val totalAmount = job.pricing.serviceTotal + job.pricing.platformFee
                    val providerName = job.otherParty.name
                    val isCash = job.pricing.paymentMethod == "cash"

                    // Check if customer already confirmed (CLIENT_CONFIRMED status)
                    if (job.status == JobStatus.CLIENT_CONFIRMED) {
                        // Waiting for provider to confirm payment
                        PaymentWaitingContent(
                            providerName = providerName,
                            amount = totalAmount
                        )
                    } else if (onRatingChange != null) {
                        // Customer needs to confirm - show payment info + rating
                        CustomerConfirmationContent(
                            providerName = providerName,
                            amount = totalAmount,
                            isCash = isCash,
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
            }
            else -> {}
        }

        // Action buttons for current step
        StepActionButtons(
            job = job,
            actions = actions,
            currentStep = stepDef.status
        )
    }
}

/**
 * Content shown when customer is waiting for provider to confirm payment.
 */
@Composable
private fun PaymentWaitingContent(
    providerName: String,
    amount: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = TimelineColors.blue.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Inasubiri uthibitisho",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = TimelineColors.blue
            )
            Text(
                text = "$providerName athibitishe umempatia malipo ya TZS ${"%,d".format(amount)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * Customer confirmation content with payment info, rating and optional review.
 */
@Composable
private fun CustomerConfirmationContent(
    providerName: String,
    amount: Int,
    isCash: Boolean,
    rating: Int,
    onRatingChange: (Int) -> Unit,
    review: String,
    onReviewChange: ((String) -> Unit)?,
    onConfirm: (() -> Unit)?,
    isConfirming: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Payment instructions
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            )
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Malipo",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isCash) {
                        "Mlipe $providerName kiasi cha TZS ${"%,d".format(amount)} kwa taslimu"
                    } else {
                        "Bonyeza kitufe hapa chini kutuma malipo ya TZS ${"%,d".format(amount)} kwa $providerName"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // Rating section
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
