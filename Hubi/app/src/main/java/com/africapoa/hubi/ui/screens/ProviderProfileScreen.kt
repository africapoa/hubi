package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import coil.compose.AsyncImage
import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.ui.profile.*
import com.africapoa.hubi.ui.design.HubiSpacing

@Composable
fun ProviderProfileScreen(
    provider: ServiceProvider,
    onBackClick: () -> Unit,
    onBookClick: () -> Unit,
    onCallClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showImageViewer by remember { mutableStateOf(false) }
    var viewerImageUrl by remember { mutableStateOf<String?>(null) }

    // Image viewer
    if (showImageViewer && viewerImageUrl != null) {
        ProfileImageViewer(
            imageUrl = viewerImageUrl!!,
            onDismiss = { showImageViewer = false }
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
        ) {
            // Cover photo
            ProfileCoverPhoto(
                coverUrl = provider.coverPhotoUrl,
                onClick = if (!provider.coverPhotoUrl.isNullOrBlank()) {
                    { viewerImageUrl = provider.coverPhotoUrl; showImageViewer = true }
                } else null
            )

            // Main card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-70).dp)
                    .padding(horizontal = HubiSpacing.lg),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Avatar and badges
                    ProfileAvatarSection(
                        avatarUrl = provider.imageUrl,
                        name = provider.name,
                        subtitle = "${provider.category} · Tangu ${provider.since}",
                        onAvatarClick = if (!provider.imageUrl.isNullOrBlank()) {
                            { viewerImageUrl = provider.imageUrl; showImageViewer = true }
                        } else null,
                        badges = listOf(
                            ProfileBadge.Rating(provider.rating),
                            ProfileBadge.Distance(provider.distanceKm),
                            ProfileBadge.Status(provider.isOpenNow)
                        )
                    )

                    // Services Section
                    if (provider.subServices.isNotEmpty()) {
                        ProfileSection(title = "Huduma Zinazotolewa") {
                            provider.subServices.forEachIndexed { index, service ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant
                                    )
                                }
                                ServiceItemRow(service = service)
                            }
                        }
                    }

                    // Portfolio Images
                    val allImages = remember(provider.subServices) {
                        provider.subServices.flatMap { it.images }
                    }
                    if (allImages.isNotEmpty()) {
                        ProfileSection(
                            title = "Picha za Kazi",
                            action = {
                                Text(
                                    "${allImages.size} picha",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(HubiSpacing.sm)
                            ) {
                                allImages.forEach { image ->
                                    val fullUrl = if (image.url.startsWith("http")) image.url
                                    else BuildConfig.API_URL.trimEnd('/') + image.url

                                    Surface(
                                        modifier = Modifier
                                            .size(120.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                viewerImageUrl = fullUrl
                                                showImageViewer = true
                                            },
                                        shape = RoundedCornerShape(8.dp),
                                        tonalElevation = 2.dp
                                    ) {
                                        AsyncImage(
                                            model = fullUrl,
                                            contentDescription = image.caption ?: "Picha ya kazi",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Contact Section
                    ProfileSection(title = "Mawasiliano") {
                        provider.phoneNumber?.let { phone ->
                            ProfileInfoItem(
                                label = "Simu",
                                value = phone,
                                icon = Icons.Default.Phone
                            )
                        }
                        provider.areaName?.let { area ->
                            ProfileInfoItem(
                                label = "Eneo",
                                value = area,
                                icon = Icons.Default.LocationOn
                            )
                        }
                        provider.availabilitySummary?.let { hours ->
                            ProfileInfoItem(
                                label = "Masaa ya kazi",
                                value = hours,
                                icon = Icons.Default.AccessTime
                            )
                        }
                    }

                    // Info Banner
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(HubiSpacing.lg),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(HubiSpacing.md))
                        Text(
                            text = "Bonyeza \"Weka Miadi\" ili kuagiza huduma kutoka kwa mtoa huduma huyu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(100.dp))
        }

        // Floating back button
        ProfileBackButton(
            onClick = onBackClick,
            modifier = Modifier.align(Alignment.TopStart)
        )

        // Bottom Action Bar
        Surface(
            tonalElevation = 8.dp,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(HubiSpacing.lg),
                horizontalArrangement = Arrangement.spacedBy(HubiSpacing.md)
            ) {
                OutlinedButton(
                    onClick = onCallClick,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Phone, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(HubiSpacing.sm))
                    Text("Piga Simu")
                }
                Button(
                    onClick = onBookClick,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CalendarMonth, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(HubiSpacing.sm))
                    Text("Weka Miadi")
                }
            }
        }
    }
}

@Composable
private fun ServiceItemRow(service: ProviderSubService) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = HubiSpacing.md),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = service.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Normal
            )
            service.duration?.let { duration ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Muda wake: $duration",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!service.availableFrom.isNullOrBlank() && !service.availableTo.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Iko wazi: ${service.availableFrom} - ${service.availableTo}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Text(
            text = service.price,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
