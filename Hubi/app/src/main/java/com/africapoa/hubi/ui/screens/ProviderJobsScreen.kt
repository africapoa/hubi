package com.africapoa.hubi.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.data.dto.ProviderJobDto
import com.africapoa.hubi.data.repository.ProviderDashboardRepository
import com.africapoa.hubi.ui.components.HubiScaffold
import com.africapoa.hubi.utils.Lang
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun ProviderJobsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember { ProviderDashboardRepository(context) }
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var requestedJobs by remember { mutableStateOf(emptyList<ProviderJobDto>()) }  // New requests
    var activeJobs by remember { mutableStateOf(emptyList<ProviderJobDto>()) }
    var completedJobs by remember { mutableStateOf(emptyList<ProviderJobDto>()) }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showConfirmDialog by remember { mutableStateOf<Pair<ProviderJobDto, String>?>(null) }
    var snackbarMessage by remember { mutableStateOf<String?>(null) }
    var showRatingDialog by remember { mutableStateOf<ProviderJobDto?>(null) }
    var ratingValue by remember { mutableIntStateOf(0) }
    var ratingComment by remember { mutableStateOf("") }

    fun loadJobs() {
        scope.launch {
            isLoading = true
            error = null

            // Load all jobs to separate into categories
            repository.getProviderJobs("all").fold(
                onSuccess = { allJobs ->
                    // Separate by status, sort by most recent first
                    requestedJobs = allJobs.filter { it.status == "requested" }
                        .sortedByDescending { it.createdAt }
                    activeJobs = allJobs.filter { it.status in listOf("accepted", "en_route", "arrived", "in_progress", "provider_completed") }
                        .sortedByDescending { it.createdAt }
                    completedJobs = allJobs.filter { it.status == "completed" }
                        .sortedByDescending { it.createdAt }
                },
                onFailure = { error = it.message }
            )

            isLoading = false
        }
    }

    fun acceptRequest(jobId: Int) {
        scope.launch {
            isLoading = true
            repository.acceptBookingRequest(jobId).fold(
                onSuccess = { response ->
                    snackbarMessage = if (response.success) "Umekubali ombi" else response.message
                    loadJobs()
                },
                onFailure = { snackbarMessage = "Imeshindikana kukubali ombi" }
            )
            isLoading = false
        }
    }

    fun rejectRequest(jobId: Int, reason: String? = null) {
        scope.launch {
            isLoading = true
            repository.rejectBookingRequest(jobId, reason).fold(
                onSuccess = { response ->
                    snackbarMessage = if (response.success) "Umekataa ombi" else response.message
                    loadJobs()
                },
                onFailure = { snackbarMessage = "Imeshindikana kukataa ombi" }
            )
            isLoading = false
        }
    }

    fun updateJobStatus(job: ProviderJobDto, newStatus: String) {
        scope.launch {
            isLoading = true
            repository.updateJobStatus(job.jobId, newStatus).fold(
                onSuccess = { response ->
                    if (response.success) {
                        snackbarMessage = when (newStatus) {
                            "in_progress" -> Lang.str("providerJobs.success.started")
                            "provider_completed" -> Lang.str("providerJobs.success.completed")
                            else -> response.message
                        }
                        loadJobs() // Refresh the list
                    } else {
                        snackbarMessage = response.message
                    }
                },
                onFailure = {
                    snackbarMessage = Lang.str("providerJobs.errors.updateFailed")
                }
            )
            isLoading = false
        }
    }

    fun markEnRoute(job: ProviderJobDto) {
        scope.launch {
            isLoading = true
            repository.markJobEnRoute(job.jobId).fold(
                onSuccess = { response ->
                    if (response.success) {
                        val distanceMsg = response.distance_km?.let { " (${it} km)" } ?: ""
                        snackbarMessage = "Safari imeanza$distanceMsg"
                        loadJobs()
                    } else {
                        snackbarMessage = response.message
                    }
                },
                onFailure = {
                    snackbarMessage = "Imeshindikana kuanza safari"
                }
            )
            isLoading = false
        }
    }

    fun markArrived(job: ProviderJobDto) {
        scope.launch {
            isLoading = true
            repository.markJobArrived(job.jobId).fold(
                onSuccess = { response ->
                    if (response.success) {
                        snackbarMessage = "Umefika - anza kazi"
                        loadJobs()
                    } else {
                        snackbarMessage = response.message
                    }
                },
                onFailure = {
                    snackbarMessage = "Imeshindikana kuthibitisha umefika"
                }
            )
            isLoading = false
        }
    }

    fun confirmPayment(job: ProviderJobDto) {
        scope.launch {
            isLoading = true
            repository.confirmPaymentReceived(job.jobId).fold(
                onSuccess = { response ->
                    if (response.success) {
                        snackbarMessage = response.message
                        loadJobs() // Refresh to show updated status
                    } else {
                        snackbarMessage = response.message
                    }
                },
                onFailure = {
                    snackbarMessage = "Imeshindikana kuthibitisha malipo"
                }
            )
            isLoading = false
        }
    }

    fun submitReview(job: ProviderJobDto, rating: Int, comment: String?) {
        scope.launch {
            isLoading = true
            repository.submitReview(job.jobId, rating, comment).fold(
                onSuccess = { response ->
                    if (response.success) {
                        snackbarMessage = response.message
                        showRatingDialog = null
                        ratingValue = 0
                        ratingComment = ""
                        loadJobs() // Refresh to show reviewed status
                    } else {
                        snackbarMessage = response.message
                    }
                },
                onFailure = {
                    snackbarMessage = "Imeshindikana kuhifadhi ukadiriaji"
                }
            )
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadJobs()
    }

    // Listen for WebSocket events to auto-refresh on job status changes
    LaunchedEffect(Unit) {
        com.africapoa.hubi.services.WebSocketService.events.collect { event ->
            if (event.type == com.africapoa.hubi.services.WebSocketEventType.JOB_STATUS_CHANGED ||
                event.type == com.africapoa.hubi.services.WebSocketEventType.JOB_CREATED) {
                loadJobs()
            }
        }
    }

    val pullRefreshState = rememberPullRefreshState(
        refreshing = isLoading,
        onRefresh = { loadJobs() }
    )

    // Confirmation dialog
    showConfirmDialog?.let { (job, action) ->
        val isStart = action == "in_progress"
        AlertDialog(
            onDismissRequest = { showConfirmDialog = null },
            title = {
                Text(
                    if (isStart) Lang.str("providerJobs.confirmStart.title")
                    else Lang.str("providerJobs.confirmComplete.title")
                )
            },
            text = {
                Text(
                    if (isStart) Lang.str("providerJobs.confirmStart.message")
                    else Lang.str("providerJobs.confirmComplete.message")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = null
                        updateJobStatus(job, action)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isStart) Color(0xFF2196F3) else Color(0xFF4CAF50)
                    )
                ) {
                    Text(
                        if (isStart) Lang.str("providerJobs.confirmStart.confirm")
                        else Lang.str("providerJobs.confirmComplete.confirm")
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = null }) {
                    Text(Lang.str("common.cancel"))
                }
            }
        )
    }

    // Rating dialog
    showRatingDialog?.let { job ->
        AlertDialog(
            onDismissRequest = { showRatingDialog = null },
            title = { Text("Kadiri mteja") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Je, ${job.customerName} alikuwa mteja mzuri?")

                    // Star rating
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { ratingValue = star }) {
                                Icon(
                                    if (star <= ratingValue) Icons.Filled.Star else Icons.Default.StarBorder,
                                    contentDescription = "$star stars",
                                    tint = if (star <= ratingValue) Color(0xFFFFC107) else Color.Gray,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                    }

                    // Comment field
                    OutlinedTextField(
                        value = ratingComment,
                        onValueChange = { ratingComment = it },
                        label = { Text("Maoni (si lazima)") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { submitReview(job, ratingValue, ratingComment.ifBlank { null }) },
                    enabled = ratingValue > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                ) {
                    Text("Hifadhi")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRatingDialog = null }) {
                    Text(Lang.str("common.cancel"))
                }
            }
        )
    }

    // Snackbar host state
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            snackbarMessage = null
        }
    }

    HubiScaffold(
        title = Lang.str("providerJobs.title"),
        onBack = onBack,
        modifier = modifier
    ) { paddingValues ->
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            modifier = Modifier.padding(paddingValues)
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Tabs with badges
                val totalActiveCount = requestedJobs.size + activeJobs.size
                val hasRequests = requestedJobs.isNotEmpty()

                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(Lang.str("providerJobs.tabs.active"))
                                if (totalActiveCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .background(
                                                color = if (hasRequests)
                                                    Color(0xFFE53935) // Red for pending requests
                                                else if (selectedTab == 0)
                                                    MaterialTheme.colorScheme.primary
                                                else
                                                    Color(0xFFFF9800),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "$totalActiveCount",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(Lang.str("providerJobs.tabs.completed"))
                                if (completedJobs.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .background(
                                                color = if (selectedTab == 1)
                                                    MaterialTheme.colorScheme.primary
                                                else
                                                    Color(0xFF4CAF50),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "${completedJobs.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pullRefresh(pullRefreshState)
                ) {
                    val jobs = if (selectedTab == 0) activeJobs else completedJobs
                    val allActiveItems = requestedJobs + activeJobs  // Requests first, then active

                    if (error != null && jobs.isEmpty() && requestedJobs.isEmpty()) {
                        // Error state - verticalScroll enables pull-to-refresh
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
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
                            Text(
                                Lang.str("providerJobs.errors.loadFailed"),
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.Gray
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = { loadJobs() }) {
                                Text(Lang.str("common.retry"))
                            }
                        }
                    } else if ((selectedTab == 0 && allActiveItems.isEmpty() || selectedTab == 1 && jobs.isEmpty()) && !isLoading) {
                        // Empty state - verticalScroll enables pull-to-refresh
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                if (selectedTab == 0) Icons.Default.Work else Icons.Default.CheckCircle,
                                null,
                                modifier = Modifier.size(64.dp),
                                tint = Color.Gray
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                if (selectedTab == 0) Lang.str("providerJobs.empty.active")
                                else Lang.str("providerJobs.empty.completed"),
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.Gray
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                Lang.str("providerJobs.empty.message"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // For active tab, use combined list (requests + active jobs)
                            // For completed tab, use completedJobs
                            val displayJobs = if (selectedTab == 0) allActiveItems else completedJobs

                            items(displayJobs, key = { it.jobId }) { job ->
                                ProviderJobCard(
                                    job = job,
                                    isRequest = job.status == "requested",
                                    onAcceptRequest = { acceptRequest(job.jobId) },
                                    onRejectRequest = { rejectRequest(job.jobId) },
                                    onEnRoute = { markEnRoute(job) },
                                    onArrived = { markArrived(job) },
                                    onStartJob = { showConfirmDialog = job to "in_progress" },
                                    onCompleteJob = { showConfirmDialog = job to "provider_completed" },
                                    onCall = {
                                        job.customerPhone?.let { phone ->
                                            val intent = Intent(Intent.ACTION_DIAL).apply {
                                                data = Uri.parse("tel:$phone")
                                            }
                                            context.startActivity(intent)
                                        }
                                    },
                                    onNavigate = {
                                        if (job.locationLat != null && job.locationLng != null) {
                                            com.africapoa.hubi.ui.map.launchNavigation(
                                                context,
                                                job.locationLat,
                                                job.locationLng,
                                                job.customerName
                                            )
                                        }
                                    },
                                    onConfirmPayment = { confirmPayment(job) },
                                    onRateCustomer = { showRatingDialog = job }
                                )
                            }
                        }
                    }

                    PullRefreshIndicator(
                        refreshing = isLoading,
                        state = pullRefreshState,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProviderJobCard(
    job: ProviderJobDto,
    isRequest: Boolean = false,
    onAcceptRequest: () -> Unit = {},
    onRejectRequest: () -> Unit = {},
    onEnRoute: () -> Unit = {},
    onArrived: () -> Unit = {},
    onStartJob: () -> Unit,
    onCompleteJob: () -> Unit,
    onCall: () -> Unit,
    onNavigate: () -> Unit,
    onConfirmPayment: () -> Unit = {},
    onRateCustomer: () -> Unit = {}
) {
    val statusColor = when (job.status) {
        "requested" -> Color(0xFFE53935) // Red for requests
        "accepted" -> Color(0xFF2196F3)
        "en_route" -> Color(0xFF9C27B0) // Purple for en route
        "arrived" -> Color(0xFF00BCD4) // Cyan for arrived
        "in_progress" -> Color(0xFFFF9800)
        "provider_completed" -> Color(0xFF673AB7) // Deep purple for awaiting client
        "completed" -> Color(0xFF4CAF50)
        else -> Color.Gray
    }

    val statusText = when (job.status) {
        "requested" -> "Ombi Jipya"
        "accepted" -> Lang.str("providerJobs.status.accepted")
        "en_route" -> "Njiani"
        "arrived" -> "Umefika"
        "in_progress" -> Lang.str("providerJobs.status.inProgress")
        "provider_completed" -> "Inasubiri mteja"
        "completed" -> Lang.str("providerJobs.status.completed")
        else -> job.status
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header: Customer name and status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    job.customerName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = statusColor.copy(alpha = 0.1f)
                ) {
                    Text(
                        statusText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Service title
            Text(
                job.service,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF2196F3),
                fontWeight = FontWeight.SemiBold
            )

            // Description if available
            if (!job.description.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    job.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray,
                    maxLines = 2
                )
            }

            Spacer(Modifier.height(12.dp))

            // Details row: date, time, price
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (job.scheduledDate != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CalendarToday,
                            null,
                            modifier = Modifier.size(16.dp),
                            tint = Color.Gray
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            job.scheduledDate,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                    }
                }
                if (job.scheduledTime != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Schedule,
                            null,
                            modifier = Modifier.size(16.dp),
                            tint = Color.Gray
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            job.scheduledTime,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Price
            Text(
                "TSh ${String.format("%,.0f", job.price)}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2E7D32)
            )

            // Action buttons based on status
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = Color(0xFFE0E0E0)
            )

            if (isRequest) {
                // Request actions: Accept/Reject
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Reject button
                    OutlinedButton(
                        onClick = onRejectRequest,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFFE53935)
                        )
                    ) {
                        Icon(
                            Icons.Default.Close,
                            null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Kataa")
                    }

                    // Accept button
                    Button(
                        onClick = onAcceptRequest,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF4CAF50)
                        )
                    ) {
                        Icon(
                            Icons.Default.Check,
                            null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Kubali")
                    }
                }
            } else if (job.status != "completed") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Contact actions
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!job.customerPhone.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = onCall,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Phone,
                                    null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(Lang.str("providerJobs.actions.call"))
                            }
                        }
                        if (job.locationLat != null && job.locationLng != null) {
                            OutlinedButton(
                                onClick = onNavigate,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Navigation,
                                    null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(Lang.str("providerJobs.actions.navigate"))
                            }
                        }
                    }

                    // Status action - show appropriate button based on current status
                    when (job.status) {
                        "accepted" -> {
                            // Show "Ninaanza Safari" button to start traveling
                            Button(
                                onClick = onEnRoute,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF9C27B0)
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    Icons.Default.DirectionsCar,
                                    null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Ninaanza Safari")
                            }
                        }
                        "en_route" -> {
                            // Show "Nimefika" button when provider has arrived
                            Button(
                                onClick = onArrived,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF00BCD4)
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    Icons.Default.LocationOn,
                                    null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Nimefika")
                            }
                        }
                        "arrived" -> {
                            // Show "Anza Kazi" button after arriving
                            Button(
                                onClick = onStartJob,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF2196F3)
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    Icons.Default.PlayArrow,
                                    null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(Lang.str("providerJobs.actions.startJob"))
                            }
                        }
                        "in_progress" -> {
                            Button(
                                onClick = onCompleteJob,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF4CAF50)
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Check,
                                    null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(Lang.str("providerJobs.actions.completeJob"))
                            }
                        }
                        // provider_completed - no action needed, waiting for client
                    }
                }
            } else {
                // Completed job actions: Confirm payment & Rate customer
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Payment confirmation
                    val isPaid = job.platformFeeStatus == "paid"
                    val fee = job.platformFee ?: 0

                    if (!isPaid) {
                        // Show confirm payment button for all completed jobs (even if fee is 0)
                        Button(
                            onClick = onConfirmPayment,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF2196F3)
                            )
                        ) {
                            Icon(Icons.Default.Payment, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Thibitisha malipo yamepokelewa")
                        }
                    } else {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        null,
                                        tint = Color(0xFF4CAF50),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        "Malipo yamethibitishwa",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF2E7D32)
                                    )
                                }
                                if (fee > 0) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Tuma ada ya Hubi (TZS ${String.format("%,d", fee)}) kwa 0767123456",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF388E3C)
                                    )
                                }
                            }
                        }
                    }

                    // Rate customer button
                    if (!job.hasReviewed) {
                        OutlinedButton(
                            onClick = onRateCustomer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Star, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Kadiri mteja")
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Star,
                                null,
                                tint = Color(0xFFFFC107),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "Umekadiri mteja",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray
                            )
                        }
                    }
                }
            }
        }
    }
}
