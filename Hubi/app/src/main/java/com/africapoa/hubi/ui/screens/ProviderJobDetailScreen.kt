package com.africapoa.hubi.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.africapoa.hubi.data.dto.ProviderJobDto
import com.africapoa.hubi.data.repository.ProviderDashboardRepository
import com.africapoa.hubi.ui.components.HubiScaffold
import com.africapoa.hubi.ui.jobs.JobTimeline
import com.africapoa.hubi.ui.jobs.TimelineActions
import com.africapoa.hubi.ui.jobs.toUnifiedJobState
import com.africapoa.hubi.utils.Lang
import kotlinx.coroutines.launch

/**
 * Provider's view of a job detail with timeline and actions.
 * Uses the unified JobTimeline component.
 */
@Composable
fun ProviderJobDetailScreen(
    jobId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember { ProviderDashboardRepository(context) }
    val scope = rememberCoroutineScope()

    var job by remember { mutableStateOf<ProviderJobDto?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    // Loading states for actions
    var isEnRouteLoading by remember { mutableStateOf(false) }
    var isArrivedLoading by remember { mutableStateOf(false) }
    var isStartingJob by remember { mutableStateOf(false) }
    var isCompletingJob by remember { mutableStateOf(false) }
    var isConfirmingPayment by remember { mutableStateOf(false) }
    var updatingItemId by remember { mutableStateOf<Int?>(null) }
    var showPhotoViewer by remember { mutableStateOf(false) }

    // Fetch job from API
    suspend fun fetchJobFromApi(): ProviderJobDto? {
        var result: ProviderJobDto? = null
        repository.getProviderJobs("all").fold(
            onSuccess = { allJobs ->
                result = allJobs.find { it.publicId == jobId || it.jobId.toString() == jobId }
            },
            onFailure = { /* ignore */ }
        )
        return result
    }

    // Initial load with loading indicator
    fun loadJob() {
        scope.launch {
            isLoading = true
            error = null
            val result = fetchJobFromApi()
            if (result != null) {
                job = result
            } else if (job == null) {
                error = "Kazi haipatikani"
            }
            isLoading = false
        }
    }

    // Silent background refresh (no loading indicator)
    fun refreshJob() {
        scope.launch {
            fetchJobFromApi()?.let { job = it }
        }
    }

    fun markEnRoute() {
        val currentJob = job ?: return
        isEnRouteLoading = true
        job = currentJob.copy(status = "en_route")

        scope.launch {
            repository.markJobEnRoute(currentJob.jobId).fold(
                onSuccess = { /* Already updated */ },
                onFailure = { job = currentJob }
            )
            isEnRouteLoading = false
        }
    }

    fun markArrived() {
        val currentJob = job ?: return
        isArrivedLoading = true
        job = currentJob.copy(status = "arrived")

        scope.launch {
            repository.markJobArrived(currentJob.jobId).fold(
                onSuccess = { /* Already updated */ },
                onFailure = { job = currentJob }
            )
            isArrivedLoading = false
        }
    }

    fun startJob() {
        val currentJob = job ?: return
        isStartingJob = true
        job = currentJob.copy(status = "in_progress")

        scope.launch {
            repository.updateJobStatus(currentJob.jobId, "in_progress").fold(
                onSuccess = { /* Already updated */ },
                onFailure = { job = currentJob }
            )
            isStartingJob = false
        }
    }

    fun completeJob() {
        val currentJob = job ?: return
        isCompletingJob = true
        job = currentJob.copy(status = "provider_completed")

        scope.launch {
            repository.updateJobStatus(currentJob.jobId, "provider_completed").fold(
                onSuccess = { /* Already updated */ },
                onFailure = { job = currentJob }
            )
            isCompletingJob = false
        }
    }

    fun confirmPayment() {
        val currentJob = job ?: return
        isConfirmingPayment = true
        job = currentJob.copy(status = "completed", platformFeeStatus = "paid")

        scope.launch {
            repository.confirmPaymentReceived(currentJob.jobId).fold(
                onSuccess = { /* Already updated */ },
                onFailure = { job = currentJob }
            )
            isConfirmingPayment = false
        }
    }

    fun updateItemStatus(itemId: Int, newStatus: String) {
        val currentJob = job ?: return
        updatingItemId = itemId
        val updatedItems = currentJob.items.map { item ->
            if (item.id == itemId) item.copy(status = newStatus) else item
        }
        job = currentJob.copy(items = updatedItems)

        scope.launch {
            repository.updateJobItemStatus(currentJob.jobId, itemId, newStatus).fold(
                onSuccess = { /* Already updated */ },
                onFailure = { job = currentJob }
            )
            updatingItemId = null
        }
    }

    fun callCustomer() {
        job?.customerPhone?.let { phone ->
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
            context.startActivity(intent)
        }
    }

    fun navigateToCustomer() {
        val currentJob = job ?: return
        if (currentJob.locationLat != null && currentJob.locationLng != null) {
            val uri = Uri.parse("google.navigation:q=${currentJob.locationLat},${currentJob.locationLng}")
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage("com.google.android.apps.maps")
            }
            try {
                context.startActivity(intent)
            } catch (e: Exception) {
                // Fallback to browser
                val browserUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${currentJob.locationLat},${currentJob.locationLng}")
                context.startActivity(Intent(Intent.ACTION_VIEW, browserUri))
            }
        }
    }

    LaunchedEffect(jobId) {
        loadJob()
    }

    // Listen for WebSocket updates - silent background refresh
    LaunchedEffect(Unit) {
        com.africapoa.hubi.services.WebSocketService.events.collect { event ->
            if (event.type == com.africapoa.hubi.services.WebSocketEventType.JOB_STATUS_CHANGED) {
                val eventPublicId = event.data["public_id"]?.toString()
                val eventFormattedId = event.data["formatted_job_id"]?.toString()
                val eventNumericId = event.data["job_id"]?.toString()
                val eventJobId = eventPublicId ?: eventFormattedId ?: eventNumericId ?: event.jobId

                if (eventJobId == jobId ||
                    job?.publicId == eventPublicId ||
                    job?.jobId.toString() == eventNumericId ||
                    eventFormattedId == "HB${String.format("%06d", job?.jobId ?: 0)}"
                ) {
                    refreshJob() // Silent background refresh
                }
            }
        }
    }

    // Photo viewer dialog
    if (showPhotoViewer && !job?.customerPhoto.isNullOrBlank()) {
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
                    model = job?.customerPhoto,
                    contentDescription = "Picha ya ${job?.customerName}",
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

    HubiScaffold(
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Work, contentDescription = null, modifier = Modifier.size(24.dp))
                Text(Lang.str("providerJobs.jobDetail.title"))
            }
        },
        onBack = onBack,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) { paddingValues ->
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            error != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.Error,
                        null,
                        modifier = Modifier.size(64.dp),
                        tint = Color.Gray
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(error ?: "", color = Color.Gray)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { loadJob() }) {
                        Text(Lang.str("common.retry"))
                    }
                }
            }
            job != null -> {
                val currentJob = job!!
                val unifiedJob = currentJob.toUnifiedJobState()

                val actions = TimelineActions(
                    onCall = { callCustomer() },
                    onNavigate = if (currentJob.locationLat != null && currentJob.locationLng != null) {
                        { navigateToCustomer() }
                    } else null,
                    onPhotoClick = if (!currentJob.customerPhoto.isNullOrBlank()) {
                        { showPhotoViewer = true }
                    } else null,
                    onProviderEnRoute = { markEnRoute() },
                    onProviderArrived = { markArrived() },
                    onStartJob = { startJob() },
                    onCompleteJob = { completeJob() },
                    onConfirmPayment = { confirmPayment() },
                    onUpdateItemStatus = { itemId, status -> updateItemStatus(itemId, status) },
                    isEnRouteLoading = isEnRouteLoading,
                    isArrivedLoading = isArrivedLoading,
                    isStartingJob = isStartingJob,
                    isCompletingJob = isCompletingJob,
                    isConfirmingPayment = isConfirmingPayment,
                    isUpdatingItem = updatingItemId
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    JobTimeline(
                        job = unifiedJob,
                        actions = actions
                    )
                }
            }
        }
    }
}
