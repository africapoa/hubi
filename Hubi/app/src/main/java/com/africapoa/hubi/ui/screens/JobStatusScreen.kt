package com.africapoa.hubi.ui.screens

import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.ui.components.Avatar
import com.africapoa.hubi.ui.components.AvatarShape
import com.africapoa.hubi.data.booking.BookingConfirmation
import com.africapoa.hubi.ui.map.launchDialer
import com.africapoa.hubi.data.booking.BookingRepository
import com.africapoa.hubi.data.booking.JobStatus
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
    onViewOnMap: () -> Unit
) {
    var currentStatus by remember { mutableStateOf(initialConfirmation) }
    var isRefreshing by remember { mutableStateOf(false) }
    var lastError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Dismiss any notification for this job when screen is opened
    LaunchedEffect(initialConfirmation.jobId) {
        NotificationHelper.dismissJobNotification(context, initialConfirmation.jobId)
    }

    // Initial refresh after a short delay
    LaunchedEffect(initialConfirmation.jobId) {
        delay(4_000)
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
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Rudi",
                            tint = Color.White
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Hali ya ombi",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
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

            // Provider Summary Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Avatar(
                        imageUrl = provider.imageUrl,
                        size = 64.dp,
                        shape = AvatarShape.Circle
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            provider.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${provider.category} · ${provider.areaName ?: "Karibu nawe"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Ombi #${initialConfirmation.jobId}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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

            TimelineView(currentStatus = currentStatus.status)

            // Current Status Card
            CurrentStatusCard(
                status = currentStatus,
                isRefreshing = isRefreshing,
                onRefresh = {
                    refreshJobStatus(
                        coroutineScope = coroutineScope,
                        jobId = currentStatus.jobId,
                        providerName = provider.name,
                        onResult = { confirmation ->
                            confirmation?.let {
                                currentStatus = it
                                lastError = null
                            } ?: run {
                                lastError = "Hakuna mrejesho"
                            }
                        },
                        onLoading = { isRefreshing = it }
                    )
                }
            )

            AnimatedVisibility(
                visible = lastError != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                lastError?.let { error ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Text(
                            text = error,
                            modifier = Modifier.padding(12.dp),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // Action Buttons
            Text(
                "Vitendo",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { launchDialer(context, provider.phoneNumber.orEmpty()) },
                    enabled = provider.phoneNumber?.isNotBlank() == true,
                    modifier = Modifier.weight(1f),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                ) {
                    Icon(
                        Icons.Default.Phone,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Piga simu")
                }

                OutlinedButton(
                    onClick = onViewOnMap,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Ramani")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = { /* TODO: Modify booking */ },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Badilisha")
                }

                OutlinedButton(
                    onClick = { /* TODO: Cancel booking */ },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Ghairi ombi")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TimelineView(currentStatus: JobStatus) {
    val timelineSteps = listOf(
        TimelineStep(JobStatus.REQUESTED, "Limetumwa", "Ombi limefikishwa"),
        TimelineStep(JobStatus.ACCEPTED, "Limekubaliwa", "Mtoa huduma amekubali"),
        TimelineStep(JobStatus.IN_PROGRESS, "Inaendelea", "Huduma inaendelea"),
        TimelineStep(JobStatus.COMPLETED, "Kumalizika", "Huduma imekamilika")
    )

    val currentIndex = timelineSteps.indexOfFirst { it.status == currentStatus }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        timelineSteps.forEachIndexed { index, step ->
            val isCompleted = index <= currentIndex
            val isActive = index == currentIndex
            val isLast = index == timelineSteps.lastIndex

            TimelineStepItem(
                step = step,
                isCompleted = isCompleted,
                isActive = isActive,
                showLine = !isLast
            )
        }
    }
}

data class TimelineStep(
    val status: JobStatus,
    val title: String,
    val description: String
)

@Composable
private fun TimelineStepItem(
    step: TimelineStep,
    isCompleted: Boolean,
    isActive: Boolean,
    showLine: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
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

            // Connecting line
            if (showLine) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(48.dp)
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
                .padding(bottom = if (showLine) 24.dp else 0.dp)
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
            Text(
                text = step.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isActive) {
                Text(
                    text = "Sasa",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun CurrentStatusCard(
    status: BookingConfirmation,
    isRefreshing: Boolean,
    onRefresh: () -> Unit
) {
    val (containerColor, contentColor) = when (status.status) {
        JobStatus.ACCEPTED, JobStatus.IN_PROGRESS -> {
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        }
        JobStatus.COMPLETED -> {
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        }
        JobStatus.CANCELLED -> {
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
                            JobStatus.IN_PROGRESS -> Icons.Default.AutoMode
                            JobStatus.COMPLETED -> Icons.Default.TaskAlt
                            JobStatus.CANCELLED -> Icons.Default.Cancel
                        },
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = when (status.status) {
                            JobStatus.REQUESTED -> "Imeombwa"
                            JobStatus.ACCEPTED -> "Imekubaliwa"
                            JobStatus.IN_PROGRESS -> "Inaendelea"
                            JobStatus.COMPLETED -> "Imekamilika"
                            JobStatus.CANCELLED -> "Imefutwa"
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
                text = status.message ?: "Inasubiri ${status.providerName} ajibu.",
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
