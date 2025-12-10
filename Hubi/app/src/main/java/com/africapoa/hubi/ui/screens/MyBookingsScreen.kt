package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.ui.components.Avatar
import com.africapoa.hubi.ui.components.AvatarShape
import com.africapoa.hubi.data.booking.JobStatus
import com.africapoa.hubi.services.NotificationHelper
import com.africapoa.hubi.ui.components.HubiScaffold
import com.africapoa.hubi.ui.design.HubiCard
import com.africapoa.hubi.ui.design.HubiSpacing
import com.africapoa.hubi.ui.jobs.components.JobStatusColors
import com.africapoa.hubi.ui.jobs.components.JobStatusLabels
import com.africapoa.hubi.ui.jobs.components.JobListEmptyState
import com.africapoa.hubi.utils.Lang
import java.time.LocalDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyBookingsScreen(
    bookings: List<BookingItem> = emptyList(),
    onBookingClick: (BookingItem) -> Unit = {},
    onContactProvider: (BookingItem) -> Unit = {},
    onBookAgain: (BookingItem) -> Unit = {},
    onDelete: (BookingItem) -> Unit = {},
    onConfirmJob: (BookingItem, Int, String?) -> Unit = { _, _, _ -> },
    onBottomNavigation: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    var showConfirmDialog by remember { mutableStateOf<BookingItem?>(null) }

    LaunchedEffect(Unit) { NotificationHelper.clearBookingsBadge() }

    val tabs = listOf(
        Lang.str("myBookings.tabs.active"),
        Lang.str("myBookings.tabs.completed"),
        Lang.str("myBookings.tabs.cancelled")
    )

    val filteredBookings = remember(bookings, selectedTab) {
        when (selectedTab) {
            0 -> bookings.filter { it.status in listOf(JobStatus.REQUESTED, JobStatus.ACCEPTED, JobStatus.EN_ROUTE, JobStatus.ARRIVED, JobStatus.IN_PROGRESS, JobStatus.PROVIDER_COMPLETED, JobStatus.CLIENT_CONFIRMED) }
            1 -> bookings.filter { it.status == JobStatus.COMPLETED }
            2 -> bookings.filter { it.status in listOf(JobStatus.CANCELLED, JobStatus.DISPUTED) }
            else -> bookings
        }
    }

    showConfirmDialog?.let { booking ->
        ClientConfirmDialog(
            providerName = booking.providerName,
            serviceName = booking.category,
            onConfirm = { rating, review ->
                onConfirmJob(booking, rating, review)
                showConfirmDialog = null
            },
            onDismiss = { showConfirmDialog = null }
        )
    }

    HubiScaffold(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(24.dp))
                Text(Lang.str("myBookings.title"), fontWeight = FontWeight.Bold)
            }
        },
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        bottomBar = { BottomNavigationBar(selectedTab = 2, onTabSelected = onBottomNavigation) }
    ) { paddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(title, style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal)
                        }
                    )
                }
            }

            if (filteredBookings.isEmpty()) {
                JobListEmptyState(
                    icon = when (selectedTab) {
                        0 -> Icons.AutoMirrored.Filled.Assignment
                        1 -> Icons.Default.CheckCircle
                        else -> Icons.Default.Cancel
                    },
                    title = when (selectedTab) {
                        0 -> Lang.str("myBookings.empty.active")
                        1 -> Lang.str("myBookings.empty.completed")
                        else -> Lang.str("myBookings.empty.cancelled")
                    },
                    message = Lang.str("myBookings.empty.message")
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(filteredBookings, key = { it.id }) { booking ->
                        BookingListItem(
                            booking = booking,
                            onClick = { onBookingClick(booking) },
                            onCall = { onContactProvider(booking) },
                            onBookAgain = { onBookAgain(booking) },
                            onDelete = { onDelete(booking) },
                            onConfirm = { showConfirmDialog = booking },
                            showDivider = booking != filteredBookings.last()
                        )
                    }
                }
            }
        }
    }
}

private fun formatRelativeTime(dateString: String?): String {
    if (dateString.isNullOrBlank()) return ""
    val now = LocalDateTime.now()
    val dateTime = runCatching {
        ZonedDateTime.parse(dateString).toLocalDateTime()
    }.getOrElse {
        runCatching { LocalDateTime.parse(dateString.substringBefore("+").substringBefore("Z")) }.getOrNull()
    } ?: return dateString

    val minutesDiff = ChronoUnit.MINUTES.between(dateTime, now)
    val hoursDiff = ChronoUnit.HOURS.between(dateTime, now)
    val daysDiff = ChronoUnit.DAYS.between(dateTime, now)

    return when {
        minutesDiff < 0 -> dateTime.format(if (dateTime.year == now.year) DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()) else DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))
        minutesDiff < 60 -> Lang.str("myBookings.relativeTime.minutesAgo", "count" to minutesDiff)
        hoursDiff < 24 -> Lang.str("myBookings.relativeTime.hoursAgo", "count" to hoursDiff)
        daysDiff < 30 -> Lang.str("myBookings.relativeTime.daysAgo", "count" to daysDiff)
        dateTime.year == now.year -> dateTime.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
        else -> dateTime.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))
    }
}

