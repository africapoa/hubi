package com.africapoa.hubi.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.africapoa.hubi.data.dto.ProviderJobDto
import com.africapoa.hubi.data.dto.ProviderJobItemDto
import com.africapoa.hubi.data.repository.ProviderDashboardRepository
import com.africapoa.hubi.ui.components.HubiScaffold
import com.africapoa.hubi.utils.Lang
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun ProviderJobsScreen(
    onBack: () -> Unit,
    onJobClick: (String) -> Unit = {},  // Navigate to job detail with jobId
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember { ProviderDashboardRepository(context) }
    val scope = rememberCoroutineScope()

    // Filter: 0 = All, 1 = Active (Zinazoendelea), 2 = Completed (Zilizokamilika)
    var selectedFilter by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var allJobs by remember { mutableStateOf(emptyList<ProviderJobDto>()) }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showConfirmDialog by remember { mutableStateOf<Pair<ProviderJobDto, String>?>(null) }
    var showRatingDialog by remember { mutableStateOf<ProviderJobDto?>(null) }
    var ratingValue by remember { mutableIntStateOf(0) }
    var ratingComment by remember { mutableStateOf("") }

    // Derived lists for backward compatibility with existing functions
    val requestedJobs = allJobs.filter { it.status == "requested" }
    val activeJobs = allJobs.filter { it.status in listOf("accepted", "en_route", "arrived", "in_progress", "provider_completed", "client_confirmed") }
    val completedJobs = allJobs.filter { it.status == "completed" }

    fun loadJobs() {
        scope.launch {
            isLoading = true
            error = null

            repository.getProviderJobs("all").fold(
                onSuccess = { jobs ->
                    allJobs = jobs.sortedByDescending { it.createdAt }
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
                onSuccess = { loadJobs() },
                onFailure = { }
            )
            isLoading = false
        }
    }

    fun rejectRequest(jobId: Int, reason: String? = null) {
        scope.launch {
            isLoading = true
            repository.rejectBookingRequest(jobId, reason).fold(
                onSuccess = { loadJobs() },
                onFailure = { }
            )
            isLoading = false
        }
    }

    fun updateJobStatus(job: ProviderJobDto, newStatus: String) {
        // Optimistic UI update - change status immediately
        val updatedJob = job.copy(status = newStatus)
        allJobs = allJobs.map { if (it.jobId == job.jobId) updatedJob else it }

        // API call in background
        scope.launch {
            repository.updateJobStatus(job.jobId, newStatus).fold(
                onSuccess = { /* Already updated locally */ },
                onFailure = {
                    // Revert on failure
                    allJobs = allJobs.map { if (it.jobId == job.jobId) job else it }
                }
            )
        }
    }

    fun markEnRoute(job: ProviderJobDto) {
        // Optimistic UI update
        val updatedJob = job.copy(status = "en_route")
        allJobs = allJobs.map { if (it.jobId == job.jobId) updatedJob else it }

        scope.launch {
            repository.markJobEnRoute(job.jobId).fold(
                onSuccess = { /* Already updated locally */ },
                onFailure = {
                    allJobs = allJobs.map { if (it.jobId == job.jobId) job else it }
                }
            )
        }
    }

    fun markArrived(job: ProviderJobDto) {
        // Optimistic UI update
        val updatedJob = job.copy(status = "arrived")
        allJobs = allJobs.map { if (it.jobId == job.jobId) updatedJob else it }

        scope.launch {
            repository.markJobArrived(job.jobId).fold(
                onSuccess = { /* Already updated locally */ },
                onFailure = {
                    allJobs = allJobs.map { if (it.jobId == job.jobId) job else it }
                }
            )
        }
    }

    fun updateItemStatus(job: ProviderJobDto, itemId: Int, newStatus: String) {
        // Optimistic UI update - change state immediately for responsive feel
        val updatedItems = job.items.map { item ->
            if (item.id == itemId) item.copy(status = newStatus) else item
        }
        val updatedJob = job.copy(items = updatedItems)

        // Update the local list immediately
        allJobs = allJobs.map { if (it.jobId == job.jobId) updatedJob else it }

        // Make API call in background (fire and forget, with silent retry on failure)
        scope.launch {
            repository.updateJobItemStatus(job.jobId, itemId, newStatus).fold(
                onSuccess = { /* Already updated locally */ },
                onFailure = {
                    // Silently revert on failure - next refresh will sync
                    allJobs = allJobs.map { if (it.jobId == job.jobId) job else it }
                }
            )
        }
    }

    fun confirmPayment(job: ProviderJobDto) {
        // Optimistic UI update - mark as completed
        val updatedJob = job.copy(status = "completed", platformFeeStatus = "paid")
        allJobs = allJobs.map { if (it.jobId == job.jobId) updatedJob else it }

        scope.launch {
            repository.confirmPaymentReceived(job.jobId).fold(
                onSuccess = { /* Already updated locally */ },
                onFailure = {
                    // Revert on failure
                    allJobs = allJobs.map { if (it.jobId == job.jobId) job else it }
                }
            )
        }
    }

    fun submitReview(job: ProviderJobDto, rating: Int, comment: String?) {
        scope.launch {
            isLoading = true
            repository.submitReview(job.jobId, rating, comment).fold(
                onSuccess = { response ->
                    if (response.success) {
                        showRatingDialog = null
                        ratingValue = 0
                        ratingComment = ""
                        loadJobs()
                    }
                },
                onFailure = { }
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

    // Filter and search logic
    val filteredJobs = remember(allJobs, selectedFilter, searchQuery) {
        allJobs
            .filter { job ->
                when (selectedFilter) {
                    1 -> job.status in listOf("requested", "accepted", "en_route", "arrived", "in_progress", "provider_completed", "client_confirmed")
                    2 -> job.status == "completed"
                    else -> true
                }
            }
            .filter { job ->
                if (searchQuery.isBlank()) true
                else job.customerName.contains(searchQuery, ignoreCase = true) ||
                     job.service.contains(searchQuery, ignoreCase = true)
            }
    }

    // Counts for filter chips
    val activeCount = requestedJobs.size + activeJobs.size
    val completedCount = completedJobs.size

    HubiScaffold(
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.Build,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Text(Lang.str("providerJobs.title"))
            }
        },
        onBack = onBack,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Tafuta mteja...") },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = Color.Gray.copy(alpha = 0.3f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                )
            )

            // Filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == 0,
                    onClick = { selectedFilter = 0 },
                    label = { Text("Zote (${allJobs.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = Color.White
                    )
                )
                FilterChip(
                    selected = selectedFilter == 1,
                    onClick = { selectedFilter = 1 },
                    label = { Text("Zinazoendelea ($activeCount)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFFF9800),
                        selectedLabelColor = Color.White
                    )
                )
                FilterChip(
                    selected = selectedFilter == 2,
                    onClick = { selectedFilter = 2 },
                    label = { Text("Zilizokamilika ($completedCount)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF4CAF50),
                        selectedLabelColor = Color.White
                    )
                )
            }

            // Job list
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pullRefresh(pullRefreshState)
            ) {
                if (error != null && allJobs.isEmpty()) {
                    // Error state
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
                } else if (filteredJobs.isEmpty() && !isLoading) {
                    // Empty state
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            if (searchQuery.isNotEmpty()) Icons.Default.SearchOff else Icons.Default.Work,
                            null,
                            modifier = Modifier.size(64.dp),
                            tint = Color.Gray
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            if (searchQuery.isNotEmpty()) "Hakuna matokeo ya \"$searchQuery\""
                            else Lang.str("providerJobs.empty.active"),
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.Gray
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        itemsIndexed(filteredJobs, key = { _, job -> job.jobId }) { index, job ->
                            ProviderJobItem(
                                job = job,
                                isRequest = job.status == "requested",
                                onAcceptRequest = { acceptRequest(job.jobId) },
                                onClick = {
                                    if (job.status != "requested") {
                                        onJobClick(job.publicId ?: job.jobId.toString())
                                    }
                                }
                            )
                            if (index < filteredJobs.lastIndex) {
                                Spacer(modifier = Modifier.height(8.dp))
                            }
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

/**
 * Simple job list item with progress briefcase icon.
 */
@Composable
private fun ProviderJobItem(
    job: ProviderJobDto,
    isRequest: Boolean = false,
    onAcceptRequest: () -> Unit = {},
    onClick: () -> Unit = {}
) {
    // Progress stages (1-8) for status
    val progressStage = when (job.status) {
        "requested" -> 1
        "accepted" -> 2
        "en_route" -> 3
        "arrived" -> 4
        "in_progress" -> 5
        "provider_completed" -> 6
        "client_confirmed" -> 7
        "completed" -> 8
        else -> 0
    }
    val progressPercent = progressStage / 8f

    // Color transitions: gray (stages 1-3) -> orange (stages 4-6) -> green (stages 7-8)
    val progressColor = when (progressStage) {
        in 1..3 -> Color(0xFF9E9E9E)  // Gray: requested, accepted, en_route
        in 4..6 -> Color(0xFFFF9800)  // Orange: arrived, in_progress, provider_completed
        else -> Color(0xFF4CAF50)     // Green: client_confirmed, completed
    }

    val statusText = when (job.status) {
        "requested" -> "Ombi Jipya"
        "accepted" -> "Umeikubali"
        "en_route" -> "Njiani"
        "arrived" -> "Umefika"
        "in_progress" -> Lang.str("providerJobs.status.inProgress")
        "provider_completed" -> "Inasubiri mteja"
        "client_confirmed" -> "Thibitisha malipo"
        "completed" -> Lang.str("providerJobs.status.completed")
        else -> job.status
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .then(if (!isRequest) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // For completed jobs: show user avatar, otherwise show progress briefcase
        if (job.status == "completed") {
            // User avatar for completed jobs
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(Color(0xFFE8F5E9), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Person,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = Color(0xFF4CAF50)
                )
            }
        } else {
            // Progress briefcase icon
            Box(
                modifier = Modifier.size(44.dp),
                contentAlignment = Alignment.Center
            ) {
                // Background (empty) briefcase
                Icon(
                    Icons.Default.Work,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = Color(0xFF424242)  // Dark gray background
                )
                // Filled portion using clip
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(FillClipShape(progressPercent))
                ) {
                    Icon(
                        Icons.Default.Work,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = progressColor
                    )
                }
            }
        }

        // Client details
        Column(modifier = Modifier.weight(1f)) {
            Text(
                job.customerName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            // Service name with count of subservices
            val serviceParts = job.service.split(" - ", limit = 2)
            val category = serviceParts.getOrNull(0) ?: job.service
            val subservices = serviceParts.getOrNull(1)
            val subserviceCount = subservices?.split(", ")?.size ?: 0

            // Category name with count
            Text(
                if (subserviceCount > 0) "$category ($subserviceCount)" else category,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF90A4AE)
            )
            // Date
            if (job.scheduledDate != null || job.scheduledTime != null) {
                Text(
                    "${job.scheduledDate ?: ""} ${job.scheduledTime ?: ""}".trim(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
            }
        }

        // For requests: Accept button. For others: Status text + chevron
        if (isRequest) {
            Button(
                onClick = onAcceptRequest,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text("Kubali", style = MaterialTheme.typography.labelMedium)
            }
        } else {
            // Status text with progress color
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = progressColor,
                fontWeight = FontWeight.Medium
            )
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color.Gray,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Custom clip shape that clips from bottom up based on fill percentage.
 */
private class FillClipShape(private val fillPercent: Float) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val filledHeight = size.height * fillPercent
        return Outline.Rectangle(
            Rect(
                left = 0f,
                top = size.height - filledHeight,
                right = size.width,
                bottom = size.height
            )
        )
    }
}
