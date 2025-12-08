package com.africapoa.hubi.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Horizontal scrollable filter chips for category selection.
 * Used in DiscoverScreen for inline filtering.
 *
 * @param categories List of category names to display
 * @param selectedCategories Currently selected categories (empty = "All")
 * @param onSelectionChange Callback when selection changes
 * @param allLabel Label for the "All" chip
 * @param modifier Modifier for the LazyRow
 */
@Composable
fun FilterChipRow(
    categories: List<String>,
    selectedCategories: Set<String>,
    onSelectionChange: (Set<String>) -> Unit,
    allLabel: String = "Zote",
    modifier: Modifier = Modifier
) {
    if (categories.isEmpty()) return

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        // "All" chip
        item {
            FilterChip(
                selected = selectedCategories.isEmpty(),
                onClick = { onSelectionChange(emptySet()) },
                label = { Text(allLabel, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                    selectedLabelColor = Color.White,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                border = if (selectedCategories.isEmpty()) null else FilterChipDefaults.filterChipBorder(
                    borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                    enabled = true,
                    selected = false
                )
            )
        }

        // Category chips
        items(categories) { category ->
            val isSelected = selectedCategories.contains(category)
            FilterChip(
                selected = isSelected,
                onClick = {
                    onSelectionChange(
                        if (isSelected) selectedCategories - category
                        else selectedCategories + category
                    )
                },
                label = { Text(category, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                    selectedLabelColor = Color.White,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                border = if (isSelected) null else FilterChipDefaults.filterChipBorder(
                    borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                    enabled = true,
                    selected = false
                )
            )
        }
    }
}

/**
 * Modal bottom sheet for multi-select category filtering.
 * Used in MapScreen for expanded filter options.
 *
 * @param visible Whether the sheet is visible
 * @param categories List of category names to display
 * @param selectedCategories Currently selected categories
 * @param onSelectionChange Callback when selection changes
 * @param onDismiss Callback when sheet is dismissed
 * @param title Sheet title
 * @param allLabel Label for the "All" option
 * @param heightFraction Fraction of screen height for the sheet
 */
@Composable
fun FilterSheet(
    visible: Boolean,
    categories: List<String>,
    selectedCategories: Set<String>,
    onSelectionChange: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
    title: String = "Chagua aina ya huduma",
    allLabel: String = "Zote",
    heightFraction: Float = 0.5f
) {
    if (!visible) return

    Box(modifier = Modifier.fillMaxSize()) {
        // Backdrop scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable { onDismiss() }
        )

        // Bottom sheet card
        Card(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(heightFraction)
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Drag handle
                DragHandle()

                // Header
                FilterSheetHeader(
                    title = title,
                    hasSelection = selectedCategories.isNotEmpty(),
                    onDismiss = onDismiss
                )

                Spacer(Modifier.height(8.dp))

                // Scrollable category list
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    // "All" option
                    FilterCheckboxItem(
                        label = allLabel,
                        checked = selectedCategories.isEmpty(),
                        isBold = selectedCategories.isEmpty(),
                        onCheckedChange = { onSelectionChange(emptySet()) }
                    )
                    FilterDivider()

                    // Category options
                    categories.forEach { category ->
                        val isSelected = selectedCategories.contains(category)
                        FilterCheckboxItem(
                            label = category,
                            checked = isSelected,
                            isBold = isSelected,
                            onCheckedChange = { checked ->
                                onSelectionChange(
                                    if (checked) selectedCategories + category
                                    else selectedCategories - category
                                )
                            }
                        )
                        FilterDivider()
                    }

                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun DragHandle() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(4.dp)
                .background(
                    Color.Gray.copy(alpha = 0.3f),
                    RoundedCornerShape(2.dp)
                )
        )
    }
}

@Composable
private fun FilterSheetHeader(
    title: String,
    hasSelection: Boolean,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        IconButton(onClick = onDismiss) {
            Icon(
                if (hasSelection) Icons.Default.Check else Icons.Default.Close,
                contentDescription = if (hasSelection) "Tekeleza" else "Funga",
                tint = if (hasSelection) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun FilterCheckboxItem(
    label: String,
    checked: Boolean,
    isBold: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
        Spacer(Modifier.width(8.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun FilterDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color.Gray.copy(alpha = 0.2f))
    )
}
