package com.africapoa.hubi.ui.screens

import android.util.Log
import com.africapoa.hubi.utils.Lang
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.africapoa.hubi.ui.components.Avatar
import com.africapoa.hubi.ui.components.AvatarShape
import com.africapoa.hubi.data.booking.BookingConfirmation
import com.africapoa.hubi.ui.map.launchDialer
import com.africapoa.hubi.data.booking.BookingRepository
import com.africapoa.hubi.data.booking.JobStatus
import com.africapoa.hubi.data.booking.JobItem
import com.africapoa.hubi.data.booking.JobItemStatus
import com.africapoa.hubi.data.booking.calculatePlatformFee
import java.text.NumberFormat
import java.util.Locale
import com.africapoa.hubi.services.WebSocketService
import com.africapoa.hubi.services.WebSocketEventType
import com.africapoa.hubi.services.NotificationHelper
import com.africapoa.hubi.ui.theme.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobStatusScreen(
    provider: ServiceProvider,
    initialConfirmation: BookingConfirmation,
    onBack: () -> Unit,
    onViewOnMap: () -> Unit,
    onConfirmJob: ((String) -> Unit)? = null  // Callback for client to confirm job completion
) {
    var currentStatus by remember { mutableStateOf(initialConfirmation) }
    var isRefreshing by remember { mutableStateOf(false) }
    var lastError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Confirmation state (used by inline confirmation in timeline)
    var isSubmittingConfirm by remember { mutableStateOf(false) }
    var confirmError by remember { mutableStateOf<String?>(null) }

    // Photo viewer state
    var showPhotoViewer by remember { mutableStateOf(false) }

    // Customer en_route state (for at_location jobs)
    var isMarkingEnRoute by remember { mutableStateOf(false) }

    // Customer arrived state (for at_location jobs)
    var isMarkingArrived by remember { mutableStateOf(false) }

    // Dismiss any notification for this job when screen is opened
    LaunchedEffect(initialConfirmation.jobId) {
        NotificationHelper.dismissJobNotification(context, initialConfirmation.jobId)
    }

    // Initial refresh - quick fetch to get full details including items
    LaunchedEffect(initialConfirmation.jobId) {
        delay(500)  // Short delay to allow UI to render first
        refreshJobStatus(
            coroutineScope = coroutineScope,
            jobId = initialConfirmation.jobId,
            providerName = provider.name,
            onResult = { confirmation ->
                confirmation?.let { currentStatus = it }
                    ?: run { lastError = "Hakuna mrejesho" }
            },
            onLoading = { isRefreshing = it }
        )
    }

    // Listen for WebSocket events to auto-refresh
    LaunchedEffect(initialConfirmation.jobId) {
        WebSocketService.events.collect { event ->
            if (event.type != WebSocketEventType.JOB_STATUS_CHANGED) return@collect

            // Backend sends multiple ID formats - check all of them
            val eventPublicId = event.data["public_id"]?.toString()
            val eventFormattedId = event.data["formatted_job_id"]?.toString()
            val eventNumericId = event.data["job_id"]?.toString()
            val ourJobId = initialConfirmation.jobId

            Log.d("JobStatusScreen", "WebSocket event: public_id=$eventPublicId, formatted=$eventFormattedId, numeric=$eventNumericId, ourJobId=$ourJobId")

            // Match against any ID format (handles old bookings with HB format and new with public_id)
            val isMatch = ourJobId == eventPublicId ||
                          ourJobId == eventFormattedId ||
                          ourJobId == eventNumericId

            if (isMatch) {
                Log.d("JobStatusScreen", "Auto-refreshing due to WebSocket event match")
                refreshJobStatus(
                    coroutineScope = coroutineScope,
                    jobId = initialConfirmation.jobId,
                    providerName = provider.name,
                    onResult = { confirmation ->
                        confirmation?.let {
                            currentStatus = it
                            lastError = null
                        }
                    },
                    onLoading = { isRefreshing = it }
                )
            }
        }
    }

    // Menu state
    var showMenu by remember { mutableStateOf(false) }

    // Full-screen photo viewer dialog
    if (showPhotoViewer && !provider.imageUrl.isNullOrBlank()) {
        Dialog(
            onDismissRequest = { showPhotoViewer = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable { showPhotoViewer = false },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = provider.imageUrl,
                    contentDescription = "Picha ya ${provider.name}",
                    modifier = Modifier.fillMaxWidth(),
                    contentScale = ContentScale.Fit
                )
                // Close button
                IconButton(
                    onClick = { showPhotoViewer = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Funga",
                        tint = Color.White
                    )
                }
            }
        }
    }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(StatusGradient)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Rudi",
                            tint = Color.White
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Ombi #${initialConfirmation.jobId}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            provider.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }

                    // More options menu
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "Zaidi",
                                tint = Color.White
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Badilisha ombi") },
                                onClick = {
                                    showMenu = false
                                    // TODO: Modify booking
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Edit, contentDescription = null)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Ghairi ombi", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showMenu = false
                                    // TODO: Cancel booking
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Cancel,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            // Provider Summary Card with Cost Details
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    // Provider info row
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Provider photo - clickable for fullscreen
                        Box(
                            modifier = Modifier.clickable(
                                enabled = !provider.imageUrl.isNullOrBlank()
                            ) { showPhotoViewer = true }
                        ) {
                            Avatar(
                                imageUrl = provider.imageUrl,
                                size = 56.dp,
                                shape = AvatarShape.Circle
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                provider.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${provider.category} · ${provider.areaName ?: "Karibu nawe"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Call button
                        if (provider.phoneNumber?.isNotBlank() == true) {
                            FilledTonalIconButton(
                                onClick = { launchDialer(context, provider.phoneNumber.orEmpty()) }
                            ) {
                                Icon(
                                    Icons.Default.Phone,
                                    contentDescription = "Piga simu",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Cost details section (if price available)
                    if (currentStatus.priceExpectation > 0) {
                        val numberFormat = remember { java.text.NumberFormat.getNumberInstance(java.util.Locale.getDefault()) }
                        val platformFee = if (currentStatus.platformFee > 0) currentStatus.platformFee else calculatePlatformFee(currentStatus.priceExpectation)
                        val isPaid = currentStatus.platformFeeStatus == "paid"

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )

                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Show individual service items if available
                            if (currentStatus.items.isNotEmpty()) {
                                currentStatus.items.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            item.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "TZS ${numberFormat.format(item.price)}",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            } else {
                                // Fallback: show total service cost
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "Bei ya huduma",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "TZS ${numberFormat.format(currentStatus.priceExpectation)}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Ada ya Hubi",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "TZS ${numberFormat.format(platformFee)}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Jumla",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "TZS ${numberFormat.format(currentStatus.priceExpectation + platformFee)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Surface(
                                        color = if (isPaid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = if (isPaid) "Imelipwa" else "Inasubiri",
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Timeline Section
            Text(
                "Mwenendo wa ombi",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            TimelineView(
                currentStatus = currentStatus.status,
                onViewLivePath = {
                    // TODO: Implement live path tracking - show provider's journey to client
                    onViewOnMap()
                },
                items = currentStatus.items,
                onConfirmJob = { rating, review ->
                    coroutineScope.launch {
                        isSubmittingConfirm = true
                        confirmError = null
                        try {
                            val result = BookingRepository.clientConfirmJob(
                                jobId = currentStatus.jobId,
                                rating = rating,
                                review = review
                            )
                            if (result.success) {
                                // Optimistic update - don't refresh, just update status
                                currentStatus = currentStatus.copy(status = JobStatus.CLIENT_CONFIRMED)
                            } else {
                                confirmError = result.message
                            }
                        } catch (e: Exception) {
                            confirmError = e.message ?: "Imeshindikana kuthibitisha"
                        } finally {
                            isSubmittingConfirm = false
                        }
                    }
                },
                isConfirming = isSubmittingConfirm,
                // Payment info for Malipo step
                paymentAmount = currentStatus.priceExpectation,
                paymentMethod = currentStatus.paymentMethod,
                platformFeeStatus = currentStatus.platformFeeStatus,
                providerName = provider.name,
                onTriggerPayment = {
                    // TODO: Implement mobile money payment trigger
                },
                // Customer en_route for at_location jobs
                serviceModel = currentStatus.serviceModel,
                isMarkingEnRoute = isMarkingEnRoute,
                onCustomerEnRoute = {
                    coroutineScope.launch {
                        isMarkingEnRoute = true
                        try {
                            val result = BookingRepository.updateJobStatus(
                                jobId = currentStatus.jobId,
                                newStatus = JobStatus.EN_ROUTE
                            )
                            if (result.success) {
                                // Update local status optimistically
                                currentStatus = currentStatus.copy(status = JobStatus.EN_ROUTE)
                            } else {
                                lastError = result.message
                            }
                        } catch (e: Exception) {
                            lastError = e.message ?: "Imeshindikana kusasisha hali"
                        } finally {
                            isMarkingEnRoute = false
                        }
                    }
                },
                // Customer arrived for at_location jobs
                isMarkingArrived = isMarkingArrived,
                onCustomerArrived = {
                    coroutineScope.launch {
                        isMarkingArrived = true
                        try {
                            val result = BookingRepository.updateJobStatus(
                                jobId = currentStatus.jobId,
                                newStatus = JobStatus.ARRIVED
                            )
                            if (result.success) {
                                // Update local status optimistically
                                currentStatus = currentStatus.copy(status = JobStatus.ARRIVED)
                            } else {
                                lastError = result.message
                            }
                        } catch (e: Exception) {
                            lastError = e.message ?: "Imeshindikana kusasisha hali"
                        } finally {
                            isMarkingArrived = false
                        }
                    }
                }
            )

            // Error message
            AnimatedVisibility(
                visible = lastError != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                lastError?.let { error ->
                    Text(
                        text = error,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.errorContainer,
                                RoundedCornerShape(8.dp)
                            )
                            .padding(12.dp),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

}

@Composable
private fun TimelineView(
    currentStatus: JobStatus,
    // Action callback for viewing live path (EN_ROUTE and ARRIVED only)
    onViewLivePath: (() -> Unit)? = null,
    // Job items for subservice tracking in IN_PROGRESS step
    items: List<JobItem> = emptyList(),
    // Confirmation flow for PROVIDER_COMPLETED status
    onConfirmJob: ((rating: Int, review: String?) -> Unit)? = null,
    isConfirming: Boolean = false,
    // Payment info for Malipo step
    paymentAmount: Int = 0,
    paymentMethod: String = "cash",
    platformFeeStatus: String = "pending",
    providerName: String = "",
    onTriggerPayment: (() -> Unit)? = null,
    // Service model and customer en_route/arrived actions
    serviceModel: String = "home_visit",
    onCustomerEnRoute: (() -> Unit)? = null,
    isMarkingEnRoute: Boolean = false,
    onCustomerArrived: (() -> Unit)? = null,
    isMarkingArrived: Boolean = false
) {
    var expandedStepIndex by remember { mutableStateOf<Int?>(null) }

    // Timeline steps differ based on service model
    val isAtLocation = serviceModel == "at_location"

    val timelineSteps = listOf(
        TimelineStep(
            status = JobStatus.ACCEPTED,
            title = "Imekubaliwa",
            description = if (isAtLocation)
                "Bonyeza 'Ninaanza safari' unapoanza kwenda"
            else
                "Mtoa huduma amekubali ombi lako",
            detailTitle = "Ombi Limekubaliwa",
            detailDescription = if (isAtLocation)
                "Mtoa huduma amekubali. Bonyeza 'Ninaanza safari' unapoanza safari kwenda kwake."
            else
                "Mtoa huduma amekubali kufanya kazi yako. Sasa anajiandaa kuja kwako."
        ),
        TimelineStep(
            status = JobStatus.EN_ROUTE,
            title = if (isAtLocation) "Uko njiani" else "Ameanza kuja",
            description = if (isAtLocation)
                "Unaenda kwa mtoa huduma"
            else
                "Mtoa huduma yuko njiani",
            detailTitle = if (isAtLocation) "Uko Njiani" else "Mtoa Huduma Njiani",
            detailDescription = if (isAtLocation)
                "Uko njiani kwenda kwa mtoa huduma. Fika salama!"
            else
                "Mtoa huduma ameanza safari kwenda kwako. Utapokea taarifa atakapofika."
        ),
        TimelineStep(
            status = JobStatus.ARRIVED,
            title = "Amefika",
            description = if (isAtLocation)
                "Umefika kwa mtoa huduma"
            else
                "Mtoa huduma amefika",
            detailTitle = "Amefika",
            detailDescription = if (isAtLocation)
                "Umefika kwa mtoa huduma. Kazi inaanza!"
            else
                "Mtoa huduma yuko tayari kuanza kazi. Hakikisha umemkaribisha vizuri."
        ),
        TimelineStep(
            status = JobStatus.IN_PROGRESS,
            title = "Inaendelea",
            description = "Huduma inaendelea",
            detailTitle = "Kazi Inaendelea",
            detailDescription = "Mtoa huduma anafanya kazi. Mpe muda wa kutosha na msaada unaohitajika."
        ),
        TimelineStep(
            status = JobStatus.COMPLETED,
            title = "Kumalizika",
            description = "Huduma imekamilika",
            detailTitle = "Kazi Imekamilika",
            detailDescription = "Huduma imekamilika. Tafadhali thibitisha kazi na toa ukadiriaji wako."
        ),
        // Payment step - uses CLIENT_CONFIRMED as virtual status
        TimelineStep(
            status = JobStatus.CLIENT_CONFIRMED,
            title = "Malipo",
            description = if (currentStatus == JobStatus.COMPLETED) "Malipo yamethibitishwa" else "Inasubiri mtoa huduma kuthibitisha",
            detailTitle = "Malipo",
            detailDescription = if (currentStatus == JobStatus.COMPLETED)
                "Malipo yamekamilika"
            else
                "Umethitibisha kazi imekamilika. Inasubiri mtoa huduma kuthibitisha malipo."
        )
    )

    // Map statuses to timeline index (6 steps now: 0-5)
    val currentIndex = when (currentStatus) {
        JobStatus.REQUESTED -> -1  // Before first step
        JobStatus.ACCEPTED -> 0
        JobStatus.EN_ROUTE -> 1
        JobStatus.ARRIVED -> 2
        JobStatus.IN_PROGRESS -> 3
        JobStatus.PROVIDER_COMPLETED -> 3  // Shows up to IN_PROGRESS, waiting for client confirm
        JobStatus.CLIENT_CONFIRMED -> 5  // Payment step is active (index 5)
        JobStatus.COMPLETED -> 5  // Payment step completed
        else -> -1
    }

    // Auto-expand appropriate step based on status
    LaunchedEffect(currentStatus, isAtLocation) {
        expandedStepIndex = when (currentStatus) {
            JobStatus.ACCEPTED -> if (isAtLocation) 0 else null  // Show "Ninaanza safari" button for at_location
            JobStatus.PROVIDER_COMPLETED -> 4  // Kumalizika step
            JobStatus.CLIENT_CONFIRMED -> 5  // Malipo step
            else -> null
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        timelineSteps.forEachIndexed { index, step ->
            val isCompleted = index < currentIndex
            val isActive = index == currentIndex
            val isLast = index == timelineSteps.lastIndex
            val isClickable = index <= currentIndex && currentIndex >= 0
            val isExpanded = expandedStepIndex == index

            // For COMPLETED step, show it when PROVIDER_COMPLETED (waiting for client confirm)
            val showCompletedStep = step.status == JobStatus.COMPLETED &&
                (currentStatus == JobStatus.PROVIDER_COMPLETED || currentStatus == JobStatus.COMPLETED)

            TimelineStepItem(
                step = step,
                isCompleted = isCompleted,
                isActive = isActive || (step.status == JobStatus.COMPLETED && currentStatus == JobStatus.PROVIDER_COMPLETED),
                showLine = !isLast,
                isClickable = isClickable || showCompletedStep,
                isExpanded = isExpanded,
                onClick = if (isClickable || showCompletedStep) {
                    { expandedStepIndex = if (isExpanded) null else index }
                } else null,
                // Pass live path callback only for EN_ROUTE and ARRIVED
                onViewLivePath = if (step.status == JobStatus.EN_ROUTE || step.status == JobStatus.ARRIVED) {
                    onViewLivePath
                } else null,
                // Pass job items only for IN_PROGRESS step
                items = if (step.status == JobStatus.IN_PROGRESS) items else emptyList(),
                // Pass confirmation callback for COMPLETED step when status is PROVIDER_COMPLETED
                showConfirmation = step.status == JobStatus.COMPLETED && currentStatus == JobStatus.PROVIDER_COMPLETED,
                onConfirmJob = onConfirmJob,
                isConfirming = isConfirming,
                // Payment info for CLIENT_CONFIRMED step
                paymentAmount = paymentAmount,
                paymentMethod = paymentMethod,
                platformFeeStatus = platformFeeStatus,
                providerName = providerName,
                onTriggerPayment = onTriggerPayment,
                // Customer en_route for at_location jobs (only for ACCEPTED step)
                isAtLocation = isAtLocation,
                onCustomerEnRoute = if (step.status == JobStatus.ACCEPTED) onCustomerEnRoute else null,
                isMarkingEnRoute = isMarkingEnRoute,
                // Customer arrived for at_location jobs (only for EN_ROUTE step)
                onCustomerArrived = if (step.status == JobStatus.EN_ROUTE) onCustomerArrived else null,
                isMarkingArrived = isMarkingArrived
            )
        }
    }
}

data class TimelineStep(
    val status: JobStatus,
    val title: String,
    val description: String,
    val detailTitle: String = "",
    val detailDescription: String = "",
    // Dynamic data that can be populated from job details
    val timestamp: String? = null,        // When this status was reached
    val distanceKm: Double? = null,       // For EN_ROUTE - distance to destination
    val estimatedMinutes: Int? = null,    // ETA in minutes
    val providerLocation: Pair<Double, Double>? = null  // Live location for tracking
)

@Composable
private fun TimelineStepItem(
    step: TimelineStep,
    isCompleted: Boolean,
    isActive: Boolean,
    showLine: Boolean,
    isClickable: Boolean = false,
    isExpanded: Boolean = false,
    onClick: (() -> Unit)? = null,
    // Action callback for viewing live path (EN_ROUTE and ARRIVED only)
    onViewLivePath: (() -> Unit)? = null,
    // Job items for subservice checklist (IN_PROGRESS only)
    items: List<JobItem> = emptyList(),
    // Confirmation flow for COMPLETED step when status is PROVIDER_COMPLETED
    showConfirmation: Boolean = false,
    onConfirmJob: ((rating: Int, review: String?) -> Unit)? = null,
    isConfirming: Boolean = false,
    // Payment info for Malipo step (CLIENT_CONFIRMED)
    paymentAmount: Int = 0,
    paymentMethod: String = "cash",
    platformFeeStatus: String = "pending",
    providerName: String = "",
    onTriggerPayment: (() -> Unit)? = null,
    // Customer en_route/arrived for at_location jobs
    isAtLocation: Boolean = false,
    onCustomerEnRoute: (() -> Unit)? = null,
    isMarkingEnRoute: Boolean = false,
    onCustomerArrived: (() -> Unit)? = null,
    isMarkingArrived: Boolean = false
) {
    val statusColor = when (step.status) {
        JobStatus.ACCEPTED -> Color(0xFF4CAF50)
        JobStatus.EN_ROUTE -> Color(0xFF9C27B0)
        JobStatus.ARRIVED -> Color(0xFF00BCD4)
        JobStatus.IN_PROGRESS -> Color(0xFFFF9800)
        JobStatus.COMPLETED -> Color(0xFF2196F3)
        JobStatus.CLIENT_CONFIRMED -> Color(0xFF4CAF50)  // Green for payment step
        else -> MaterialTheme.colorScheme.primary
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isClickable && onClick != null) {
                        Modifier.clickable(onClick = onClick)
                    } else {
                        Modifier
                    }
                )
                .padding(vertical = 4.dp)
        ) {
            // Timeline indicator column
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
                                isActive -> MaterialTheme.colorScheme.primary
                                isCompleted -> MaterialTheme.colorScheme.primary
                                else -> Color.Transparent
                            },
                            shape = CircleShape
                        )
                        .border(
                            width = 2.dp,
                            color = when {
                                isCompleted || isActive -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.outline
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
                                .background(MaterialTheme.colorScheme.surface, CircleShape)
                        )
                    }
                }

                // Connecting line (only show if not expanded, or show shorter line)
                if (showLine) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(if (isExpanded) 8.dp else 48.dp)
                            .background(
                                color = if (isCompleted)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.outline
                            )
                    )
                }
            }

            Spacer(Modifier.width(16.dp))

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
                        text = step.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isCompleted || isActive)
                            MaterialTheme.colorScheme.onSurface
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    // Show expand/collapse indicator for clickable items
                    if (isClickable) {
                        Icon(
                            if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "Funga" else "Fungua",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                // Timestamp and description on same line or stacked
                if (step.timestamp != null && (isCompleted || isActive)) {
                    Text(
                        text = "saa ${step.timestamp}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isActive) statusColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal
                    )
                } else {
                    Text(
                        text = step.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isActive && !isExpanded) {
                    Text(
                        text = "● Sasa hivi",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Expandable detail section - smooth expand/collapse with fade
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
                                .background(
                                    if (isCompleted)
                                        MaterialTheme.colorScheme.primary
                                    else
                                        MaterialTheme.colorScheme.outline
                                )
                        )
                    }
                }

                Spacer(Modifier.width(16.dp))

                // Detail content - subtle, blends with page
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = if (showLine) 20.dp else 8.dp, end = 8.dp)
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Status icon and current badge inline
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            when (step.status) {
                                JobStatus.ACCEPTED -> Icons.Default.CheckCircle
                                JobStatus.EN_ROUTE -> Icons.Default.DirectionsCar
                                JobStatus.ARRIVED -> Icons.Default.LocationOn
                                JobStatus.IN_PROGRESS -> Icons.Default.AutoMode
                                JobStatus.COMPLETED -> Icons.Default.TaskAlt
                                else -> Icons.Default.Info
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = statusColor
                        )
                        if (isActive) {
                            Text(
                                text = "● Hatua ya sasa",
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Detailed description
                    Text(
                        text = step.detailDescription.ifEmpty { step.description },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Dynamic content based on step type
                    when (step.status) {
                        JobStatus.ACCEPTED -> {
                            // Show customer en_route button for at_location jobs
                            if (isAtLocation && isActive && onCustomerEnRoute != null) {
                                Button(
                                    onClick = onCustomerEnRoute,
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !isMarkingEnRoute,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    if (isMarkingEnRoute) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            Icons.Default.DirectionsCar,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        Lang.str("booking.customerEnRoute.button"),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        JobStatus.EN_ROUTE, JobStatus.ARRIVED -> {
                            // Show distance and ETA for en_route
                            if (step.distanceKm != null || step.estimatedMinutes != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            statusColor.copy(alpha = 0.1f),
                                            RoundedCornerShape(6.dp)
                                        )
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    step.distanceKm?.let { km ->
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "%.1f km".format(km),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = statusColor
                                            )
                                            Text(
                                                text = "Umbali",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    step.estimatedMinutes?.let { mins ->
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "$mins dk",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = statusColor
                                            )
                                            Text(
                                                text = "Muda",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            // View live path button for EN_ROUTE and ARRIVED
                            if (isActive && onViewLivePath != null) {
                                Button(
                                    onClick = onViewLivePath,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = statusColor
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Map,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (step.status == JobStatus.EN_ROUTE) "Fuatilia njia" else "Ona mahali",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }

                            // Customer "Nimefika" button for at_location jobs in EN_ROUTE step
                            if (step.status == JobStatus.EN_ROUTE && isAtLocation && isActive && onCustomerArrived != null) {
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = onCustomerArrived,
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !isMarkingArrived,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF00BCD4)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    if (isMarkingArrived) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            Icons.Default.LocationOn,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "Nimefika",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        JobStatus.IN_PROGRESS -> {
                            // Subservice checklist for tracking individual items
                            if (items.isNotEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            statusColor.copy(alpha = 0.08f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Huduma zinazofanywa:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = statusColor
                                    )
                                    items.forEach { item ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            // Status icon
                                            Icon(
                                                imageVector = when (item.status) {
                                                    JobItemStatus.COMPLETED -> Icons.Default.CheckCircle
                                                    JobItemStatus.IN_PROGRESS -> Icons.Default.AutoMode
                                                    else -> Icons.Default.RadioButtonUnchecked
                                                },
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp),
                                                tint = when (item.status) {
                                                    JobItemStatus.COMPLETED -> Color(0xFF4CAF50)
                                                    JobItemStatus.IN_PROGRESS -> statusColor
                                                    else -> MaterialTheme.colorScheme.outline
                                                }
                                            )
                                            // Item name
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.weight(1f),
                                                color = if (item.status == JobItemStatus.COMPLETED)
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                else
                                                    MaterialTheme.colorScheme.onSurface
                                            )
                                            // Status label
                                            if (item.status == JobItemStatus.IN_PROGRESS) {
                                                Text(
                                                    text = "Sasa",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = statusColor,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                    // Progress indicator
                                    val completedCount = items.count { it.status == JobItemStatus.COMPLETED }
                                    val totalCount = items.size
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        LinearProgressIndicator(
                                            progress = { completedCount.toFloat() / totalCount },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(4.dp),
                                            color = Color(0xFF4CAF50),
                                            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                        )
                                        Text(
                                            text = "$completedCount/$totalCount",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        JobStatus.COMPLETED -> {
                            // Confirmation flow for PROVIDER_COMPLETED status
                            if (showConfirmation && onConfirmJob != null) {
                                var confirmed by remember { mutableStateOf(false) }
                                var rating by remember { mutableStateOf(0) }
                                var review by remember { mutableStateOf("") }

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Confirmation section
                                    if (!confirmed) {
                                        // Show confirm button
                                        Button(
                                            onClick = { confirmed = true },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF4CAF50)
                                            )
                                        ) {
                                            Icon(
                                                Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Thibitisha kazi imekamilika")
                                        }
                                    } else {
                                        // Show confirmed state
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    Color(0xFF4CAF50).copy(alpha = 0.1f),
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = Color(0xFF4CAF50),
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                "Imethibitishwa",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = Color(0xFF4CAF50)
                                            )
                                        }

                                        Spacer(Modifier.height(4.dp))

                                        // Rating section
                                        Text(
                                            "Umeonaje utendaji kazi?",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )

                                        // Star rating
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.Start
                                        ) {
                                            (1..5).forEach { star ->
                                                IconButton(
                                                    onClick = { rating = star },
                                                    modifier = Modifier.size(40.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (star <= rating) Icons.Default.Star else Icons.Default.StarBorder,
                                                        contentDescription = "Nyota $star",
                                                        tint = if (star <= rating) Color(0xFFFFB300) else Color.Gray,
                                                        modifier = Modifier.size(32.dp)
                                                    )
                                                }
                                            }
                                        }

                                        // Review text field
                                        OutlinedTextField(
                                            value = review,
                                            onValueChange = { review = it },
                                            label = { Text("Maoni (si lazima)") },
                                            modifier = Modifier.fillMaxWidth(),
                                            minLines = 2,
                                            maxLines = 3,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                                focusedContainerColor = MaterialTheme.colorScheme.surface
                                            )
                                        )

                                        // Submit button
                                        Button(
                                            onClick = { onConfirmJob(rating, review.ifBlank { null }) },
                                            modifier = Modifier.fillMaxWidth(),
                                            enabled = rating > 0 && !isConfirming,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary
                                            )
                                        ) {
                                            if (isConfirming) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = MaterialTheme.colorScheme.onPrimary
                                                )
                                            } else {
                                                Text("Wasilisha")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        JobStatus.CLIENT_CONFIRMED -> {
                            // Payment step - show payment info and confirmation status
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Payment amount
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = Color(0xFFFFF8E1)
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            "Lipa kwa $providerName",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            "TZS ${String.format("%,d", paymentAmount)}",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF2E7D32)
                                        )

                                        // Payment status
                                        val isPaid = platformFeeStatus == "paid"
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    if (isPaid) Color(0xFF4CAF50).copy(alpha = 0.1f)
                                                    else Color(0xFFFF9800).copy(alpha = 0.1f),
                                                    RoundedCornerShape(4.dp)
                                                )
                                                .padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                if (isPaid) Icons.Default.CheckCircle else Icons.Default.HourglassBottom,
                                                contentDescription = null,
                                                tint = if (isPaid) Color(0xFF4CAF50) else Color(0xFFFF9800),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                if (isPaid) "Malipo yamethibitishwa" else "Inasubiri uthibitisho wa mtoa huduma",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isPaid) Color(0xFF4CAF50) else Color(0xFFFF9800)
                                            )
                                        }
                                    }
                                }

                                // Mobile money payment button (if applicable)
                                if (paymentMethod == "mobile_money" && onTriggerPayment != null && platformFeeStatus != "paid") {
                                    Button(
                                        onClick = onTriggerPayment,
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF2196F3)
                                        )
                                    ) {
                                        Icon(
                                            Icons.Default.Payment,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Lipa sasa kwa M-Pesa")
                                    }
                                }
                            }
                        }

                        else -> { /* Other statuses - just description */ }
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrentStatusCard(
    status: BookingConfirmation,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onConfirmJob: (() -> Unit)? = null  // For client to confirm job completion
) {
    val (containerColor, contentColor) = when (status.status) {
        JobStatus.ACCEPTED -> {
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        }
        JobStatus.EN_ROUTE -> {
            Color(0xFFF3E5F5) to Color(0xFF7B1FA2)  // Purple for en route
        }
        JobStatus.ARRIVED, JobStatus.IN_PROGRESS -> {
            Color(0xFFE0F7FA) to Color(0xFF00838F)  // Cyan for arrived/in progress
        }
        JobStatus.PROVIDER_COMPLETED -> {
            Color(0xFFFFF3E0) to Color(0xFFE65100)  // Orange for awaiting confirmation
        }
        JobStatus.CLIENT_CONFIRMED -> {
            Color(0xFFFFF8E1) to Color(0xFFFF5722)  // Orange for awaiting payment confirmation
        }
        JobStatus.COMPLETED -> {
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        }
        JobStatus.CANCELLED, JobStatus.DISPUTED -> {
            MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        }
        JobStatus.REQUESTED -> {
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        when (status.status) {
                            JobStatus.REQUESTED -> Icons.Default.Schedule
                            JobStatus.ACCEPTED -> Icons.Default.CheckCircle
                            JobStatus.EN_ROUTE -> Icons.Default.DirectionsCar
                            JobStatus.ARRIVED -> Icons.Default.LocationOn
                            JobStatus.IN_PROGRESS -> Icons.Default.AutoMode
                            JobStatus.PROVIDER_COMPLETED -> Icons.Default.HourglassBottom
                            JobStatus.CLIENT_CONFIRMED -> Icons.Default.Payment
                            JobStatus.COMPLETED -> Icons.Default.TaskAlt
                            JobStatus.CANCELLED, JobStatus.DISPUTED -> Icons.Default.Cancel
                        },
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = when (status.status) {
                            JobStatus.REQUESTED -> "Imeombwa"
                            JobStatus.ACCEPTED -> "Imekubaliwa"
                            JobStatus.EN_ROUTE -> "Njiani"
                            JobStatus.ARRIVED -> "Amefika"
                            JobStatus.IN_PROGRESS -> "Inaendelea"
                            JobStatus.PROVIDER_COMPLETED -> "Inasubiri uthibitisho"
                            JobStatus.CLIENT_CONFIRMED -> "Inasubiri malipo"
                            JobStatus.COMPLETED -> "Imekamilika"
                            JobStatus.CANCELLED -> "Imefutwa"
                            JobStatus.DISPUTED -> "Imepingwa"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                }

                IconButton(
                    onClick = onRefresh,
                    enabled = !isRefreshing
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = contentColor
                        )
                    } else {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Sasisha",
                            tint = contentColor
                        )
                    }
                }
            }

            Text(
                text = when (status.status) {
                    JobStatus.PROVIDER_COMPLETED -> "Je umeridhika na kazi?"
                    else -> status.message ?: "Inasubiri ${status.providerName} ajibu."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = contentColor
            )

            status.scheduledAt?.let { scheduledAt ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Timer,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        "Imepangwa kwa $scheduledAt",
                        style = MaterialTheme.typography.bodyMedium,
                        color = contentColor
                    )
                }
            }

            // Show confirm button for provider_completed status
            if (status.status == JobStatus.PROVIDER_COMPLETED && onConfirmJob != null) {
                Button(
                    onClick = onConfirmJob,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Thibitisha na Kadiri")
                }
            }
        }
    }
}

private fun refreshJobStatus(
    coroutineScope: CoroutineScope,
    jobId: String,
    providerName: String,
    onResult: (BookingConfirmation?) -> Unit,
    onLoading: (Boolean) -> Unit
) {
    coroutineScope.launch {
        onLoading(true)
        val result = runCatching { BookingRepository.fetchJobStatus(jobId, providerName) }
        onLoading(false)
        onResult(result.getOrNull())
    }
}

/**
 * Platform fee card - shows job price breakdown and payment status.
 * Displayed when job has a price expectation set.
 */
@Composable
private fun PlatformFeeCard(
    status: BookingConfirmation,
    onPayNow: () -> Unit
) {
    val numberFormat = remember { NumberFormat.getNumberInstance(Locale.getDefault()) }
    val isPaid = status.platformFeeStatus == "paid"
    val isMobileMoney = status.paymentMethod == "mobile_money"
    val jobCompleted = status.status == JobStatus.COMPLETED

    // Calculate fee client-side as fallback if backend returns 0
    val platformFee = if (status.platformFee > 0) {
        status.platformFee
    } else {
        calculatePlatformFee(status.priceExpectation)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isPaid)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            else
                MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        if (isPaid) Icons.Default.CheckCircle else Icons.Default.Payment,
                        contentDescription = null,
                        tint = if (isPaid)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Ada ya Hubi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Payment status badge
                Surface(
                    color = if (isPaid)
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.secondary,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (isPaid) "Imelipwa" else "Inasubiri",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

            // Price breakdown
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Bei ya huduma",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "TZS ${numberFormat.format(status.priceExpectation)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Ada ya Hubi",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "TZS ${numberFormat.format(platformFee)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Jumla",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "TZS ${numberFormat.format(status.priceExpectation + platformFee)}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Payment method info
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    if (isMobileMoney) Icons.Default.PhoneAndroid else Icons.Default.Money,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (isMobileMoney) "Malipo ya simu (M-Pesa/Tigo Pesa)" else "Malipo ya fedha taslimu",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Action section based on status
            if (!isPaid && jobCompleted) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                if (isMobileMoney) {
                    // Mobile money - show pay button
                    Button(
                        onClick = onPayNow,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            Icons.Default.PhoneAndroid,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Lipa sasa kwa M-Pesa")
                    }
                } else {
                    // Cash payment - show instructions
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = "Lipa jumla ya TZS ${numberFormat.format(status.priceExpectation + platformFee)} kwa mtoa huduma.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            } else if (isPaid) {
                // Payment confirmed
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Ada ya Hubi imelipwa. Asante!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
