package com.africapoa.hubi.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.foundation.clickable
import com.africapoa.hubi.data.dto.ProviderJobDto
import com.africapoa.hubi.data.repository.ProviderDashboardRepository
import com.africapoa.hubi.ui.components.HubiScaffold
import com.africapoa.hubi.ui.design.HubiSpacing
import com.africapoa.hubi.ui.jobs.components.JobStatusColors
import com.africapoa.hubi.ui.jobs.components.JobListEmptyState
import com.africapoa.hubi.utils.Lang
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun ProviderJobsScreen(
    onBack: () -> Unit,
    onJobClick: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember { ProviderDashboardRepository(context) }
    val scope = rememberCoroutineScope()

    var selectedFilter by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var allJobs by remember { mutableStateOf(emptyList<ProviderJobDto>()) }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showConfirmDialog by remember { mutableStateOf<Pair<ProviderJobDto, String>?>(null) }
    var showRatingDialog by remember { mutableStateOf<ProviderJobDto?>(null) }
    var ratingValue by remember { mutableIntStateOf(0) }
    var ratingComment by remember { mutableStateOf("") }

    val requestedJobs = allJobs.filter { it.status == "requested" }
    val activeJobs = allJobs.filter { it.status in listOf("accepted", "en_route", "arrived", "in_progress", "provider_completed", "client_confirmed") }
    val completedJobs = allJobs.filter { it.status == "completed" }

    fun loadJobs() {
        scope.launch {
            isLoading = true
            error = null
            repository.getProviderJobs("all").fold(
                onSuccess = { jobs -> allJobs = jobs.sortedByDescending { it.createdAt } },
                onFailure = { error = it.message }
            )
            isLoading = false
        }
    }

    fun acceptRequest(jobId: Int) {
        scope.launch {
            isLoading = true
            repository.acceptBookingRequest(jobId).fold(onSuccess = { loadJobs() }, onFailure = { })
            isLoading = false
        }
    }

    fun updateJobStatus(job: ProviderJobDto, newStatus: String) {
        val updatedJob = job.copy(status = newStatus)
        allJobs = allJobs.map { if (it.jobId == job.jobId) updatedJob else it }
        scope.launch {
            repository.updateJobStatus(job.jobId, newStatus).fold(
                onSuccess = { },
                onFailure = { allJobs = allJobs.map { if (it.jobId == job.jobId) job else it } }
            )
        }
    }

    fun markEnRoute(job: ProviderJobDto) {
        val updatedJob = job.copy(status = "en_route")
        allJobs = allJobs.map { if (it.jobId == job.jobId) updatedJob else it }
        scope.launch {
            repository.markJobEnRoute(job.jobId).fold(
                onSuccess = { },
                onFailure = { allJobs = allJobs.map { if (it.jobId == job.jobId) job else it } }
            )
        }
    }

    fun markArrived(job: ProviderJobDto) {
        val updatedJob = job.copy(status = "arrived")
        allJobs = allJobs.map { if (it.jobId == job.jobId) updatedJob else it }
        scope.launch {
            repository.markJobArrived(job.jobId).fold(
                onSuccess = { },
                onFailure = { allJobs = allJobs.map { if (it.jobId == job.jobId) job else it } }
            )
        }
    }

    fun submitReview(job: ProviderJobDto, rating: Int, comment: String?) {
        scope.launch {
            isLoading = true
            repository.submitReview(job.jobId, rating, comment).fold(
                onSuccess = { if (it.success) { showRatingDialog = null; ratingValue = 0; ratingComment = ""; loadJobs() } },
                onFailure = { }
            )
            isLoading = false
        }
    }

    LaunchedEffect(Unit) { loadJobs() }

    LaunchedEffect(Unit) {
        com.africapoa.hubi.services.WebSocketService.events.collect { event ->
            if (event.type == com.africapoa.hubi.services.WebSocketEventType.JOB_STATUS_CHANGED ||
                event.type == com.africapoa.hubi.services.WebSocketEventType.JOB_CREATED) {
                loadJobs()
            }
        }
    }

    val pullRefreshState = rememberPullRefreshState(refreshing = isLoading, onRefresh = { loadJobs() })

    // Confirmation dialog
    showConfirmDialog?.let { (job, action) ->
        val isStart = action == "in_progress"
        AlertDialog(
            onDismissRequest = { showConfirmDialog = null },
            title = { Text(if (isStart) Lang.str("providerJobs.confirmStart.title") else Lang.str("providerJobs.confirmComplete.title")) },
            text = { Text(if (isStart) Lang.str("providerJobs.confirmStart.message") else Lang.str("providerJobs.confirmComplete.message")) },
            confirmButton = {
                Button(
                    onClick = { showConfirmDialog = null; updateJobStatus(job, action) },
                    colors = ButtonDefaults.buttonColors(containerColor = if (isStart) Color(0xFF2196F3) else Color(0xFF4CAF50))
                ) { Text(if (isStart) Lang.str("providerJobs.confirmStart.confirm") else Lang.str("providerJobs.confirmComplete.confirm")) }
            },
            dismissButton = { TextButton(onClick = { showConfirmDialog = null }) { Text(Lang.str("common.cancel")) } }
        )
    }

    // Rating dialog
    showRatingDialog?.let { job ->
        AlertDialog(
            onDismissRequest = { showRatingDialog = null },
            title = { Text("Kadiri mteja") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(HubiSpacing.lg)) {
                    Text("Je, ${job.customerName} alikuwa mteja mzuri?")
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { ratingValue = star }) {
                                Icon(
                                    if (star <= ratingValue) Icons.Filled.Star else Icons.Default.StarBorder,
                                    "$star stars",
                                    tint = if (star <= ratingValue) Color(0xFFFFC107) else Color.Gray,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = ratingComment, onValueChange = { ratingComment = it }, label = { Text("Maoni (si lazima)") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = { submitReview(job, ratingValue, ratingComment.ifBlank { null }) }, enabled = ratingValue > 0, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))) { Text("Hifadhi") }
            },
            dismissButton = { TextButton(onClick = { showRatingDialog = null }) { Text(Lang.str("common.cancel")) } }
        )
    }

    val filteredJobs = remember(allJobs, selectedFilter, searchQuery) {
        allJobs.filter { job ->
            when (selectedFilter) {
                1 -> job.status in listOf("requested", "accepted", "en_route", "arrived", "in_progress", "provider_completed", "client_confirmed")
                2 -> job.status == "completed"
                else -> true
            }
        }.filter { job ->
            searchQuery.isBlank() || job.customerName.contains(searchQuery, ignoreCase = true) || job.service.contains(searchQuery, ignoreCase = true)
        }
    }

    val activeCount = requestedJobs.size + activeJobs.size
    val completedCount = completedJobs.size

    HubiScaffold(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Build, null, modifier = Modifier.size(24.dp))
                Text(Lang.str("providerJobs.title"))
            }
        },
        onBack = onBack,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) { paddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = HubiSpacing.lg, vertical = HubiSpacing.sm),
                placeholder = { Text("Tafuta mteja...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = { if (searchQuery.isNotEmpty()) IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Default.Close, "Clear") } },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color.Gray.copy(alpha = 0.3f), focusedBorderColor = MaterialTheme.colorScheme.primary)
            )

            // Filter chips
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = HubiSpacing.lg, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(HubiSpacing.sm)) {
                FilterChip(selected = selectedFilter == 0, onClick = { selectedFilter = 0 }, label = { Text("Zote (${allJobs.size})") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = Color.White))
                FilterChip(selected = selectedFilter == 1, onClick = { selectedFilter = 1 }, label = { Text("Zinazoendelea ($activeCount)") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFFFF9800), selectedLabelColor = Color.White))
                FilterChip(selected = selectedFilter == 2, onClick = { selectedFilter = 2 }, label = { Text("Zilizokamilika ($completedCount)") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF4CAF50), selectedLabelColor = Color.White))
            }

            // Job list
            Box(modifier = Modifier.fillMaxSize().pullRefresh(pullRefreshState)) {
                when {
                    error != null && allJobs.isEmpty() -> {
                        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(HubiSpacing.lg), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Icon(Icons.Default.Error, null, modifier = Modifier.size(64.dp), tint = Color.Gray)
                            Spacer(Modifier.height(HubiSpacing.lg))
                            Text(Lang.str("providerJobs.errors.loadFailed"), style = MaterialTheme.typography.bodyLarge, color = Color.Gray)
                            Spacer(Modifier.height(HubiSpacing.lg))
                            Button(onClick = { loadJobs() }) { Text(Lang.str("common.retry")) }
                        }
                    }
                    filteredJobs.isEmpty() && !isLoading -> {
                        JobListEmptyState(
                            icon = if (searchQuery.isNotEmpty()) Icons.Default.SearchOff else Icons.Default.Work,
                            title = if (searchQuery.isNotEmpty()) "Hakuna matokeo ya \"$searchQuery\"" else Lang.str("providerJobs.empty.active")
                        )
                    }
                    else -> {
                        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = HubiSpacing.lg, vertical = HubiSpacing.sm)) {
                            itemsIndexed(filteredJobs, key = { _, job -> job.jobId }) { index, job ->
                                ProviderJobItem(
                                    job = job,
                                    isRequest = job.status == "requested",
                                    onAcceptRequest = { acceptRequest(job.jobId) },
                                    onClick = { onJobClick(job.publicId ?: job.jobId.toString()) }
                                )
                            }
                        }
                    }
                }
                PullRefreshIndicator(isLoading, pullRefreshState, Modifier.align(Alignment.TopCenter))
            }
        }
    }
}

