package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Generic list item component used throughout the app.
 *
 * Layout pattern:
 * ┌───────────────────────────────────────────────────┐
 * │ [Icon/Checkbox]  Label Text        [Actions...]   │
 * │                  Value Text                       │
 * └───────────────────────────────────────────────────┘
 *
 * Examples:
 * - Info display: Icon + Label/Value + Edit button
 * - Navigation: Icon + Label + Arrow
 * - Selectable: Checkbox + Label/Value + Actions
 * - Confirmed field: Label/Value + Edit button
 */
@Composable
fun InfoListItem(
    // Content
    label: String,
    value: String? = null,  // If null, single-line mode

    // Leading (left side)
    leadingIcon: ImageVector? = null,
    leadingIconTint: Color = MaterialTheme.colorScheme.primary,
    showCheckbox: Boolean = false,
    checked: Boolean = false,
    onCheckedChange: ((Boolean) -> Unit)? = null,

    // Trailing actions (right side)
    trailingActions: List<IconAction> = emptyList(),
    showTrailingArrow: Boolean = false,  // Common pattern for navigation

    // Styling
    labelStyle: androidx.compose.ui.text.TextStyle? = null,  // Auto-determined based on editability
    labelColor: Color? = null,  // Auto-determined based on editability
    valueStyle: androidx.compose.ui.text.TextStyle? = null,  // Auto-determined based on editability
    valueFontWeight: FontWeight? = null,  // Auto-determined based on editability
    valueColor: Color? = null,  // Auto-determined based on editability

    // Interaction
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,

    // Layout
    contentPadding: PaddingValues = PaddingValues(vertical = 12.dp),
    modifier: Modifier = Modifier
) {
    // Determine if item is editable (has actions or is clickable)
    val isEditable = trailingActions.isNotEmpty() || onClick != null

    // Auto-select styles based on editability
    val finalLabelStyle = labelStyle ?: if (isEditable) {
        MaterialTheme.typography.labelMedium
    } else {
        MaterialTheme.typography.titleLarge
    }

    val finalLabelColor = labelColor ?: if (isEditable) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    val finalValueStyle = valueStyle ?: if (isEditable) {
        MaterialTheme.typography.bodyLarge
    } else {
        MaterialTheme.typography.bodySmall
    }

    val finalValueFontWeight = valueFontWeight ?: if (isEditable) {
        FontWeight.Medium
    } else {
        FontWeight.Normal
    }

    val finalValueColor = valueColor ?: if (isEditable) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val rowModifier = if (onClick != null && enabled) {
        modifier.clickable(onClick = onClick)
    } else {
        modifier
    }

    Row(
        modifier = rowModifier
            .fillMaxWidth()
            .padding(contentPadding),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = if (value == null) Alignment.CenterVertically else Alignment.Top
    ) {
        // Left side: Icon/Checkbox + Content
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = if (value == null) Alignment.CenterVertically else Alignment.Top
        ) {
            // Leading icon or checkbox
            when {
                showCheckbox && onCheckedChange != null -> {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = if (enabled) onCheckedChange else null,
                        enabled = enabled
                    )
                }
                leadingIcon != null -> {
                    Icon(
                        leadingIcon,
                        contentDescription = null,
                        tint = leadingIconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Label and Value
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = label,
                    style = finalLabelStyle,
                    color = finalLabelColor
                )

                value?.let {
                    Text(
                        text = it,
                        style = finalValueStyle,
                        fontWeight = finalValueFontWeight,
                        color = finalValueColor
                    )
                }
            }
        }

        // Right side: Actions
        if (trailingActions.isNotEmpty() || showTrailingArrow) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                trailingActions.forEach { action ->
                    IconButton(
                        onClick = action.onClick,
                        enabled = enabled && action.enabled,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            action.icon,
                            contentDescription = action.contentDescription,
                            modifier = Modifier.size(action.iconSize),
                            tint = if (action.tint == Color.Unspecified) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                action.tint
                            }
                        )
                    }
                }

                if (showTrailingArrow) {
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = "Navigate",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

// ============================================================================
// ICON ACTION DATA CLASS & COMMON PRESETS
// ============================================================================

/**
 * Data class for trailing icon actions
 */
data class IconAction(
    val icon: ImageVector,
    val contentDescription: String,
    val onClick: () -> Unit,
    val tint: Color = Color.Unspecified,  // Uses theme primary if unspecified
    val iconSize: Dp = 18.dp,
    val enabled: Boolean = true
)

/**
 * Common IconAction presets to reduce repetition
 */
object IconActions {

    @Composable
    fun Edit(
        onClick: () -> Unit,
        enabled: Boolean = true,
        contentDescription: String = "Hariri"
    ) = IconAction(
        icon = Icons.Default.Edit,
        contentDescription = contentDescription,
        onClick = onClick,
        tint = MaterialTheme.colorScheme.primary,
        iconSize = 18.dp,
        enabled = enabled
    )

    @Composable
    fun Delete(
        onClick: () -> Unit,
        enabled: Boolean = true,
        contentDescription: String = "Futa"
    ) = IconAction(
        icon = Icons.Default.Delete,
        contentDescription = contentDescription,
        onClick = onClick,
        tint = MaterialTheme.colorScheme.error,
        iconSize = 16.dp,
        enabled = enabled
    )

    @Composable
    fun Call(
        onClick: () -> Unit,
        enabled: Boolean = true,
        contentDescription: String = "Piga simu"
    ) = IconAction(
        icon = Icons.Default.Phone,
        contentDescription = contentDescription,
        onClick = onClick,
        tint = MaterialTheme.colorScheme.primary,
        iconSize = 18.dp,
        enabled = enabled
    )

    @Composable
    fun More(
        onClick: () -> Unit,
        enabled: Boolean = true,
        contentDescription: String = "Zaidi"
    ) = IconAction(
        icon = Icons.Default.MoreVert,
        contentDescription = contentDescription,
        onClick = onClick,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        iconSize = 20.dp,
        enabled = enabled
    )

    @Composable
    fun Info(
        onClick: () -> Unit,
        enabled: Boolean = true,
        contentDescription: String = "Maelezo"
    ) = IconAction(
        icon = Icons.Default.Info,
        contentDescription = contentDescription,
        onClick = onClick,
        tint = MaterialTheme.colorScheme.primary,
        iconSize = 18.dp,
        enabled = enabled
    )
}

// ============================================================================
// ANDROID STUDIO PREVIEWS
// ============================================================================

@Preview(name = "Confirmed Field", showBackground = true)
@Composable
private fun PreviewConfirmedField() {
    MaterialTheme {
        Surface {
            InfoListItem(
                label = "Jina la Biashara",
                value = "Fundi Bora Services",
                trailingActions = listOf(
                    IconActions.Edit(onClick = { })
                ),
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview(name = "With Leading Icon", showBackground = true)
@Composable
private fun PreviewWithLeadingIcon() {
    MaterialTheme {
        Surface {
            InfoListItem(
                leadingIcon = Icons.Default.LocationOn,
                label = "Mahali",
                value = "Kinondoni, Dar es Salaam",
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview(name = "Selectable with Multiple Actions", showBackground = true)
@Composable
private fun PreviewSelectableMultipleActions() {
    var checked by remember { mutableStateOf(true) }

    MaterialTheme {
        Surface {
            InfoListItem(
                showCheckbox = true,
                checked = checked,
                onCheckedChange = { checked = it },
                label = "Kusafisha vyumba 3",
                value = "TSh 50,000",
                trailingActions = listOf(
                    IconActions.Edit(onClick = { }),
                    IconActions.Delete(onClick = { })
                ),
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview(name = "Navigation Item", showBackground = true)
@Composable
private fun PreviewNavigationItem() {
    MaterialTheme {
        Surface {
            InfoListItem(
                leadingIcon = Icons.Default.Settings,
                label = "Mipangilio",
                showTrailingArrow = true,
                onClick = { },
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview(name = "Single Line with Icon", showBackground = true)
@Composable
private fun PreviewSingleLine() {
    MaterialTheme {
        Surface {
            InfoListItem(
                leadingIcon = Icons.Default.Person,
                label = "Wasifu Wangu",
                showTrailingArrow = true,
                onClick = { },
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview(name = "Booking Detail Read-Only", showBackground = true)
@Composable
private fun PreviewBookingDetail() {
    MaterialTheme {
        Surface {
            Column {
                InfoListItem(
                    leadingIcon = Icons.Default.CalendarToday,
                    label = "Tarehe ya Huduma",
                    value = "15 Januari, 2025",
                    modifier = Modifier.padding(16.dp)
                )
                HorizontalDivider()
                InfoListItem(
                    leadingIcon = Icons.Default.Schedule,
                    label = "Muda",
                    value = "Kuanzia: 09:00 Mpaka: 12:00",
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@Preview(name = "With More Action", showBackground = true)
@Composable
private fun PreviewWithMoreAction() {
    MaterialTheme {
        Surface {
            InfoListItem(
                leadingIcon = Icons.Default.Build,
                label = "Huduma",
                value = "Ujenzi wa Nyumba",
                trailingActions = listOf(
                    IconActions.More(onClick = { })
                ),
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview(name = "Service Time Confirmed", showBackground = true)
@Composable
private fun PreviewServiceTime() {
    MaterialTheme {
        Surface {
            InfoListItem(
                label = "Muda wa Kazi",
                value = "Kuanzia: 07:00 Mpaka: 18:00",
                trailingActions = listOf(
                    IconActions.Edit(onClick = { })
                ),
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview(name = "Multiple Items List", showBackground = true)
@Composable
private fun PreviewMultipleItemsList() {
    MaterialTheme {
        Surface {
            Column {
                InfoListItem(
                    label = "Jina la Biashara",
                    value = "Fundi Bora Services",
                    trailingActions = listOf(
                        IconActions.Edit(onClick = { })
                    ),
                    modifier = Modifier.padding(16.dp)
                )
                HorizontalDivider()
                InfoListItem(
                    label = "Eneo la Huduma",
                    value = "Kinondoni, Dar es Salaam",
                    trailingActions = listOf(
                        IconActions.Edit(onClick = { })
                    ),
                    modifier = Modifier.padding(16.dp)
                )
                HorizontalDivider()
                InfoListItem(
                    label = "Simu",
                    value = "+255 712 345 678",
                    trailingActions = listOf(
                        IconActions.Call(onClick = { }),
                        IconActions.Edit(onClick = { })
                    ),
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@Preview(name = "Disabled State", showBackground = true)
@Composable
private fun PreviewDisabledState() {
    MaterialTheme {
        Surface {
            InfoListItem(
                label = "Jina la Biashara",
                value = "Fundi Bora Services",
                trailingActions = listOf(
                    IconActions.Edit(onClick = { })
                ),
                enabled = false,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
