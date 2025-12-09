package com.africapoa.hubi.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.data.dto.ProviderJobDto
import com.africapoa.hubi.data.repository.ProviderDashboardRepository
import com.africapoa.hubi.ui.components.HubiScaffold
import com.africapoa.hubi.utils.Lang
import kotlinx.coroutines.launch

/** Provider-side job timeline stages */
private enum class ProviderJobStage(val label: String, val statusValues: List<String>) {
    ACCEPTED("Umekubali", listOf("accepted")),
    EN_ROUTE("Njiani", listOf("en_route")),
    ARRIVED("Umefika", listOf("arrived")),
    IN_PROGRESS("Inaendelea", listOf("in_progress")),
    AWAITING_CLIENT("Mteja", listOf("provider_completed")),
    PAYMENT("Malipo", listOf("client_confirmed")),
    COMPLETED("Timilifu", listOf("completed"))
}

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

    fun loadJob() {
        scope.launch {
            isLoading = true
            error = null

            repository.getProviderJobs("all").fold(
                onSuccess = { allJobs ->
                    // Find job by public_id or jobId
                    job = allJobs.find {
                        it.publicId == jobId || it.jobId.toString() == jobId
                    }
                    if (job == null) {
                        error = "Kazi haipatikani"
                    }
                },
                onFailure = { error = it.message }
            )
            isLoading = false
        }
    }

    fun updateJobStatus(newStatus: String) {
        val currentJob = job ?: return
        // Optimistic UI update
        job = currentJob.copy(status = newStatus)

        scope.launch {
            repository.updateJobStatus(currentJob.jobId, newStatus).fold(
                onSuccess = { /* Already updated */ },
                onFailure = { job = currentJob } // Revert on failure
            )
        }
    }

    fun markEnRoute() {
        val currentJob = job ?: return
        job = currentJob.copy(status = "en_route")

        scope.launch {
            repository.markJobEnRoute(currentJob.jobId).fold(
                onSuccess = { /* Already updated */ },
                onFailure = { job = currentJob }
            )
        }
    }

    fun markArrived() {
        val currentJob = job ?: return
        job = currentJob.copy(status = "arrived")

        scope.launch {
            repository.markJobArrived(currentJob.jobId).fold(
                onSuccess = { /* Already updated */ },
                onFailure = { job = currentJob }
            )
        }
    }

    fun updateItemStatus(itemId: Int, newStatus: String) {
        val currentJob = job ?: return
        val updatedItems = currentJob.items.map { item ->
            if (item.id == itemId) item.copy(status = newStatus) else item
        }
        job = currentJob.copy(items = updatedItems)

        scope.launch {
            repository.updateJobItemStatus(currentJob.jobId, itemId, newStatus).fold(
                onSuccess = { /* Already updated */ },
                onFailure = { job = currentJob }
            )
        }
    }

    fun confirmPayment() {
        val currentJob = job ?: return
        job = currentJob.copy(status = "completed", platformFeeStatus = "paid")

        scope.launch {
            repository.confirmPaymentReceived(currentJob.jobId).fold(
                onSuccess = { /* Already updated */ },
                onFailure = { job = currentJob }
            )
        }
    }

    LaunchedEffect(jobId) {
        loadJob()
    }

    // Listen for WebSocket updates
    LaunchedEffect(Unit) {
        com.africapoa.hubi.services.WebSocketService.events.collect { event ->
            android.util.Log.d("ProviderJobDetail", "Received event: ${event.type}, data: ${event.data}")
            if (event.type == com.africapoa.hubi.services.WebSocketEventType.JOB_STATUS_CHANGED) {
                val eventPublicId = event.data["public_id"]?.toString()
                val eventFormattedId = event.data["formatted_job_id"]?.toString()
                val eventNumericId = event.data["job_id"]?.toString()
                val eventJobId = eventPublicId ?: eventFormattedId ?: eventNumericId ?: event.jobId

                android.util.Log.d("ProviderJobDetail", "Event job IDs - public: $eventPublicId, formatted: $eventFormattedId, numeric: $eventNumericId, screen jobId: $jobId, current job publicId: ${job?.publicId}, jobId: ${job?.jobId}")

                if (eventJobId == jobId || job?.publicId == eventPublicId || job?.jobId.toString() == eventNumericId || eventFormattedId == "HB${String.format("%06d", job?.jobId ?: 0)}") {
                    android.util.Log.d("ProviderJobDetail", "Match found! Refreshing job...")
                    loadJob() // Refresh to get updated status
                } else {
                    android.util.Log.d("ProviderJobDetail", "No match - not refreshing")
                }
            }
        }
    }

    HubiScaffold(
        title = {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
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
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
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
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    ProviderJobTimeline(
                        job = currentJob,
                        onEnRoute = { markEnRoute() },
                        onArrived = { markArrived() },
                        onStartJob = { updateJobStatus("in_progress") },
                        onCompleteJob = { updateJobStatus("provider_completed") },
                        onConfirmPayment = { confirmPayment() },
                        onUpdateItemStatus = { itemId, status -> updateItemStatus(itemId, status) },
                        onCall = {
                            currentJob.customerPhone?.let { phone ->
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                                context.startActivity(intent)
                            }
                        },
                        onNavigate = {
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
                    )
                }
            }
        }
    }
}

