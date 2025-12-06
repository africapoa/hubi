package com.africapoa.hubi.ui.screens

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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.africapoa.hubi.R
import com.africapoa.hubi.data.booking.JobStatus
import com.africapoa.hubi.ui.theme.HubiTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyBookingsScreen(
    bookings: List<BookingItem> = emptyList(),
    onBookingClick: (BookingItem) -> Unit = {},
    onContactProvider: (BookingItem) -> Unit = {},
    onBottomNavigation: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) }

    val tabs = listOf("Zinazoendelea", "Timilifu", "Zilofutwa")

    val filteredBookings = remember(bookings, selectedTab) {
        when (selectedTab) {
            0 -> bookings.filter {
                it.status == JobStatus.REQUESTED ||
                        it.status == JobStatus.ACCEPTED ||
                        it.status == JobStatus.IN_PROGRESS
            }
            1 -> bookings.filter { it.status == JobStatus.COMPLETED }
            2 -> bookings.filter { it.status == JobStatus.CANCELLED }
            else -> bookings
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Miadi yangu",
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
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
                            onContact = { onContactProvider(booking) }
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
    onContact: () -> Unit
) {
    val (statusColor, statusText) = when (booking.status) {
        JobStatus.REQUESTED -> MaterialTheme.colorScheme.secondary to "Imeombwa"
        JobStatus.ACCEPTED -> MaterialTheme.colorScheme.primary to "Imekubaliwa"
        JobStatus.IN_PROGRESS -> MaterialTheme.colorScheme.tertiary to "Inaendelea"
        JobStatus.COMPLETED -> MaterialTheme.colorScheme.primary to "Imekamilika"
        JobStatus.CANCELLED -> MaterialTheme.colorScheme.error to "Imefutwa"
    }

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
                Text(
                    statusText,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = statusColor,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Provider photo
                AsyncImage(
                    model = booking.providerPhotoUrl,
                    contentDescription = booking.providerName,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                    error = painterResource(R.drawable.hubi),
                    placeholder = painterResource(R.drawable.hubi)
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
    val providerPhone: String? = null
)
