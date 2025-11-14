package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

/**
 * Editor card for a single service offering.
 * Handles category selection, availability times, and service items.
 *
 * This component replaces 500+ lines of nested code in ProviderRegistrationScreen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceOfferingCard(
    offering: ServiceOffering,
    offeringIndex: Int,
    totalOfferings: Int,
    availableCategories: List<ServiceCategory>,
    focusManager: FocusManager,
    onOfferingChange: (ServiceOffering) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Delete button for multiple offerings
            if (totalOfferings > 1) {
                ServiceOfferingHeader(
                    index = offeringIndex,
                    onDelete = onDelete
                )
                HorizontalDivider()
            }

            // Category selector
            CategoryDropdown(
                category = offering.category,
                isConfirmed = offering.isCategoryConfirmed,
                categories = availableCategories,
                focusManager = focusManager,
                onCategoryChange = { newCategory, confirmed ->
                    onOfferingChange(offering.copy(category = newCategory, isCategoryConfirmed = confirmed))
                }
            )

            // Show times and items only after category is confirmed
            if (offering.isCategoryConfirmed) {
                HorizontalDivider()

                AvailabilityTimeFields(
                    startTime = offering.availabilityStart,
                    endTime = offering.availabilityEnd,
                    isStartConfirmed = offering.isStartTimeConfirmed,
                    isEndConfirmed = offering.isEndTimeConfirmed,
                    focusManager = focusManager,
                    onTimesChange = { start, end, startConfirmed, endConfirmed ->
                        onOfferingChange(
                            offering.copy(
                                availabilityStart = start,
                                availabilityEnd = end,
                                isStartTimeConfirmed = startConfirmed,
                                isEndTimeConfirmed = endConfirmed
                            )
                        )
                    }
                )

                HorizontalDivider()

                ServiceItemsList(
                    items = offering.items,
                    focusManager = focusManager,
                    offeringIndex = offeringIndex,
                    onItemsChange = { newItems ->
                        onOfferingChange(offering.copy(items = newItems))
                    }
                )
            }
        }
    }
}

@Composable
private fun ServiceOfferingHeader(
    index: Int,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Huduma ${index + 1}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Futa",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryDropdown(
    category: String,
    isConfirmed: Boolean,
    categories: List<ServiceCategory>,
    focusManager: FocusManager,
    onCategoryChange: (String, Boolean) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var searchText by remember(category) { mutableStateOf(category) }
    val focusRequester = remember { FocusRequester() }

    if (!isConfirmed) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = searchText,
                onValueChange = {
                    searchText = it
                    expanded = true
                    onCategoryChange(it, false)
                },
                label = { Text("Aina ya Huduma") },
                placeholder = { Text("Andika au chagua...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor()
                    .focusRequester(focusRequester),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (category.isNotBlank()) {
                            onCategoryChange(category, true)
                            expanded = false
                            focusManager.clearFocus()
                        }
                    }
                ),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                categories.filter { it.name.contains(searchText, ignoreCase = true) }.forEach { cat ->
                    DropdownMenuItem(
                        text = { Text(cat.name) },
                        onClick = {
                            searchText = cat.name
                            onCategoryChange(cat.name, true)
                            expanded = false
                            focusManager.clearFocus()
                        }
                    )
                }
            }
        }

        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
        }
    } else {
        // Confirmed state
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Aina ya Huduma",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    category,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
            }
            IconButton(
                onClick = { onCategoryChange(category, false) },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "Badilisha",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun AvailabilityTimeFields(
    startTime: String,
    endTime: String,
    isStartConfirmed: Boolean,
    isEndConfirmed: Boolean,
    focusManager: FocusManager,
    onTimesChange: (String, String, Boolean, Boolean) -> Unit
) {
    val startFocusRequester = remember { FocusRequester() }

    // Auto-confirm default times
    LaunchedEffect(Unit) {
        if (!isStartConfirmed && !isEndConfirmed) {
            onTimesChange(startTime, endTime, true, true)
        }
    }

    if (!isStartConfirmed || !isEndConfirmed) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = startTime,
                onValueChange = { onTimesChange(it, endTime, false, isEndConfirmed) },
                label = { Text("Kuanzia") },
                modifier = Modifier.weight(1f).focusRequester(startFocusRequester),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (startTime.isNotBlank()) {
                            onTimesChange(startTime, endTime, true, isEndConfirmed)
                            focusManager.clearFocus()
                        }
                    }
                )
            )

            OutlinedTextField(
                value = endTime,
                onValueChange = { onTimesChange(startTime, it, isStartConfirmed, false) },
                label = { Text("Mpaka") },
                modifier = Modifier.weight(1f),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (endTime.isNotBlank()) {
                            onTimesChange(startTime, endTime, isStartConfirmed, true)
                            focusManager.clearFocus()
                        }
                    }
                )
            )
        }

        LaunchedEffect(Unit) {
            startFocusRequester.requestFocus()
        }
    } else {
        // Confirmed state
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Muda wa Kazi",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Kuanzia: $startTime Mpaka: $endTime",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
            }
            IconButton(
                onClick = { onTimesChange(startTime, endTime, false, false) },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "Badilisha",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ServiceItemsList(
    items: List<ServiceItem>,
    focusManager: FocusManager,
    offeringIndex: Int,
    onItemsChange: (List<ServiceItem>) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Mchanganuo wa Huduma",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        items.forEachIndexed { itemIndex, item ->
            key(offeringIndex, itemIndex) {
                ServiceItemField(
                    item = item,
                    itemIndex = itemIndex,
                    offeringIndex = offeringIndex,
                    focusManager = focusManager,
                    onItemChange = { updatedItem ->
                        onItemsChange(
                            items.mapIndexed { idx, it ->
                                if (idx == itemIndex) updatedItem else it
                            }
                        )
                    },
                    onDelete = {
                        onItemsChange(items.filterIndexed { idx, _ -> idx != itemIndex })
                    }
                )
            }
        }

        // Add new item button
        TextButton(
            onClick = { onItemsChange(items + ServiceItem()) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Ongeza Kipengele")
        }
    }
}

@Composable
private fun ServiceItemField(
    item: ServiceItem,
    itemIndex: Int,
    offeringIndex: Int,
    focusManager: FocusManager,
    onItemChange: (ServiceItem) -> Unit,
    onDelete: () -> Unit
) {
    val focusRequester = remember(offeringIndex, itemIndex) { FocusRequester() }

    if (!item.isConfirmed) {
        OutlinedTextField(
            value = item.text,
            onValueChange = { onItemChange(item.copy(text = it)) },
            label = { Text("Huduma, Bei") },
            placeholder = { Text("Kusafisha vyumba 3 tsh 50000") },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onFocusChanged { focusState ->
                    if (!focusState.isFocused && item.text.isNotBlank()) {
                        onItemChange(item.copy(isConfirmed = true))
                    }
                },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (item.text.isNotBlank()) {
                        onItemChange(item.copy(isConfirmed = true))
                        focusManager.clearFocus()
                    }
                }
            )
        )

        LaunchedEffect(item.text) {
            if (item.text.isEmpty()) {
                focusRequester.requestFocus()
            }
        }
    } else {
        ConfirmedServiceItem(
            text = item.text,
            onEdit = { onItemChange(item.copy(isConfirmed = false)) },
            onDelete = onDelete
        )
    }
}

@Composable
private fun ConfirmedServiceItem(
    text: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val (name, price) = parseServiceText(text)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    Icons.Default.ArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    name,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (price != null && price.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = 4.dp)
                ) {
                    Text(
                        "TSh ",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        formatPrice(price),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Badilisha",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Futa",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
    }
}

// Helper functions
private fun parseServiceText(text: String): Pair<String, String?> {
    val parts = when {
        text.contains(Regex("\\btsh\\b\\s*", RegexOption.IGNORE_CASE)) ->
            text.split(Regex("\\btsh\\b\\s*", RegexOption.IGNORE_CASE), limit = 2).map { it.trim() }
        text.contains(Regex("\\bsh\\b\\s*", RegexOption.IGNORE_CASE)) ->
            text.split(Regex("\\bsh\\b\\s*", RegexOption.IGNORE_CASE), limit = 2).map { it.trim() }
        text.contains(",") ->
            text.split(",", limit = 2).map { it.trim() }
        text.contains(Regex("\\s+\\d+")) ->
            text.split(Regex("(?=\\d)"), limit = 2).map { it.trim() }
        else -> listOf(text)
    }
    return Pair(parts.getOrNull(0) ?: text, parts.getOrNull(1)?.replace(Regex("[^0-9]"), ""))
}

private fun formatPrice(price: String): String {
    return try {
        val number = price.toLongOrNull() ?: return price
        when {
            number >= 1_000_000 -> String.format("%.1fM", number / 1_000_000.0).replace(".0M", "M")
            number >= 10_000 -> String.format("%.1fK", number / 1_000.0).replace(".0K", "K")
            else -> String.format("%,d", number)
        }
    } catch (e: Exception) {
        price
    }
}
