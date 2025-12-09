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
import com.africapoa.hubi.ui.components.Avatar
import com.africapoa.hubi.ui.components.AvatarShape
import com.africapoa.hubi.data.booking.JobStatus
import com.africapoa.hubi.services.NotificationHelper
import com.africapoa.hubi.ui.components.HubiScaffold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyBookingsScreen(
    bookings: List<BookingItem> = emptyList(),
    onBookingClick: (BookingItem) -> Unit = {},
    onContactProvider: (BookingItem) -> Unit = {},
    onConfirmJob: (BookingItem, Int, String?) -> Unit = { _, _, _ -> },
    onBottomNavigation: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) }
    var showConfirmDialog by remember { mutableStateOf<BookingItem?>(null) }

    // Clear bookings badge when viewing this screen
    LaunchedEffect(Unit) {
        NotificationHelper.clearBookingsBadge()
    }

    val tabs = listOf("Zinazoendelea", "Timilifu", "Zilofutwa")

    val filteredBookings = remember(bookings, selectedTab) {
        when (selectedTab) {
            0 -> bookings.filter {
                it.status == JobStatus.REQUESTED ||
                        it.status == JobStatus.ACCEPTED ||
                        it.status == JobStatus.IN_PROGRESS ||
                        it.status == JobStatus.PROVIDER_COMPLETED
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
        title = { Text("Miadi yangu", fontWeight = FontWeight.Bold) },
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
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredBookings, key = { it.id }) { booking ->
                        BookingCard(
                            booking = booking,
                            onClick = { onBookingClick(booking) },
                            onContact = { onContactProvider(booking) },
                            onConfirm = { showConfirmDialog = booking }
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
                    0 -> "Hakuna miadi inayoendelea"
                    1 -> "Hakuna miadi iliyokamilika"
                    2 -> "Hakuna miadi iliyofutwa"
                    else -> "Hakuna miadi"
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Omba huduma ili kuanza",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BookingCard(
    booking: BookingItem,
    onClick: () -> Unit,
    onContact: () -> Unit,
    onConfirm: () -> Unit
) {
    val (statusColor, statusText) = when (booking.status) {
        JobStatus.REQUESTED -> MaterialTheme.colorScheme.secondary to "Imeombwa"
        JobStatus.ACCEPTED -> MaterialTheme.colorScheme.primary to "Imekubaliwa"
        JobStatus.EN_ROUTE -> Color(0xFF9C27B0) to "Njiani"
        JobStatus.ARRIVED -> Color(0xFF00BCD4) to "Amefika"
        JobStatus.IN_PROGRESS -> MaterialTheme.colorScheme.tertiary to "Inaendelea"
        JobStatus.PROVIDER_COMPLETED -> Color(0xFFFF9800) to "Inasubiri uthibitisho"
        JobStatus.COMPLETED -> MaterialTheme.colorScheme.primary to "Imekamilika"
        JobStatus.CANCELLED -> MaterialTheme.colorScheme.error to "Imefutwa"
        JobStatus.DISPUTED -> MaterialTheme.colorScheme.error to "Imepingwa"
    }

    val needsConfirmation = booking.status == JobStatus.PROVIDER_COMPLETED

    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Status badge
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = statusColor.copy(alpha = 0.1f),
                modifier = Modifier.wrapContentWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    if (needsConfirmation) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = statusColor
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Provider photo
                Avatar(
                    imageUrl = booking.providerPhotoUrl,
                    size = 56.dp,
                    shape = AvatarShape.Circle
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        booking.providerName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${booking.category} · ${booking.scheduledDate}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Ombi #${booking.jobId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        booking.price,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Action buttons
            if (needsConfirmation) {
                // Provider completed - show prominent confirmation button
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4CAF50)
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Thibitisha na Kadiri", fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onClick,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Tazama")
                    }
                    OutlinedButton(
                        onClick = onContact,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.Phone,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Wasiliana")
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onClick,
                        modifier = Modifier.weight(1f),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                    ) {
                        Text("Tazama")
                    }

                    OutlinedButton(
                        onClick = onContact,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.Phone,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Wasiliana")
                    }
                }
            }

            // Chevron indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

// Data class for booking items
data class BookingItem(
    val id: String,
    val jobId: String,
    val providerName: String,
    val providerPhotoUrl: String?,
    val category: String,
    val scheduledDate: String,
    val price: String,
    val status: JobStatus,
    val providerPhone: String? = null,
    val publicId: String? = null  // For API calls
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
                    "Thibitisha Kazi",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                // Description
                Text(
                    "$providerName amekamilisha $serviceName. Tafadhali thibitisha na toa ukadiriaji.",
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
                        "Ukadiriaji wako",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (i in 1..5) {
                            Icon(
                                if (i <= selectedRating) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = "Nyota $i",
                                modifier = Modifier
                                    .size(40.dp)
                                    .clickable { selectedRating = i },
                                tint = if (i <= selectedRating) Color(0xFFFFC107) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                    Text(
                        when (selectedRating) {
                            1 -> "Mbaya sana"
                            2 -> "Mbaya"
                            3 -> "Wastani"
                            4 -> "Nzuri"
                            5 -> "Bora sana"
                            else -> ""
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Review text field
                OutlinedTextField(
                    value = reviewText,
                    onValueChange = { reviewText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Maoni (si lazima)") },
                    placeholder = { Text("Andika maoni yako kuhusu huduma...") },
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
                        Text("Baadaye")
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
                        Text("Thibitisha")
                    }
                }
            }
        }
    }
}