/**
 * Vertical timeline showing job progress from provider's perspective.
 * Shows: Client details card → Subservices → Cost breakdown → Timeline
 */
@Composable
private fun ProviderJobTimeline(
    job: ProviderJobDto,
    onEnRoute: () -> Unit,
    onArrived: () -> Unit,
    onStartJob: () -> Unit,
    onCompleteJob: () -> Unit,
    onConfirmPayment: () -> Unit,
    onUpdateItemStatus: (itemId: Int, newStatus: String) -> Unit,
    onCall: () -> Unit,
    onNavigate: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedStepIndex by remember { mutableStateOf<Int?>(null) }
    val currentStatus = job.status

    val stages = ProviderJobStage.entries
    val currentIndex = stages.indexOfFirst { it.statusValues.contains(currentStatus) }

    // Auto-expand current step
    LaunchedEffect(currentStatus) {
        expandedStepIndex = if (currentIndex >= 0) currentIndex else null
    }

    // Calculate totals
    val serviceTotal = job.price.toInt()
    val platformFee = job.platformFee ?: com.africapoa.hubi.data.booking.calculatePlatformFee(serviceTotal)
    val grandTotal = serviceTotal + platformFee
    val isPaid = job.platformFeeStatus == "paid"

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Client Summary Card
        Column(modifier = Modifier.fillMaxWidth()) {
            // Client info row
            Row(
                modifier = Modifier.padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Client avatar placeholder
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(Color(0xFFE3F2FD), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                        tint = Color(0xFF1976D2)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    // Client name
                    Text(
                        job.customerName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    // Date formatted
                    if (job.scheduledDate != null || job.scheduledTime != null) {
                        Text(
                            "${job.scheduledDate ?: ""} · ${job.scheduledTime ?: ""}".trim().trimStart('·').trim(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    // Status
                    val statusColor = getStatusColor(job.status)
                    val statusLabel = getStatusLabel(job.status)
                    Text(
                        statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Contact buttons
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!job.customerPhone.isNullOrBlank()) {
                        FilledTonalIconButton(
                            onClick = onCall,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = Color(0xFFE8F5E9)
                            )
                        ) {
                            Icon(
                                Icons.Default.Phone,
                                contentDescription = "Piga simu",
                                tint = Color(0xFF4CAF50),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (job.locationLat != null && job.locationLng != null) {
                        FilledTonalIconButton(
                            onClick = onNavigate,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = Color(0xFFE3F2FD)
                            )
                        ) {
                            Icon(
                                Icons.Default.Navigation,
                                contentDescription = "Elekeza",
                                tint = Color(0xFF2196F3),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Subservices/Items section
            if (job.items.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Column(
                    modifier = Modifier.padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Huduma zilizoombwa:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    job.items.forEach { item ->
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
                                "TZS ${String.format("%,d", item.price)}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            // Cost breakdown section
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Column(
                modifier = Modifier.padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Service total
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
                        "TZS ${String.format("%,d", serviceTotal)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                // Platform fee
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
                        "TZS ${String.format("%,d", platformFee)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Grand total
                val showPaymentStatus = job.status in listOf("client_confirmed", "completed")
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
                            "TZS ${String.format("%,d", grandTotal)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2E7D32)
                        )
                        if (showPaymentStatus) {
                            Surface(
                                color = if (isPaid) Color(0xFF4CAF50) else Color(0xFFFF9800),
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

        // Dark divider
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 16.dp),
            thickness = 3.dp,
            color = Color(0xFF1A1A1A)
        )

        // Timeline header
        Text(
            "Mwenendo wa kazi",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )

        // Timeline stages
        stages.forEachIndexed { index, stage ->
            val isCompleted = index < currentIndex
            val isCurrent = index == currentIndex
            val isLast = index == stages.lastIndex
            val isClickable = index <= currentIndex && currentIndex >= 0
            val isExpanded = expandedStepIndex == index

            ProviderTimelineStepItem(
                stage = stage,
                job = job,
                isCompleted = isCompleted,
                isCurrent = isCurrent,
                showLine = !isLast,
                isClickable = isClickable,
                isExpanded = isExpanded,
                onClick = if (isClickable) {
                    { expandedStepIndex = if (isExpanded) null else index }
                } else null,
                onEnRoute = onEnRoute,
                onArrived = onArrived,
                onStartJob = onStartJob,
                onCompleteJob = onCompleteJob,
                onConfirmPayment = onConfirmPayment,
                onUpdateItemStatus = onUpdateItemStatus
            )
        }
    }
}

@Composable
private fun ProviderTimelineStepItem(
    stage: ProviderJobStage,
    job: ProviderJobDto,
    isCompleted: Boolean,
    isCurrent: Boolean,
    showLine: Boolean,
    isClickable: Boolean,
    isExpanded: Boolean,
    onClick: (() -> Unit)?,
    onEnRoute: () -> Unit,
    onArrived: () -> Unit,
    onStartJob: () -> Unit,
    onCompleteJob: () -> Unit,
    onConfirmPayment: () -> Unit,
    onUpdateItemStatus: (itemId: Int, newStatus: String) -> Unit
) {
    val stageColor = getStageColor(stage)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isClickable && onClick != null) {
                        Modifier.clickable(onClick = onClick)
                    } else Modifier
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
                                isCurrent -> stageColor
                                isCompleted -> Color(0xFF4CAF50)
                                else -> Color.Transparent
                            },
                            shape = CircleShape
                        )
                        .border(
                            width = 2.dp,
                            color = when {
                                isCompleted -> Color(0xFF4CAF50)
                                isCurrent -> stageColor
                                else -> Color.LightGray
                            },
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted && !isCurrent) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    } else if (isCurrent) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(Color.White, CircleShape)
                        )
                    }
                }

                // Connecting line
                if (showLine) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(if (isExpanded) 8.dp else 48.dp)
                            .background(if (isCompleted) Color(0xFF4CAF50) else Color.LightGray)
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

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
                        text = stage.label,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isCompleted || isCurrent)
                            MaterialTheme.colorScheme.onSurface
                        else
                            Color.LightGray
                    )
                    if (isClickable) {
                        Icon(
                            if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = stageColor
                        )
                    }
                }
                Text(
                    text = getStageDescription(stage, job.serviceModel),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
                if (isCurrent && !isExpanded) {
                    Text(
                        text = "● Sasa hivi",
                        style = MaterialTheme.typography.labelSmall,
                        color = stageColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Expandable detail section
        androidx.compose.animation.AnimatedVisibility(
            visible = isExpanded,
            enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut()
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
                                .background(if (isCompleted) Color(0xFF4CAF50) else Color.LightGray)
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                // Detail content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = if (showLine) 20.dp else 8.dp, end = 8.dp)
                        .background(
                            color = stageColor.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Current step badge
                    if (isCurrent) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                getStageIcon(stage),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = stageColor
                            )
                            Text(
                                text = "● Hatua ya sasa",
                                style = MaterialTheme.typography.labelSmall,
                                color = stageColor,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Stage-specific content and actions
                    // Service model affects who triggers EN_ROUTE and ARRIVED
                    val isAtLocation = job.serviceModel == "at_location"

                    when (stage) {
                        ProviderJobStage.ACCEPTED -> {
                            if (isCurrent) {
                                if (isAtLocation) {
                                    // at_location: Customer triggers EN_ROUTE, provider waits
                                    Text(
                                        "Umekubali kazi hii. Subiri mteja aanze safari kuja kwako.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.Gray
                                    )
                                    // No button - customer marks EN_ROUTE from their side
                                } else {
                                    // home_visit: Provider travels to customer
                                    Text(
                                        "Umekubali kazi hii. Anza safari kwenda kwa mteja.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.Gray
                                    )
                                    Button(
                                        onClick = onEnRoute,
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9C27B0))
                                    ) {
                                        Icon(Icons.Default.DirectionsCar, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Ninaanza Safari")
                                    }
                                }
                            }
                        }
                        ProviderJobStage.EN_ROUTE -> {
                            if (isCurrent) {
                                if (isAtLocation) {
                                    // at_location: Customer is on the way to provider
                                    Text(
                                        "Mteja yuko njiani kuja kwako. Bonyeza atakapofika.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.Gray
                                    )
                                    Button(
                                        onClick = onArrived,
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00BCD4))
                                    ) {
                                        Icon(Icons.Default.LocationOn, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Mteja Amefika")
                                    }
                                } else {
                                    // home_visit: Provider is on the way to customer
                                    Text(
                                        "Uko njiani kwenda kwa mteja. Bonyeza ukifika.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.Gray
                                    )
                                    Button(
                                        onClick = onArrived,
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00BCD4))
                                    ) {
                                        Icon(Icons.Default.LocationOn, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Nimefika")
                                    }
                                }
                            }
                        }
                        ProviderJobStage.ARRIVED -> {
                            if (isCurrent) {
                                Text(
                                    if (isAtLocation) "Mteja amefika. Anza kazi ukiwa tayari." else "Umefika kwa mteja. Anza kazi ukiwa tayari.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray
                                )
                                Button(
                                    onClick = onStartJob,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))
                                ) {
                                    Icon(Icons.Default.PlayArrow, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Anza Kazi")
                                }
                            }
                        }
                        ProviderJobStage.IN_PROGRESS -> {
                            // Show subservice checklist
                            if (job.items.isNotEmpty()) {
                                Text(
                                    "Huduma:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = stageColor
                                )
                                job.items.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                val nextStatus = when (item.status) {
                                                    "pending" -> "in_progress"
                                                    "in_progress" -> "completed"
                                                    else -> "pending"
                                                }
                                                onUpdateItemStatus(item.id, nextStatus)
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = when (item.status) {
                                                    "completed" -> Icons.Default.CheckCircle
                                                    "in_progress" -> Icons.Default.PlayCircle
                                                    else -> Icons.Default.RadioButtonUnchecked
                                                },
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp),
                                                tint = when (item.status) {
                                                    "completed" -> Color(0xFF4CAF50)
                                                    "in_progress" -> stageColor
                                                    else -> Color.Gray
                                                }
                                            )
                                        }
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                // Progress
                                val completedCount = job.items.count { it.status == "completed" }
                                LinearProgressIndicator(
                                    progress = { completedCount.toFloat() / job.items.size },
                                    modifier = Modifier.fillMaxWidth().height(4.dp),
                                    color = Color(0xFF4CAF50),
                                    trackColor = Color.LightGray.copy(alpha = 0.3f)
                                )
                            }
                            if (isCurrent) {
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = onCompleteJob,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                                ) {
                                    Icon(Icons.Default.Check, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Maliza Kazi")
                                }
                            }
                        }
                        ProviderJobStage.AWAITING_CLIENT -> {
                            Text(
                                "Kazi imekamilika. Inasubiri mteja athibitishe.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFFFF3E0), RoundedCornerShape(4.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.HourglassBottom,
                                    null,
                                    tint = Color(0xFFFF9800),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    "Mteja atathibitisha hivi karibuni",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE65100)
                                )
                            }
                        }
                        ProviderJobStage.PAYMENT -> {
                            Text(
                                "Mteja amethibitisha kazi. Thibitisha umepokea malipo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray
                            )
                            if (isCurrent) {
                                Button(
                                    onClick = onConfirmPayment,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5722))
                                ) {
                                    Icon(Icons.Default.Payment, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Thibitisha Malipo")
                                }
                            }
                        }
                        ProviderJobStage.COMPLETED -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFE8F5E9), RoundedCornerShape(4.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    null,
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    "Kazi imekamilika kikamilifu!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF2E7D32),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun getStatusColor(status: String): Color {
    return when (status) {
        "accepted" -> Color(0xFF2196F3)
        "en_route" -> Color(0xFF9C27B0)
        "arrived" -> Color(0xFF00BCD4)
        "in_progress" -> Color(0xFFFF9800)
        "provider_completed" -> Color(0xFF673AB7)
        "client_confirmed" -> Color(0xFFFF5722)
        "completed" -> Color(0xFF4CAF50)
        else -> Color.Gray
    }
}

