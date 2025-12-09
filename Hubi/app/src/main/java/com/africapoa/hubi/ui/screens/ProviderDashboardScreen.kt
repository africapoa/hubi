package com.africapoa.hubi.ui.screens

import android.util.Log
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.data.dto.BookingRequestDto
import com.africapoa.hubi.data.dto.ProviderStatsDto
import com.africapoa.hubi.data.repository.ProviderDashboardRepository
import com.africapoa.hubi.services.WebSocketService
import com.africapoa.hubi.services.WebSocketEventType
import com.africapoa.hubi.services.NotificationHelper
import com.africapoa.hubi.ui.components.HubiScaffold
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun ProviderDashboardScreen(
    onNavigateToBookings: () -> Unit = {},
    onNavigateToEarnings: () -> Unit = {},
    onNavigateToServices: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToJobs: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember { ProviderDashboardRepository(context) }
    val scope = rememberCoroutineScope()

    var stats by remember { mutableStateOf<ProviderStatsDto?>(null) }
    var bookingRequests by remember { mutableStateOf(emptyList<BookingRequestDto>()) }
    var pendingRequestsCount by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    // Clear dashboard badge when viewing this screen
    LaunchedEffect(Unit) {
        NotificationHelper.clearDashboardBadge()
    }

    fun loadData() {
        scope.launch {
            isLoading = true
            error = null

            // Load stats
            repository.getProviderStats().fold(
                onSuccess = { stats = it },
                onFailure = { error = it.message }
            )

            // Load all jobs to count pending requests
            repository.getProviderJobs("all").fold(
                onSuccess = { allJobs ->
                    pendingRequestsCount = allJobs.count { it.status == "requested" }
                },
                onFailure = { pendingRequestsCount = 0 }
            )

            isLoading = false
        }
    }

    fun acceptBooking(jobId: Int) {
        scope.launch {
            repository.acceptBookingRequest(jobId).fold(
                onSuccess = {
                    // Remove from pending list
                    bookingRequests = bookingRequests.filter { it.jobId != jobId }
                    // Refresh stats only
                    repository.getProviderStats().fold(
                        onSuccess = { stats = it },
                        onFailure = { }
                    )
                },
                onFailure = { error = it.message }
            )
        }
    }

    fun rejectBooking(jobId: Int, reason: String? = null) {
        scope.launch {
            repository.rejectBookingRequest(jobId, reason).fold(
                onSuccess = {
                    // Remove from pending list
                    bookingRequests = bookingRequests.filter { it.jobId != jobId }
                    // Refresh stats only
                    repository.getProviderStats().fold(
                        onSuccess = { stats = it },
                        onFailure = { }
                    )
                },
                onFailure = { error = it.message }
            )
        }
    }

    LaunchedEffect(Unit) {
        loadData()
    }

    // Listen for WebSocket events to auto-refresh on new booking or status change
    LaunchedEffect(Unit) {
        WebSocketService.events.collect { event ->
            Log.d("ProviderDashboard", "WebSocket event received: ${event.type}")
            if (event.type == WebSocketEventType.JOB_CREATED || event.type == WebSocketEventType.JOB_STATUS_CHANGED) {
                Log.d("ProviderDashboard", "Job event - auto-refreshing")
                loadData()
            }
        }
    }

    val pullRefreshState = rememberPullRefreshState(
        refreshing = isLoading,
        onRefresh = { loadData() }
    )

    HubiScaffold(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Dashboard, contentDescription = null, modifier = Modifier.size(24.dp))
                Column {
                    Text("Dashibodi ya Mtoa Huduma", style = MaterialTheme.typography.titleMedium)
                    Text("Karibu!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                }
            }
        },
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .pullRefresh(pullRefreshState)
        ) {
            if (error != null && stats == null) {
                // Error state
                Column(
                    modifier = Modifier
                        .fillMaxSize()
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
                        error ?: "Hitilafu imetokea",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.Gray
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { loadData() }) {
                        Text("Jaribu Tena")
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Stats Overview
                    item {
                        Text(
                            "Muhtasari wa Leo",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatsCard(
                                modifier = Modifier.weight(1f),
                                title = "Mapato Leo",
                                value = "TSh ${String.format("%,.0f", stats?.earningsToday ?: 0.0)}",
                                icon = Icons.Default.AttachMoney,
                                color = Color(0xFF4CAF50)
                            )
                            StatsCard(
                                modifier = Modifier.weight(1f),
                                title = "Kazi Zinazoendelea",
                                value = "${stats?.activeJobs ?: 0}",
                                icon = Icons.Default.Work,
                                color = Color(0xFF2196F3)
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatsCard(
                                modifier = Modifier.weight(1f),
                                title = "Ukadiriaji",
                                value = String.format("%.1f ⭐", stats?.rating ?: 0.0),
                                icon = Icons.Default.Star,
                                color = Color(0xFFFFC107)
                            )
                            StatsCard(
                                modifier = Modifier.weight(1f),
                                title = "Kazi Zilizokamilika",
                                value = "${stats?.completedJobs ?: 0}",
                                icon = Icons.Default.CheckCircle,
                                color = Color(0xFF9C27B0)
                            )
                        }
                    }

                    // Quick Actions
                    item {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Vitendo vya Haraka",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            QuickActionButton(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Default.Work,
                                label = "Kazi Zangu",
                                onClick = onNavigateToJobs,
                                badgeCount = pendingRequestsCount
                            )
                            QuickActionButton(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Default.Settings,
                                label = "Huduma",
                                onClick = onNavigateToServices
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            QuickActionButton(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Default.AttachMoney,
                                label = "Mapato",
                                onClick = onNavigateToEarnings
                            )
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    // Requests moved to Kazi Zangu (ProviderJobsScreen)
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

@Composable
private fun StatsCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = color.copy(alpha = 0.1f)
                ) {
                    Icon(
                        icon,
                        null,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp),
                        tint = color
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                title,
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }
    }
}

@Composable
private fun QuickActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0
) {
    Card(
        modifier = modifier,
        onClick = onClick,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD))
    ) {
        Box {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    icon,
                    null,
                    modifier = Modifier.size(32.dp),
                    tint = Color(0xFF2196F3)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF1976D2)
                )
            }
            // Red badge for pending requests
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(24.dp)
                        .background(Color(0xFFE53935), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "$badgeCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun BookingRequestItem(
    request: BookingRequestDto,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        // Section 1: Customer Name
        Text(
            request.customerName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        // Divider after name section (lighter and inset)
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            thickness = 0.5.dp,
            color = Color(0xFFE0E0E0)
        )

        // Section 2: Service and Subservices
        Text(
            request.service,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF2196F3),
            fontWeight = FontWeight.SemiBold
        )

        // Display subservices if available
        if (!request.subservices.isNullOrEmpty()) {
            Spacer(Modifier.height(8.dp))
            request.subservices.forEachIndexed { index, subservice ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "→",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text(
                        subservice,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
                // Add faint divider between subservices (but not after the last one)
                if (index < request.subservices.size - 1) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp, horizontal = 16.dp),
                        thickness = 0.5.dp,
                        color = Color(0xFFEEEEEE)
                    )
                }
            }

            // Add divider after subservices before dates
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp),
                thickness = 0.5.dp,
                color = Color(0xFFEEEEEE)
            )
        } else {
            Spacer(Modifier.height(4.dp))
        }

        // Section 3: Date, Time, and Distance (more spacing)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (request.scheduledDate != null) {
                DetailItem(
                    icon = Icons.Default.CalendarToday,
                    text = request.scheduledDate
                )
            }
            if (request.scheduledTime != null) {
                DetailItem(
                    icon = Icons.Default.Schedule,
                    text = request.scheduledTime
                )
            }
            DetailItem(
                icon = Icons.Default.DirectionsCar,
                text = "${String.format("%.1f", request.distanceKm)} km"
            )
        }

        // Divider after details section (lighter, inset, minimal top padding)
        HorizontalDivider(
            modifier = Modifier.padding(top = 4.dp, start = 8.dp, end = 8.dp),
            thickness = 0.5.dp,
            color = Color(0xFFE0E0E0)
        )

        // Section 4: Amount and Actions (inline, no spacing)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Price without background
            Text(
                "TSh ${String.format("%,.0f", request.price)}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2E7D32)
            )

            // Action buttons - simple icons with ripple effect only
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Reject button
                IconButton(
                    onClick = onReject,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Kataa",
                        tint = Color(0xFFE53935),
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Accept button
                IconButton(
                    onClick = onAccept,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "Kubali",
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailItem(
    icon: ImageVector,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            icon,
            null,
            modifier = Modifier.size(16.dp),
            tint = Color.Gray
        )
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray
        )
    }
}
