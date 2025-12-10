package com.africapoa.hubi.ui.screens

import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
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
import com.africapoa.hubi.data.booking.BookingConfirmation
import com.africapoa.hubi.data.booking.BookingRepository
import com.africapoa.hubi.data.booking.JobStatus
import com.africapoa.hubi.services.NotificationHelper
import com.africapoa.hubi.services.WebSocketEventType
import com.africapoa.hubi.services.WebSocketService
import com.africapoa.hubi.ui.jobs.JobTimeline
import com.africapoa.hubi.ui.jobs.TimelineActions
import com.africapoa.hubi.ui.jobs.toUnifiedJobState
import com.africapoa.hubi.ui.map.launchDialer
import com.africapoa.hubi.ui.theme.StatusGradient
import com.africapoa.hubi.utils.Lang
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Customer's view of a job/booking status with timeline.
 * Uses the unified JobTimeline component.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobStatusScreen(
    provider: ServiceProvider,
    initialConfirmation: BookingConfirmation,
    onBack: () -> Unit,
    onViewOnMap: () -> Unit,
    onConfirmJob: ((String) -> Unit)? = null
) {
    var currentStatus by remember { mutableStateOf(initialConfirmation) }
    var isRefreshing by remember { mutableStateOf(false) }
    var lastError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Loading states
    var isSubmittingConfirm by remember { mutableStateOf(false) }
    var isMarkingEnRoute by remember { mutableStateOf(false) }
    var isMarkingArrived by remember { mutableStateOf(false) }

    // Rating state for confirmation
    var rating by remember { mutableStateOf(0) }
    var review by remember { mutableStateOf("") }

    // Photo viewer state
    var showPhotoViewer by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    // Dismiss notification when screen opens
    LaunchedEffect(initialConfirmation.jobId) {
        NotificationHelper.dismissJobNotification(context, initialConfirmation.jobId)
    }

    // Initial refresh
    LaunchedEffect(initialConfirmation.jobId) {
        delay(500)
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

    // WebSocket listener
    LaunchedEffect(initialConfirmation.jobId) {
        WebSocketService.events.collect { event ->
            if (event.type != WebSocketEventType.JOB_STATUS_CHANGED) return@collect

            val eventPublicId = event.data["public_id"]?.toString()
            val eventFormattedId = event.data["formatted_job_id"]?.toString()
            val eventNumericId = event.data["job_id"]?.toString()
            val ourJobId = initialConfirmation.jobId

            val isMatch = ourJobId == eventPublicId ||
                    ourJobId == eventFormattedId ||
                    ourJobId == eventNumericId

            if (isMatch) {
                Log.d("JobStatusScreen", "Auto-refreshing due to WebSocket event")
                // Silent background refresh - no loading indicator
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
                    onLoading = { /* Silent refresh - no loading indicator */ }
                )
            }
        }
    }

    // Optimistic UI updates - update status immediately, API call in background
    fun onCustomerEnRoute() {
        val previousStatus = currentStatus
        isMarkingEnRoute = true
        currentStatus = currentStatus.copy(status = JobStatus.EN_ROUTE)  // Optimistic update

        coroutineScope.launch {
            try {
                val result = BookingRepository.updateJobStatus(
                    jobId = previousStatus.jobId,
                    newStatus = JobStatus.EN_ROUTE
                )
                if (!result.success) {
                    currentStatus = previousStatus  // Revert on failure
                    lastError = result.message
                }
            } catch (e: Exception) {
                currentStatus = previousStatus  // Revert on failure
                lastError = e.message ?: "Imeshindikana kusasisha hali"
            } finally {
                isMarkingEnRoute = false
            }
        }
    }

    fun onCustomerArrived() {
        val previousStatus = currentStatus
        isMarkingArrived = true
        currentStatus = currentStatus.copy(status = JobStatus.ARRIVED)  // Optimistic update

        coroutineScope.launch {
            try {
                val result = BookingRepository.updateJobStatus(
                    jobId = previousStatus.jobId,
                    newStatus = JobStatus.ARRIVED
                )
                if (!result.success) {
                    currentStatus = previousStatus  // Revert on failure
                    lastError = result.message
                }
            } catch (e: Exception) {
                currentStatus = previousStatus  // Revert on failure
                lastError = e.message ?: "Imeshindikana kusasisha hali"
            } finally {
                isMarkingArrived = false
            }
        }
    }

    fun onConfirmJobCompletion(confirmRating: Int, confirmReview: String?) {
        val previousStatus = currentStatus
        isSubmittingConfirm = true
        currentStatus = currentStatus.copy(status = JobStatus.CLIENT_CONFIRMED)  // Optimistic update

        coroutineScope.launch {
            try {
                val result = BookingRepository.clientConfirmJob(
                    jobId = previousStatus.jobId,
                    rating = confirmRating,
                    review = confirmReview
                )
                if (!result.success) {
                    currentStatus = previousStatus  // Revert on failure
                    lastError = result.message
                }
            } catch (e: Exception) {
                currentStatus = previousStatus  // Revert on failure
                lastError = e.message ?: "Imeshindikana kuthibitisha"
            } finally {
                isSubmittingConfirm = false
            }
        }
    }

    // Photo viewer dialog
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
                IconButton(
                    onClick = { showPhotoViewer = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(Icons.Default.Close, "Funga", tint = Color.White)
                }
            }
        }
    }

    // Convert to unified state
    val unifiedJob = currentStatus.toUnifiedJobState(provider)

    val actions = TimelineActions(
        onCall = if (!provider.phoneNumber.isNullOrBlank()) {
            { launchDialer(context, provider.phoneNumber.orEmpty()) }
        } else null,
        onNavigate = if (provider.latitude != null && provider.longitude != null) {
            { onViewOnMap() }
        } else null,
        onViewLivePath = { onViewOnMap() },
        onPhotoClick = if (!provider.imageUrl.isNullOrBlank()) {
            { showPhotoViewer = true }
        } else null,
        onCustomerEnRoute = if (currentStatus.serviceModel == "at_location") {
            { onCustomerEnRoute() }
        } else null,
        onCustomerArrived = if (currentStatus.serviceModel == "at_location") {
            { onCustomerArrived() }
        } else null,
        onConfirmJob = { r, rev -> onConfirmJobCompletion(r, rev) },
        isEnRouteLoading = isMarkingEnRoute,
        isArrivedLoading = isMarkingArrived,
        isConfirming = isSubmittingConfirm
    )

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
                            "Mwenendo wa Ombi",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Ombi #${initialConfirmation.jobId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }

                    // Menu
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, "Zaidi", tint = Color.White)
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Badilisha ombi") },
                                onClick = { showMenu = false },
                                leadingIcon = { Icon(Icons.Default.Edit, null) }
                            )
                            DropdownMenuItem(
                                text = { Text("Ghairi ombi", color = MaterialTheme.colorScheme.error) },
                                onClick = { showMenu = false },
                                leadingIcon = {
                                    Icon(Icons.Default.Cancel, null, tint = MaterialTheme.colorScheme.error)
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

            // Timeline Section Header
            Text(
                Lang.str("jobStatus.sections.timeline"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            // Unified Timeline
            JobTimeline(
                job = unifiedJob,
                actions = actions,
                rating = rating,
                onRatingChange = { rating = it },
                review = review,
                onReviewChange = { review = it }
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

/**
 * Refresh job status from backend.
 */
private fun refreshJobStatus(
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    jobId: String,
    providerName: String,
    onResult: (BookingConfirmation?) -> Unit,
    onLoading: (Boolean) -> Unit
) {
    coroutineScope.launch {
        onLoading(true)
        try {
            val result = BookingRepository.fetchJobStatus(jobId, providerName)
            onResult(result)
        } catch (e: Exception) {
            Log.e("JobStatusScreen", "Error refreshing job status", e)
            onResult(null)
        } finally {
            onLoading(false)
        }
    }
}