@Composable
private fun BookingListItem(
    booking: BookingItem,
    onClick: () -> Unit,
    onCall: () -> Unit,
    onBookAgain: () -> Unit,
    onDelete: () -> Unit,
    onConfirm: () -> Unit,
    showDivider: Boolean = true
) {
    var showMenu by remember { mutableStateOf(false) }
    val needsConfirmation = booking.status == JobStatus.PROVIDER_COMPLETED
    val isCompleted = booking.status == JobStatus.COMPLETED
    val isCancelled = booking.status == JobStatus.CANCELLED || booking.status == JobStatus.DISPUTED
    val statusColor = JobStatusColors.getColor(booking.status)
    val statusLabel = JobStatusLabels.getLabel(booking.status)

    Column {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp, horizontal = HubiSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Status strip
            Box(modifier = Modifier.width(4.dp).height(52.dp).background(statusColor, RoundedCornerShape(2.dp)))
            Spacer(Modifier.width(HubiSpacing.md))

            // Avatar
            Avatar(imageUrl = booking.providerPhotoUrl, size = 44.dp, shape = AvatarShape.Circle)
            Spacer(Modifier.width(HubiSpacing.md))

            // Content
            Column(modifier = Modifier.weight(1f)) {
                Text(booking.providerName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(booking.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val relativeTime = formatRelativeTime(booking.scheduledDate)
                    if (relativeTime.isNotEmpty()) {
                        Text(relativeTime, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                    }
                    if (isCompleted && booking.rating != null) {
                        if (relativeTime.isNotEmpty()) Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        Icon(Icons.Default.Star, null, modifier = Modifier.size(12.dp), tint = Color(0xFFFFC107))
                        Text("${booking.rating}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(Modifier.width(HubiSpacing.sm))

            // Status badge or confirm button
            if (needsConfirmation) {
                Surface(onClick = onConfirm, shape = RoundedCornerShape(16.dp), color = Color(0xFF4CAF50), modifier = Modifier.height(28.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp)) {
                        Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(Lang.str("myBookings.confirmDialog.buttons.confirm"), style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Medium)
                    }
                }
            } else {
                Surface(shape = RoundedCornerShape(12.dp), color = statusColor.copy(alpha = 0.12f), modifier = Modifier.height(24.dp)) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(statusLabel, style = MaterialTheme.typography.labelSmall, color = statusColor, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Menu
            Box {
                IconButton(onClick = { showMenu = true }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.MoreVert, Lang.str("myBookings.actions.menu"), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(Lang.str("myBookings.actions.call")) },
                        onClick = { showMenu = false; onCall() },
                        leadingIcon = { Icon(Icons.Default.Phone, null, modifier = Modifier.size(20.dp)) }
                    )
                    if (isCompleted || isCancelled) {
                        DropdownMenuItem(
                            text = { Text(Lang.str("myBookings.actions.bookAgain")) },
                            onClick = { showMenu = false; onBookAgain() },
                            leadingIcon = { Icon(Icons.Default.Refresh, null, modifier = Modifier.size(20.dp)) }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(Lang.str("myBookings.actions.delete"), color = MaterialTheme.colorScheme.error) },
                        onClick = { showMenu = false; onDelete() },
                        leadingIcon = { Icon(Icons.Default.Delete, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.error) }
                    )
                }
            }
        }

        if (showDivider) {
            HorizontalDivider(modifier = Modifier.padding(start = 72.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
        }
    }
}

data class BookingItem(
    val id: String,
    val jobId: String,
    val providerName: String,
    val providerPhotoUrl: String?,
    val providerPublicId: String? = null,
    val category: String,
    val scheduledDate: String,
    val price: String,
    val status: JobStatus,
    val providerPhone: String? = null,
    val publicId: String? = null,
    val rating: Int? = null
)

@Composable
private fun ClientConfirmDialog(
    providerName: String,
    serviceName: String,
    onConfirm: (rating: Int, review: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedRating by remember { mutableStateOf(5) }
    var reviewText by remember { mutableStateOf("") }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        HubiCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(HubiSpacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(HubiSpacing.lg)
            ) {
                Box(modifier = Modifier.size(64.dp).background(Color(0xFF4CAF50).copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(40.dp), tint = Color(0xFF4CAF50))
                }

                Text(Lang.str("myBookings.confirmDialog.title"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(Lang.str("myBookings.confirmDialog.description", "provider" to providerName, "service" to serviceName),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)

                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(HubiSpacing.sm)) {
                    Text(Lang.str("myBookings.confirmDialog.ratingLabel"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(HubiSpacing.sm)) {
                        for (i in 1..5) {
                            Icon(
                                if (i <= selectedRating) Icons.Default.Star else Icons.Default.StarBorder,
                                "$i",
                                modifier = Modifier.size(40.dp).clickable { selectedRating = i },
                                tint = if (i <= selectedRating) Color(0xFFFFC107) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                    Text(Lang.str("myBookings.confirmDialog.ratingDescriptions.$selectedRating"),
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                OutlinedTextField(
                    value = reviewText,
                    onValueChange = { reviewText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(Lang.str("myBookings.confirmDialog.reviewLabel")) },
                    placeholder = { Text(Lang.str("myBookings.confirmDialog.reviewPlaceholder")) },
                    minLines = 2, maxLines = 4,
                    shape = RoundedCornerShape(12.dp)
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(HubiSpacing.md)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text(Lang.str("myBookings.confirmDialog.buttons.later"))
                    }
                    Button(
                        onClick = { onConfirm(selectedRating, reviewText.takeIf { it.isNotBlank() }) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                    ) {
                        Icon(Icons.Default.Check, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(Lang.str("myBookings.confirmDialog.buttons.confirm"))
                    }
                }
            }
        }
    }
}
