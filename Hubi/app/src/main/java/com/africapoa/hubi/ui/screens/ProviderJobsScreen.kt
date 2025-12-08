package com.africapoa.hubi.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
    var activeJobs by remember { mutableStateOf(emptyList<ProviderJobDto>()) }
    var completedJobs by remember { mutableStateOf(emptyList<ProviderJobDto>()) }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showConfirmDialog by remember { mutableStateOf<Pair<ProviderJobDto, String>?>(null) }
    var snackbarMessage by remember { mutableStateOf<String?>(null) }

    fun loadJobs() {
        scope.launch {
            isLoading = true
            error = null

            // Load active jobs
            repository.getProviderJobs("active").fold(
                onSuccess = { activeJobs = it },
                onFailure = { error = it.message }
            )

            // Load completed jobs
            repository.getProviderJobs("completed").fold(
                onSuccess = { completedJobs = it },
                onFailure = { /* ignore completed jobs error */ }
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
                            "completed" -> Lang.str("providerJobs.success.completed")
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

    LaunchedEffect(Unit) {
        loadJobs()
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
                // Tabs
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(Lang.str("providerJobs.tabs.active")) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(Lang.str("providerJobs.tabs.completed")) }
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pullRefresh(pullRefreshState)
                ) {
                    val jobs = if (selectedTab == 0) activeJobs else completedJobs

                    if (error != null && jobs.isEmpty()) {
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
                    } else if (jobs.isEmpty() && !isLoading) {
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
                            items(jobs, key = { it.jobId }) { job ->
                                ProviderJobCard(
                                    job = job,
                                    onStartJob = { showConfirmDialog = job to "in_progress" },
                                    onCompleteJob = { showConfirmDialog = job to "completed" },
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
                                            val gmmIntentUri = Uri.parse(
                                                "google.navigation:q=${job.locationLat},${job.locationLng}"
                                            )
                                            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                                            mapIntent.setPackage("com.google.android.apps.maps")
                                            context.startActivity(mapIntent)
                                        }
                                    }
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
    onStartJob: () -> Unit,
    onCompleteJob: () -> Unit,
    onCall: () -> Unit,
    onNavigate: () -> Unit
) {
    val statusColor = when (job.status) {
        "accepted" -> Color(0xFF2196F3)
        "in_progress" -> Color(0xFFFF9800)
        "completed" -> Color(0xFF4CAF50)
        else -> Color.Gray
    }

    val statusText = when (job.status) {
        "accepted" -> Lang.str("providerJobs.status.accepted")
        "in_progress" -> Lang.str("providerJobs.status.inProgress")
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
            if (job.status != "completed") {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = Color(0xFFE0E0E0)
                )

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

                    // Status action
                    when (job.status) {
                        "accepted" -> {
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
                    }
                }
            }
        }
    }
}
