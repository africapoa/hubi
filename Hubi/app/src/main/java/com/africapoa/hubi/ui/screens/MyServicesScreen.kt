package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.data.ServiceOfferingsRepository
import com.africapoa.hubi.data.ServiceOfferingCreateResponse
import com.africapoa.hubi.ui.components.HubiScaffold
import com.africapoa.hubi.ui.components.StateContainer
import kotlinx.coroutines.launch

@Composable
fun MyServicesScreen(
    onBack: () -> Unit = {},
    onAddService: () -> Unit = {},
    onEditService: (ServiceOfferingCreateResponse) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember { ServiceOfferingsRepository(context) }
    val scope = rememberCoroutineScope()

    var offerings by remember { mutableStateOf<List<ServiceOfferingCreateResponse>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var offeringToDelete by remember { mutableStateOf<ServiceOfferingCreateResponse?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    fun loadOfferings() {
        scope.launch {
            isLoading = true
            error = null
            repository.getServiceOfferings().fold(
                onSuccess = { offerings = it },
                onFailure = { error = it.message ?: "Imeshindwa kupakua huduma" }
            )
            isLoading = false
        }
    }

    fun deleteOffering(offering: ServiceOfferingCreateResponse) {
        scope.launch {
            repository.deleteServiceOffering(offering.id).fold(
                onSuccess = {
                    offerings = offerings.filter { it.id != offering.id }
                    showDeleteDialog = false
                },
                onFailure = { error = it.message ?: "Imeshindwa kufuta huduma" }
            )
        }
    }

    LaunchedEffect(Unit) {
        loadOfferings()
    }

    HubiScaffold(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Handyman, contentDescription = null, modifier = Modifier.size(24.dp))
                Text("Huduma Zangu")
            }
        },
        onBack = onBack,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddService,
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, "Ongeza huduma", tint = Color.White)
            }
        }
    ) { padding ->
        StateContainer(
            isLoading = isLoading,
            error = error,
            items = offerings,
            onRetry = { loadOfferings() },
            emptyIcon = Icons.Default.Info,
            emptyTitle = "Huna huduma zozote bado",
            emptyMessage = "Bonyeza (+) kuongeza huduma yako ya kwanza",
            modifier = modifier.padding(padding)
        ) { offeringList ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                items(offeringList) { offering ->
                    ServiceOfferingItem(
                        offering = offering,
                        onEdit = { onEditService(offering) },
                        onDelete = {
                            offeringToDelete = offering
                            showDeleteDialog = true
                        }
                    )
                    HorizontalDivider(
                        thickness = 2.dp,
                        color = Color.Black.copy(alpha = 0.15f)
                    )
                }
            }
        }
    }

    // Delete confirmation dialog
    if (showDeleteDialog && offeringToDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Futa Huduma?") },
            text = {
                Text("Je, una uhakika unataka kufuta \"${offeringToDelete?.name}\"? Hatua hii haiwezi kutenduliwa.")
            },
            confirmButton = {
                TextButton(
                    onClick = { offeringToDelete?.let { deleteOffering(it) } },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Futa")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Ghairi")
                }
            }
        )
    }
}

@Composable
private fun ServiceOfferingItem(
    offering: ServiceOfferingCreateResponse,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
    ) {
        // Title and action buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = offering.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        Icons.Default.Edit,
                        "Hariri",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        Icons.Default.Delete,
                        "Futa",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        // Service images row (if any)
        if (offering.images.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(offering.images.sortedBy { if (it.isPrimary) 0 else 1 }) { image ->
                    val fullUrl = if (image.url.startsWith("http")) {
                        image.url
                    } else {
                        BuildConfig.API_URL.trimEnd('/') + image.url
                    }
                    AsyncImage(
                        model = fullUrl,
                        contentDescription = image.caption ?: "Picha ya huduma",
                        modifier = Modifier
                            .size(80.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }

        // Description as bullet
        offering.description?.let { desc ->
            Spacer(modifier = Modifier.height(8.dp))
            DetailBullet(text = desc)
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Thin separator before details
        HorizontalDivider(
            thickness = 0.5.dp,
            color = Color.Black.copy(alpha = 0.1f)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Price and Duration with icons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            offering.priceTsh?.let { price ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Payments,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "TSh ${price.toString().reversed().chunked(3).joinToString(",").reversed()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Black.copy(alpha = 0.8f)
                    )
                }
            }

            offering.durationMinutes?.let { minutes ->
                val hours = minutes / 60
                val mins = minutes % 60
                val timeText = when {
                    hours > 0 && mins > 0 -> "${hours}h ${mins}min"
                    hours > 0 -> "${hours}h"
                    else -> "${mins}min"
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.AccessTime,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Black.copy(alpha = 0.8f)
                    )
                }
            }
        }

        // Availability as bullet
        if (offering.availableFrom != null && offering.availableTo != null) {
            Spacer(modifier = Modifier.height(8.dp))
            DetailBullet(
                text = "Muda wa huduma: ${offering.availableFrom} - ${offering.availableTo}"
            )
        }

        if (!offering.isActive) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "⚠ Haipo mtandaoni",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun DetailBullet(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = Color.Gray
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Black.copy(alpha = 0.8f)
        )
    }
}