@Composable
private fun ProviderJobItem(
    job: ProviderJobDto,
    isRequest: Boolean = false,
    onAcceptRequest: () -> Unit = {},
    onClick: () -> Unit = {}
) {
    val progressStage = when (job.status) {
        "requested" -> 1; "accepted" -> 2; "en_route" -> 3; "arrived" -> 4
        "in_progress" -> 5; "provider_completed" -> 6; "client_confirmed" -> 7; "completed" -> 8
        else -> 0
    }
    val progressPercent = progressStage / 8f
    val progressColor = JobStatusColors.getProgressColor(job.status)

    val statusText = when (job.status) {
        "requested" -> "Ombi Jipya"; "accepted" -> "Umeikubali"; "en_route" -> "Njiani"
        "arrived" -> "Umefika"; "in_progress" -> Lang.str("providerJobs.status.inProgress")
        "provider_completed" -> "Inasubiri mteja"; "client_confirmed" -> "Thibitisha malipo"
        "completed" -> Lang.str("providerJobs.status.completed"); else -> job.status
    }

    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .then(if (!isRequest) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = HubiSpacing.md, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HubiSpacing.md)
    ) {
        // Progress icon
        if (job.status == "completed") {
            Box(modifier = Modifier.size(44.dp).background(Color(0xFFE8F5E9), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Person, null, modifier = Modifier.size(28.dp), tint = Color(0xFF4CAF50))
            }
        } else {
            Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Work, null, modifier = Modifier.size(40.dp), tint = Color(0xFF424242))
                Box(modifier = Modifier.size(40.dp).clip(FillClipShape(progressPercent))) {
                    Icon(Icons.Default.Work, null, modifier = Modifier.size(40.dp), tint = progressColor)
                }
            }
        }

        // Details
        Column(modifier = Modifier.weight(1f)) {
            Text(job.customerName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            val serviceParts = job.service.split(" - ", limit = 2)
            val category = serviceParts.getOrNull(0) ?: job.service
            val subserviceCount = serviceParts.getOrNull(1)?.split(", ")?.size ?: 0
            Text(if (subserviceCount > 0) "$category ($subserviceCount)" else category, style = MaterialTheme.typography.bodySmall, color = Color(0xFF90A4AE))
            if (job.scheduledDate != null || job.scheduledTime != null) {
                Text("${job.scheduledDate ?: ""} ${job.scheduledTime ?: ""}".trim(), style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            }
        }

        // Action or status
        if (isRequest) {
            Button(onClick = onAcceptRequest, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)), contentPadding = PaddingValues(horizontal = HubiSpacing.lg, vertical = HubiSpacing.sm)) {
                Text("Kubali", style = MaterialTheme.typography.labelMedium)
            }
        } else {
            Text(statusText, style = MaterialTheme.typography.labelSmall, color = progressColor, fontWeight = FontWeight.Medium)
            Icon(Icons.Default.ChevronRight, null, tint = Color.Gray, modifier = Modifier.size(20.dp))
        }
    }
}

private class FillClipShape(private val fillPercent: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val filledHeight = size.height * fillPercent
        return Outline.Rectangle(Rect(left = 0f, top = size.height - filledHeight, right = size.width, bottom = size.height))
    }
}
