package com.africapoa.hubi.ui.map

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MiscellaneousServices
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.ui.components.ContentListItem
import com.africapoa.hubi.ui.components.IconText
import com.africapoa.hubi.ui.components.StatusBadge
import com.africapoa.hubi.ui.screens.ServiceProvider

/**
 * Map-specific UI components.
 * These are composables specific to the map feature.
 */

/**
 * Route distance badge - shows distance and travel time.
 */
@Composable
fun RouteDistanceBadge(
    distanceKm: Double,
    durationMin: Int,
    modifier: Modifier = Modifier
) {
    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Distance and time badge
        Card(
            modifier = Modifier.padding(horizontal = 16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconText(
                    icon = Icons.Default.Navigation,
                    text = "%.1f km".format(distanceKm),
                    iconSize = 20.dp,
                    spacing = 8.dp,
                    color = contentColor,
                    iconTint = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = " · ",
                    style = MaterialTheme.typography.bodyLarge,
                    color = contentColor.copy(alpha = 0.6f)
                )
                IconText(
                    icon = Icons.Default.Schedule,
                    text = "$durationMin min",
                    iconSize = 18.dp,
                    color = contentColor,
                    iconTint = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Tap hint chip
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFFF9800).copy(alpha = 0.9f),
            shadowElevation = 2.dp
        ) {
            IconText(
                icon = Icons.Default.Place,
                text = "Bofya duara kwa maelezo",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                color = Color.White,
                iconTint = Color.White,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Provider card for map list - uses reusable atomic components.
 */
@Composable
fun ProviderMapCard(
    provider: ServiceProvider,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ContentListItem(
        title = provider.name,
        imageUrl = provider.imageUrl,
        imageSize = 48.dp,
        subtitle = "${provider.travelTimeMinutes} dakika · ${String.format("%.1f km", provider.distanceKm)}",
        onClick = onClick,
        selected = selected,
        modifier = modifier,
        trailing = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (provider.subServices.isNotEmpty()) {
                    IconText(
                        icon = Icons.Default.MiscellaneousServices,
                        text = "${provider.subServices.size} huduma",
                        color = MaterialTheme.colorScheme.primary,
                        iconTint = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
                StatusBadge(
                    isPositive = provider.isOpenNow,
                    positiveText = "Wazi",
                    negativeText = "Imefungwa"
                )
            }
        }
    )
}