private fun getStatusLabel(status: String): String {
    return when (status) {
        "accepted" -> "Imekubaliwa"
        "en_route" -> "Njiani"
        "arrived" -> "Umefika"
        "in_progress" -> "Inaendelea"
        "provider_completed" -> "Inasubiri mteja"
        "client_confirmed" -> "Thibitisha malipo"
        "completed" -> "Timilifu"
        else -> status
    }
}

private fun getStageDescription(stage: ProviderJobStage, serviceModel: String = "home_visit"): String {
    val isAtLocation = serviceModel == "at_location"
    return when (stage) {
        ProviderJobStage.ACCEPTED -> if (isAtLocation) "Subiri mteja aanze safari" else "Ombi limekubaliwa"
        ProviderJobStage.EN_ROUTE -> if (isAtLocation) "Mteja yuko njiani" else "Unaelekea kwa mteja"
        ProviderJobStage.ARRIVED -> if (isAtLocation) "Mteja amefika" else "Umefika mahali"
        ProviderJobStage.IN_PROGRESS -> "Kazi inaendelea"
        ProviderJobStage.AWAITING_CLIENT -> "Mteja athibitishe"
        ProviderJobStage.PAYMENT -> "Thibitisha malipo"
        ProviderJobStage.COMPLETED -> "Kazi imekamilika"
    }
}

