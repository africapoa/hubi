package com.africapoa.hubi.ui.forms

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.ui.design.HubiCard
import com.africapoa.hubi.ui.design.HubiSpacing

/**
 * Option for checklist items.
 */
data class ChecklistOption<T>(
    val value: T,
    val label: String,
    val description: String? = null,
    val icon: ImageVector? = null,
    val trailingText: String? = null  // e.g., price
)

/**
 * Multiple checkbox selection field.
 */
@Composable
fun <T> ChecklistField(
    selectedValues: Set<T>,
    options: List<ChecklistOption<T>>,
    onSelectionChange: (Set<T>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showDividers: Boolean = true,
    maxHeight: Int? = null  // Optional max items before scrolling
) {
    HubiCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(HubiSpacing.lg)
        ) {
            options.forEachIndexed { index, option ->
                val isChecked = option.value in selectedValues

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = enabled) {
                            val newSelection = if (isChecked) {
                                selectedValues - option.value
                            } else {
                                selectedValues + option.value
                            }
                            onSelectionChange(newSelection)
                        }
                        .padding(vertical = HubiSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = { checked ->
                            val newSelection = if (checked) {
                                selectedValues + option.value
                            } else {
                                selectedValues - option.value
                            }
                            onSelectionChange(newSelection)
                        },
                        enabled = enabled
                    )
                    Spacer(Modifier.width(HubiSpacing.sm))
                    if (option.icon != null) {
                        Icon(
                            option.icon,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = if (isChecked)
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(HubiSpacing.sm))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        if (option.description != null) {
                            Text(
                                text = option.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (option.trailingText != null) {
                        Text(
                            text = option.trailingText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (showDividers && index < options.lastIndex) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = HubiSpacing.xs))
                }
            }
        }
    }
}

/**
 * Chip-based multi-select field.
 */
@Composable
fun <T> ChipSelectField(
    selectedValues: Set<T>,
    options: List<ChecklistOption<T>>,
    onSelectionChange: (Set<T>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = HubiSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(HubiSpacing.sm)
    ) {
        options.forEach { option ->
            val isSelected = option.value in selectedValues
            FilterChip(
                selected = isSelected,
                onClick = {
                    if (enabled) {
                        val newSelection = if (isSelected) {
                            selectedValues - option.value
                        } else {
                            selectedValues + option.value
                        }
                        onSelectionChange(newSelection)
                    }
                },
                label = { Text(option.label) },
                enabled = enabled,
                leadingIcon = option.icon?.let {
                    {
                        Icon(
                            it,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            )
        }
    }
}

/**
 * Selection summary showing count and action.
 */
@Composable
fun SelectionSummary(
    selectedCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier,
    label: String = "Vimechaguliwa",
    onClearAll: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$label: $selectedCount / $totalCount",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (onClearAll != null && selectedCount > 0) {
            TextButton(onClick = onClearAll) {
                Text("Futa zote")
            }
        }
    }
}
