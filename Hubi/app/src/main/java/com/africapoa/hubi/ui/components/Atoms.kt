package com.africapoa.hubi.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.africapoa.hubi.ui.theme.Blue200
import com.africapoa.hubi.ui.theme.Blue300
import com.africapoa.hubi.ui.theme.Gray300
import com.africapoa.hubi.ui.theme.Gray400

/**
 * Atomic UI Components - Reusable building blocks for the Hubi app.
 *
 * Hierarchy:
 * - Atoms: IconText, StatusBadge, Avatar
 * - Molecules: InfoRow, ContentListItem, ActionRow
 */

// ==================== ATOMS ====================

/**
 * Icon with text - the most common pattern in the app.
 *
 * Usage:
 * ```
 * IconText(Icons.Default.LocationOn, "Kimara Mwisho")
 * IconText(Icons.Default.Star, "4.6", color = Color(0xFFFFC107))
 * ```
 */
@Composable
fun IconText(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    iconSize: Dp = 16.dp,
    spacing: Dp = 4.dp,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconTint: Color = color,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodySmall,
    fontWeight: FontWeight? = null,
    maxLines: Int = 1
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(iconSize),
            tint = iconTint
        )
        Text(
            text = text,
            style = style,
            color = color,
            fontWeight = fontWeight,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Status badge - shows open/closed, active/inactive states.
 *
 * Usage:
 * ```
 * StatusBadge(isPositive = true, positiveText = "Wazi", negativeText = "Imefungwa")
 * StatusBadge(isPositive = booking.isConfirmed, positiveText = "Imethibitishwa")
 * ```
 */
@Composable
fun StatusBadge(
    isPositive: Boolean,
    positiveText: String,
    negativeText: String = "",
    modifier: Modifier = Modifier,
    positiveColor: Color = MaterialTheme.colorScheme.primary,
    negativeColor: Color = MaterialTheme.colorScheme.error,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.labelSmall,
    showBackground: Boolean = false
) {
    val text = if (isPositive) positiveText else negativeText
    val color = if (isPositive) positiveColor else negativeColor

    if (text.isEmpty()) return

    if (showBackground) {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(12.dp),
            color = color.copy(alpha = 0.1f)
        ) {
            Text(
                text = text,
                style = style,
                color = color,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    } else {
        Text(
            text = text,
            style = style,
            color = color,
            modifier = modifier
        )
    }
}

/**
 * Avatar - circular or rounded image with fallback.
 *
 * Usage:
 * ```
 * Avatar(imageUrl = provider.imageUrl, size = 48.dp)
 * Avatar(imageUrl = user.photoUrl, shape = AvatarShape.Rounded)
 * ```
 */
enum class AvatarShape { Circle, Rounded }

/**
 * Placeholder for avatars - shows a soft gradient background with a person icon.
 * Much nicer than the harsh black logo.
 */
@Composable
fun AvatarPlaceholder(
    size: Dp,
    shape: AvatarShape,
    modifier: Modifier = Modifier
) {
    val clipShape = when (shape) {
        AvatarShape.Circle -> CircleShape
        AvatarShape.Rounded -> RoundedCornerShape(12.dp)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(clipShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Gray300, Gray400)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = null,
            modifier = Modifier.size(size * 0.6f),
            tint = Color.White.copy(alpha = 0.85f)
        )
    }
}

@Composable
fun Avatar(
    imageUrl: String?,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    shape: AvatarShape = AvatarShape.Circle,
    borderWidth: Dp = 0.dp,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    onClick: (() -> Unit)? = null
) {
    val clipShape = when (shape) {
        AvatarShape.Circle -> CircleShape
        AvatarShape.Rounded -> RoundedCornerShape(12.dp)
    }

    val surfaceModifier = modifier
        .size(size)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    if (borderWidth > 0.dp) {
        Surface(
            modifier = surfaceModifier,
            shape = clipShape,
            border = BorderStroke(borderWidth, borderColor),
            shadowElevation = 2.dp
        ) {
            SubcomposeAsyncImage(
                model = imageUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                loading = { AvatarPlaceholder(size, shape) },
                error = { AvatarPlaceholder(size, shape) }
            )
        }
    } else {
        SubcomposeAsyncImage(
            model = imageUrl,
            contentDescription = null,
            modifier = surfaceModifier.clip(clipShape),
            contentScale = ContentScale.Crop,
            loading = { AvatarPlaceholder(size, shape) },
            error = { AvatarPlaceholder(size, shape) }
        )
    }
}

// ==================== MOLECULES ====================

/**
 * Info row - label with value and optional icon.
 *
 * Usage:
 * ```
 * InfoRow(icon = Icons.Default.LocationOn, label = "Umbali", value = "1.5 km")
 * InfoRow(label = "Bei", value = "TSh 50,000")
 * ```
 */
@Composable
fun InfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    valueFontWeight: FontWeight = FontWeight.Medium
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = iconTint
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = labelColor
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor,
            fontWeight = valueFontWeight
        )
    }
}

