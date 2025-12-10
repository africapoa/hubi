package com.africapoa.hubi.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import coil.compose.AsyncImage
import com.africapoa.hubi.ui.components.Avatar
import com.africapoa.hubi.ui.components.AvatarShape
import com.africapoa.hubi.ui.design.HubiRadius
import com.africapoa.hubi.ui.design.HubiSpacing
import com.africapoa.hubi.ui.theme.discoverGradient

/**
 * Badge types for profile headers.
 */
sealed class ProfileBadge {
    data class Rating(val value: Double, val count: Int? = null) : ProfileBadge()
    data class Distance(val km: Double) : ProfileBadge()
    data class Status(val isOpen: Boolean) : ProfileBadge()
    data class Custom(val icon: ImageVector, val text: String, val color: Color) : ProfileBadge()
}

/**
 * Cover photo with gradient overlay for edge-to-edge profile headers.
 */
@Composable
fun ProfileCoverPhoto(
    coverUrl: String?,
    modifier: Modifier = Modifier,
    height: Dp = 220.dp,
    onClick: (() -> Unit)? = null
) {
    val isDarkTheme = isSystemInDarkTheme()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .let { if (onClick != null && !coverUrl.isNullOrBlank()) it.clickable(onClick = onClick) else it }
    ) {
        if (!coverUrl.isNullOrBlank()) {
            AsyncImage(
                model = coverUrl,
                contentDescription = "Cover photo",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(discoverGradient(isDarkTheme))
            )
        }

        // Dark gradient overlay for status bar visibility
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.5f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

/**
 * Floating back button for profile screens.
 */
@Composable
fun ProfileBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .statusBarsPadding()
            .padding(HubiSpacing.sm)
            .shadow(4.dp, CircleShape)
            .background(Color.Black.copy(alpha = 0.3f), CircleShape)
    ) {
        Icon(
            Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = Color.White
        )
    }
}

/**
 * Avatar section with name, subtitle, and optional badges.
 */
@Composable
fun ProfileAvatarSection(
    avatarUrl: String?,
    name: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    avatarSize: Dp = 110.dp,
    onAvatarClick: (() -> Unit)? = null,
    badges: List<ProfileBadge> = emptyList()
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(HubiSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Avatar
        Surface(
            modifier = Modifier
                .size(avatarSize)
                .let { if (onAvatarClick != null) it.clickable(onClick = onAvatarClick) else it },
            shape = CircleShape,
            shadowElevation = 8.dp,
            tonalElevation = 2.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            if (!avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = name.firstOrNull()?.uppercase() ?: "?",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Spacer(Modifier.height(HubiSpacing.lg))

        // Name
        Text(
            text = name,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        // Subtitle
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        // Badges row
        if (badges.isNotEmpty()) {
            Spacer(Modifier.height(HubiSpacing.md))
            ProfileBadgesRow(badges = badges)
        }
    }
}

/**
 * Row of profile badges (rating, distance, status, etc.)
 */
@Composable
fun ProfileBadgesRow(
    badges: List<ProfileBadge>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        badges.forEach { badge ->
            when (badge) {
                is ProfileBadge.Rating -> RatingBadge(rating = badge.value, count = badge.count)
                is ProfileBadge.Distance -> DistanceBadge(km = badge.km)
                is ProfileBadge.Status -> StatusBadge(isOpen = badge.isOpen)
                is ProfileBadge.Custom -> CustomBadge(icon = badge.icon, text = badge.text, color = badge.color)
            }
        }
    }
}

@Composable
private fun RatingBadge(rating: Double, count: Int?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.Star,
                contentDescription = null,
                tint = Color(0xFFFFC107),
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = String.format("%.1f", rating),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
            if (count != null) {
                Text(
                    text = " ($count)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = "Tathmini",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DistanceBadge(km: Double) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.Place,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = String.format("%.1f km", km),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Text(
            text = "Umbali",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StatusBadge(isOpen: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            color = if (isOpen) Color(0xFF4CAF50) else Color(0xFFF44336),
            shape = RoundedCornerShape(HubiRadius.md),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = HubiSpacing.md, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    if (isOpen) Icons.Default.CheckCircle else Icons.Default.Cancel,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (isOpen) "Wazi" else "Imefungwa",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Hali",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CustomBadge(icon: ImageVector, text: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = color
            )
        }
    }
}
