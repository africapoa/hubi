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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.africapoa.hubi.ui.components.Avatar
import com.africapoa.hubi.ui.components.AvatarShape
import com.africapoa.hubi.data.booking.JobStatus
import com.africapoa.hubi.services.NotificationHelper
import com.africapoa.hubi.ui.components.HubiScaffold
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

    // Clear bookings badge when viewing this screen
    LaunchedEffect(Unit) {
        NotificationHelper.clearBookingsBadge()
    }

    val tabs = listOf(
        Lang.str("myBookings.tabs.active"),
        Lang.str("myBookings.tabs.completed"),
        Lang.str("myBookings.tabs.cancelled")
    )

    val filteredBookings = remember(bookings, selectedTab) {
        when (selectedTab) {
            0 -> bookings.filter {
                it.status == JobStatus.REQUESTED ||
                        it.status == JobStatus.ACCEPTED ||
                        it.status == JobStatus.EN_ROUTE ||
                        it.status == JobStatus.ARRIVED ||
                        it.status == JobStatus.IN_PROGRESS ||
                        it.status == JobStatus.PROVIDER_COMPLETED ||
                        it.status == JobStatus.CLIENT_CONFIRMED
            }
            1 -> bookings.filter { it.status == JobStatus.COMPLETED }
            2 -> bookings.filter {
                it.status == JobStatus.CANCELLED ||
                it.status == JobStatus.DISPUTED
            }
            else -> bookings
        }
    }

    // Confirmation dialog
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(24.dp))
                Text(Lang.str("myBookings.title"), fontWeight = FontWeight.Bold)
            }
        },
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        bottomBar = { BottomNavigationBar(selectedTab = 2, onTabSelected = onBottomNavigation) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Tab Row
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
                            Text(
                                title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            // Content
            if (filteredBookings.isEmpty()) {
                EmptyBookingsState(selectedTab = selectedTab)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                ) {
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

@Composable
private fun EmptyBookingsState(selectedTab: Int) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                when (selectedTab) {
                    0 -> Icons.AutoMirrored.Filled.Assignment
                    1 -> Icons.Default.CheckCircle
                    2 -> Icons.Default.Cancel
                    else -> Icons.AutoMirrored.Filled.Assignment
                },
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
            Text(
                when (selectedTab) {
                    0 -> Lang.str("myBookings.empty.active")
                    1 -> Lang.str("myBookings.empty.completed")
                    2 -> Lang.str("myBookings.empty.cancelled")
                    else -> Lang.str("myBookings.empty.general")
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                Lang.str("myBookings.empty.message"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Format date/time to relative display:
 * - Today: "saa 3 zilizopita" / "dakika 5 zilizopita"
 * - Less than a month: "siku 5 zilizopita"
 * - More than a month (same year): "2 Des"
 * - More than a year: "23 Des 2023"
 */
private fun formatRelativeTime(dateString: String?): String {
    if (dateString.isNullOrBlank()) return ""

    val now = LocalDateTime.now()
    val dateTime = runCatching {
        // Try parsing ISO format with timezone
        ZonedDateTime.parse(dateString).toLocalDateTime()
    }.getOrElse {
        runCatching {
            // Try ISO local date time
            LocalDateTime.parse(dateString.substringBefore("+").substringBefore("Z"))
        }.getOrNull()
    } ?: return dateString

    val minutesDiff = ChronoUnit.MINUTES.between(dateTime, now)
    val hoursDiff = ChronoUnit.HOURS.between(dateTime, now)
    val daysDiff = ChronoUnit.DAYS.between(dateTime, now)

    return when {
        minutesDiff < 0 -> {
            // Future date - show as scheduled
            val formatter = if (dateTime.year == now.year) {
                DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
            } else {
                DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
            }
            dateTime.format(formatter)
        }
        minutesDiff < 60 -> Lang.str("myBookings.relativeTime.minutesAgo", "count" to minutesDiff)
        hoursDiff < 24 -> Lang.str("myBookings.relativeTime.hoursAgo", "count" to hoursDiff)
        daysDiff < 30 -> Lang.str("myBookings.relativeTime.daysAgo", "count" to daysDiff)
        dateTime.year == now.year -> {
            // Same year - show day and month
            val formatter = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
            dateTime.format(formatter)
        }
        else -> {
            // Different year - show full date
            val formatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
            dateTime.format(formatter)
        }
    }
}

/**
 * Minimal booking list item with status indicator
 */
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

    // Status color and short label
    val (statusColor, statusLabel) = when (booking.status) {
        JobStatus.REQUESTED -> Color(0xFF9E9E9E) to Lang.str("myBookings.status.requested")
        JobStatus.ACCEPTED -> MaterialTheme.colorScheme.primary to Lang.str("myBookings.status.accepted")
        JobStatus.EN_ROUTE -> Color(0xFF9C27B0) to Lang.str("myBookings.status.enRoute")
        JobStatus.ARRIVED -> Color(0xFF00BCD4) to Lang.str("myBookings.status.arrived")
        JobStatus.IN_PROGRESS -> Color(0xFF2196F3) to Lang.str("myBookings.status.inProgress")
        JobStatus.PROVIDER_COMPLETED -> Color(0xFFFF9800) to Lang.str("myBookings.status.providerCompleted")
        JobStatus.CLIENT_CONFIRMED -> Color(0xFFFF5722) to Lang.str("myBookings.status.clientConfirmed")
        JobStatus.COMPLETED -> Color(0xFF4CAF50) to Lang.str("myBookings.status.completed")
        JobStatus.CANCELLED -> MaterialTheme.colorScheme.error to Lang.str("myBookings.status.cancelled")
        JobStatus.DISPUTED -> MaterialTheme.colorScheme.error to Lang.str("myBookings.status.disputed")
    }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 10.dp)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left status indicator strip
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(52.dp)
                    .background(statusColor)
            )

            Spacer(Modifier.width(12.dp))

            // Small avatar
            Avatar(
                imageUrl = booking.providerPhotoUrl,
                size = 44.dp,
                shape = AvatarShape.Circle
            )

            Spacer(Modifier.width(12.dp))

            // Name and service info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    booking.providerName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    booking.category,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
                val relativeTime = formatRelativeTime(booking.scheduledDate)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (relativeTime.isNotEmpty()) {
                        Text(
                            relativeTime,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                    // Show rating for completed jobs
                    if (booking.status == JobStatus.COMPLETED && booking.rating != null) {
                        if (relativeTime.isNotEmpty()) {
                            Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        }
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = Color(0xFFFFC107)
                        )
                        Text(
                            "${booking.rating}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            // Status badge or confirm button
            if (needsConfirmation) {
                // Confirm button for items needing attention
                Surface(
                    onClick = onConfirm,
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF4CAF50),
                    modifier = Modifier.height(28.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            Lang.str("myBookings.confirmDialog.buttons.confirm"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                // Status badge
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = statusColor.copy(alpha = 0.12f),
                    modifier = Modifier.height(24.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Text(
                            statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Three-dot menu
            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = Lang.str("myBookings.actions.menu"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    // Call option - always available
                    DropdownMenuItem(
                        text = { Text(Lang.str("myBookings.actions.call")) },
                        onClick = {
                            showMenu = false
                            onCall()
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                    )
                    // Book again - only for completed or cancelled
                    if (isCompleted || isCancelled) {
                        DropdownMenuItem(
                            text = { Text(Lang.str("myBookings.actions.bookAgain")) },
                            onClick = {
                                showMenu = false
                                onBookAgain()
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                            }
                        )
                    }
                    // Delete option
                    DropdownMenuItem(
                        text = { Text(Lang.str("myBookings.actions.delete"), color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            showMenu = false
                            onDelete()
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    )
                }
            }
        }

        // Line separator
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 72.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
            )
        }
    }
}

// Data class for booking items
data class BookingItem(
    val id: String,
    val jobId: String,
    val providerName: String,
    val providerPhotoUrl: String?,
    val providerPublicId: String? = null,  // Provider's public ID for booking again
    val category: String,
    val scheduledDate: String,
    val price: String,
    val status: JobStatus,
    val providerPhone: String? = null,
    val publicId: String? = null,  // Job's public ID for API calls
    val rating: Int? = null  // User's rating for completed jobs
)

/**
 * Dialog for client to confirm job completion and provide rating.
 */
@Composable
private fun ClientConfirmDialog(
    providerName: String,
    serviceName: String,
    onConfirm: (rating: Int, review: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedRating by remember { mutableStateOf(5) }
    var reviewText by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Success icon
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(Color(0xFF4CAF50).copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = Color(0xFF4CAF50)
                    )
                }

                // Title
                Text(
                    Lang.str("myBookings.confirmDialog.title"),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                // Description
                Text(
                    Lang.str("myBookings.confirmDialog.description", "provider" to providerName, "service" to serviceName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                // Star rating
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        Lang.str("myBookings.confirmDialog.ratingLabel"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (i in 1..5) {
                            Icon(
                                if (i <= selectedRating) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = "$i",
                                modifier = Modifier
                                    .size(40.dp)
                                    .clickable { selectedRating = i },
                                tint = if (i <= selectedRating) Color(0xFFFFC107) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                    Text(
                        Lang.str("myBookings.confirmDialog.ratingDescriptions.$selectedRating"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Review text field
                OutlinedTextField(
                    value = reviewText,
                    onValueChange = { reviewText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(Lang.str("myBookings.confirmDialog.reviewLabel")) },
                    placeholder = { Text(Lang.str("myBookings.confirmDialog.reviewPlaceholder")) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp)
                )

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(Lang.str("myBookings.confirmDialog.buttons.later"))
                    }
                    Button(
                        onClick = { onConfirm(selectedRating, reviewText.takeIf { it.isNotBlank() }) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF4CAF50)
                        )
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(Lang.str("myBookings.confirmDialog.buttons.confirm"))
                    }
                }
            }
        }
    }
}