/**
 * Content list item - the universal list item pattern.
 * Image + Title + Subtitle + Trailing content
 *
 * Usage:
 * ```
 * ContentListItem(
 *     imageUrl = provider.imageUrl,
 *     title = provider.name,
 *     subtitle = provider.category,
 *     onClick = { onProviderClick(provider) },
 *     trailing = { StatusBadge(provider.isOpenNow, "Wazi", "Imefungwa") }
 * )
 * ```
 */
@Composable
fun ContentListItem(
    title: String,
    modifier: Modifier = Modifier,
    imageUrl: String? = null,
    imageSize: Dp = 48.dp,
    imageShape: AvatarShape = AvatarShape.Circle,
    subtitle: String? = null,
    subtitleMaxLines: Int = 1,
    onClick: (() -> Unit)? = null,
    selected: Boolean = false,
    trailing: @Composable (() -> Unit)? = null
) {
    val cardColors = if (selected) {
        CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
        )
    } else {
        CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    val border = if (selected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else null

    Card(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick ?: {},
        enabled = onClick != null,
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (selected) 4.dp else 1.dp
        ),
        shape = RoundedCornerShape(12.dp),
        colors = cardColors,
        border = border
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (imageUrl != null) {
                Avatar(
                    imageUrl = imageUrl,
                    size = imageSize,
                    shape = imageShape
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = subtitleMaxLines,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (trailing != null) {
                trailing()
            }
        }
    }
}

/**
 * Action button data for ActionRow.
 */
data class ActionButtonData(
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val isPrimary: Boolean = false
)

/**
 * Action row - horizontal row of action buttons.
 *
 * Usage:
 * ```
 * ActionRow(
 *     actions = listOf(
 *         ActionButtonData(Icons.Default.Phone, "Piga", { callProvider() }),
 *         ActionButtonData(Icons.Default.Navigation, "Nenda", { navigate() }),
 *         ActionButtonData(Icons.Default.Book, "Weka", { book() }, isPrimary = true)
 *     )
 * )
 * ```
 */
@Composable
fun ActionRow(
    actions: List<ActionButtonData>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        actions.forEach { action ->
            if (action.isPrimary) {
                Button(
                    onClick = action.onClick,
                    modifier = Modifier.weight(1f),
                    enabled = action.enabled
                ) {
                    Icon(
                        action.icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(action.label)
                }
            } else {
                OutlinedButton(
                    onClick = action.onClick,
                    modifier = Modifier.weight(1f),
                    enabled = action.enabled
                ) {
                    Icon(
                        action.icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(action.label)
                }
            }
        }
    }
}

/**
 * Chip group - horizontal scrollable list of filter chips.
 *
 * Usage:
 * ```
 * ChipGroup(
 *     items = categories,
 *     selectedItems = setOf(selectedCategory),
 *     onSelectionChanged = { onCategorySelected(it.first()) },
 *     labelSelector = { it.name }
 * )
 * ```
 */
@Composable
fun <T> ChipGroup(
    items: List<T>,
    selectedItems: Set<T>,
    onSelectionChanged: (Set<T>) -> Unit,
    modifier: Modifier = Modifier,
    labelSelector: (T) -> String,
    multiSelect: Boolean = false
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            val isSelected = item in selectedItems
            FilterChip(
                selected = isSelected,
                onClick = {
                    val newSelection = if (multiSelect) {
                        if (isSelected) selectedItems - item else selectedItems + item
                    } else {
                        if (isSelected) emptySet() else setOf(item)
                    }
                    onSelectionChanged(newSelection)
                },
                label = { Text(labelSelector(item)) }
            )
        }
    }
}