private fun getStageIcon(stage: ProviderJobStage): ImageVector {
    return when (stage) {
        ProviderJobStage.ACCEPTED -> Icons.Default.CheckCircle
        ProviderJobStage.EN_ROUTE -> Icons.Default.DirectionsCar
        ProviderJobStage.ARRIVED -> Icons.Default.LocationOn
        ProviderJobStage.IN_PROGRESS -> Icons.Default.Build
        ProviderJobStage.AWAITING_CLIENT -> Icons.Default.HourglassBottom
        ProviderJobStage.PAYMENT -> Icons.Default.Payment
        ProviderJobStage.COMPLETED -> Icons.Default.TaskAlt
    }
}

private fun getStageColor(stage: ProviderJobStage): Color {
    return when (stage) {
        ProviderJobStage.ACCEPTED -> Color(0xFF2196F3)
        ProviderJobStage.EN_ROUTE -> Color(0xFF9C27B0)
        ProviderJobStage.ARRIVED -> Color(0xFF00BCD4)
        ProviderJobStage.IN_PROGRESS -> Color(0xFFFF9800)
        ProviderJobStage.AWAITING_CLIENT -> Color(0xFF673AB7)
        ProviderJobStage.PAYMENT -> Color(0xFFFF5722)
        ProviderJobStage.COMPLETED -> Color(0xFF4CAF50)
    }
}
