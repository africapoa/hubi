package com.africapoa.hubi.ui.screens

import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter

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
    onPickImage: (itemIndex: Int) -> Unit = {},
    selectedServiceImages: Map<Pair<Int, Int>, android.net.Uri> = emptyMap(),
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
            SearchableDropdown(
                value = offering.category,
                isConfirmed = offering.isCategoryConfirmed,
                items = availableCategories,
                itemToString = { it.name },
                label = "Aina ya Huduma",
                placeholder = "Andika au chagua...",
                focusManager = focusManager,
                onValueChange = { newCategory, confirmed ->
                    val updated = offering.copy(category = newCategory, isCategoryConfirmed = confirmed)
                    // Auto-add first service item when category is confirmed
                    val withItem = if (confirmed && updated.items.isEmpty()) {
                        updated.copy(items = listOf(ServiceItem()))
                    } else {
                        updated
                    }
                    onOfferingChange(withItem)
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
                    },
                    onPickImage = onPickImage,
                    selectedServiceImages = selectedServiceImages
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

@Composable
private fun AvailabilityTimeFields(
    startTime: String,
    endTime: String,
    isStartConfirmed: Boolean,
    isEndConfirmed: Boolean,
    focusManager: FocusManager,
    onTimesChange: (String, String, Boolean, Boolean) -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val isConfirmed = isStartConfirmed && isEndConfirmed

    // Combined input text (for editing mode)
    var combinedInput by remember { mutableStateOf("") }

    // Auto-confirm default times on first load
    LaunchedEffect(Unit) {
        if (!isStartConfirmed && !isEndConfirmed) {
            onTimesChange(startTime, endTime, true, true)
        }
    }

    if (!isConfirmed) {
        val timeGuidance = remember(combinedInput) { getTimeInputGuidance(combinedInput) }

        OutlinedTextField(
            value = combinedInput,
            onValueChange = {
                combinedInput = it
                // Try to parse and update
                val parsed = parseTimeInput(it)
                if (parsed != null) {
                    onTimesChange(parsed.first, parsed.second, false, false)
                }
            },
            label = { Text("Muda wa Kazi") },
            placeholder = { Text("saa 7 mpaka 18") },
            supportingText = {
                Text(
                    text = timeGuidance,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (timeGuidance.startsWith("✓")) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    val parsed = parseTimeInput(combinedInput)
                    if (parsed != null) {
                        onTimesChange(parsed.first, parsed.second, true, true)
                        focusManager.clearFocus()
                    }
                }
            )
        )

        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
        }
    } else {
        // Confirmed state - custom layout with smaller labels
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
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
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Kuanzia:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            startTime,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Mpaka:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            endTime,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                IconButton(
                    onClick = {
                        combinedInput = "$startTime mpaka $endTime"
                        onTimesChange(startTime, endTime, false, false)
                    },
                    modifier = Modifier.size(36.dp)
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
}

@Composable
private fun ServiceItemsList(
    items: List<ServiceItem>,
    focusManager: FocusManager,
    offeringIndex: Int,
    onItemsChange: (List<ServiceItem>) -> Unit,
    onPickImage: (itemIndex: Int) -> Unit = {},
    selectedServiceImages: Map<Pair<Int, Int>, android.net.Uri> = emptyMap()
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Label matching style of "Aina ya Huduma" and "Muda wa Kazi"
        Text(
            "Mchanganuo wa Huduma",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp)
        )

        items.forEachIndexed { itemIndex, item ->
            key(offeringIndex, itemIndex) {
                ServiceItemField(
                    item = item,
                    itemIndex = itemIndex,
                    offeringIndex = offeringIndex,
                    focusManager = focusManager,
                    onItemChange = { updatedItem ->
                        Log.d("ServiceItemEdit", "[$offeringIndex-$itemIndex] onItemChange called with updatedItem.isConfirmed=${updatedItem.isConfirmed}, text='${updatedItem.text}'")
                        val newItems = items.mapIndexed { idx, it ->
                            if (idx == itemIndex) updatedItem else it
                        }
                        Log.d("ServiceItemEdit", "[$offeringIndex-$itemIndex] Calling onItemsChange with ${newItems.size} items, updated item at index $itemIndex has isConfirmed=${newItems[itemIndex].isConfirmed}")
                        onItemsChange(newItems)
                    },
                    onDelete = {
                        onItemsChange(items.filterIndexed { idx, _ -> idx != itemIndex })
                    },
                    onPickImage = onPickImage,
                    selectedServiceImages = selectedServiceImages
                )
            }
        }

        // Add new item button - outlined style
        OutlinedButton(
            onClick = { onItemsChange(items + ServiceItem()) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            Icon(
                Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "Ongeza Kipengele",
                style = MaterialTheme.typography.labelLarge
            )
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
    onDelete: () -> Unit,
    onPickImage: (itemIndex: Int) -> Unit = {},
    selectedServiceImages: Map<Pair<Int, Int>, android.net.Uri> = emptyMap()
) {
    val focusRequester = remember(offeringIndex, itemIndex) { FocusRequester() }
    // Use local state for confirmed status to ensure recomposition works
    // Key by item.isConfirmed so state syncs when parent updates
    var isConfirmed by remember(offeringIndex, itemIndex, item.isConfirmed) { mutableStateOf(item.isConfirmed) }
    // Track if we just switched to edit mode to request focus
    var justSwitchedToEdit by remember { mutableStateOf(false) }

    // Request focus when switching from confirmed to edit mode
    LaunchedEffect(isConfirmed) {
        Log.d("ServiceItemEdit", "[$offeringIndex-$itemIndex] LaunchedEffect: isConfirmed=$isConfirmed, text='${item.text}', justSwitchedToEdit=$justSwitchedToEdit")
        if (!isConfirmed && item.text.isNotBlank()) {
            justSwitchedToEdit = true
            Log.d("ServiceItemEdit", "[$offeringIndex-$itemIndex] Requesting focus after switching to edit mode")
            focusRequester.requestFocus()
        }
    }

    if (!isConfirmed) {
        val inputGuidance = remember(item.text) { getInputGuidance(item.text) }

        OutlinedTextField(
            value = item.text,
            onValueChange = { onItemChange(item.copy(text = it)) },
            label = { Text("Huduma") },
            placeholder = { Text("Kusafisha") },
            supportingText = {
                Text(
                    text = inputGuidance,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (inputGuidance.startsWith("✓")) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onFocusChanged { focusState ->
                    if (!focusState.isFocused && item.text.isNotBlank() && !justSwitchedToEdit) {
                        isConfirmed = true
                        onItemChange(item.copy(isConfirmed = true))
                    }
                    if (focusState.isFocused) {
                        justSwitchedToEdit = false  // Reset flag once focused
                    }
                },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (item.text.isNotBlank()) {
                        isConfirmed = true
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
        val imageUri = selectedServiceImages[Pair(offeringIndex, itemIndex)]
        ConfirmedServiceItem(
            text = item.text,
            imageUri = imageUri,
            onEdit = {
                Log.d("ServiceItemEdit", "[$offeringIndex-$itemIndex] Edit button clicked! Current state: isConfirmed=$isConfirmed, item.isConfirmed=${item.isConfirmed}")
                justSwitchedToEdit = true  // Set BEFORE changing isConfirmed
                isConfirmed = false
                Log.d("ServiceItemEdit", "[$offeringIndex-$itemIndex] Set local isConfirmed to false, justSwitchedToEdit=true")
                onItemChange(item.copy(isConfirmed = false))
                Log.d("ServiceItemEdit", "[$offeringIndex-$itemIndex] Called onItemChange with isConfirmed=false")
            },
            onDelete = onDelete,
            onAddImage = { onPickImage(itemIndex) }
        )
    }
}

@Composable
private fun ConfirmedServiceItem(
    text: String,
    images: List<ServiceImage> = emptyList(),
    imageUri: android.net.Uri? = null,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddImage: () -> Unit = {},
    onDeleteImage: (ServiceImage) -> Unit = {}
) {
    val parsed = parseServiceText(text)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Bullet arrow on the left
            Icon(
                Icons.Default.ArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(18.dp)
            )

            Spacer(Modifier.width(8.dp))

            // Service name and duration
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Service name
                Text(
                    parsed.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Duration - subtle text
                if (parsed.duration != null) {
                    Text(
                        parsed.duration,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }

            // Price and actions
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Price - smaller, black, thin
                if (parsed.price != null && parsed.price.isNotBlank()) {
                    Text(
                        "TSh ${formatPrice(parsed.price)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Normal,
                        color = Color.Black
                    )
                }

                // Edit and delete buttons
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Badilisha",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Futa",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // Image gallery section (only show if images exist, imageUri exists, or allow adding)
        if (images.isNotEmpty() || imageUri != null || true) {
            Spacer(modifier = Modifier.height(8.dp))

            ServiceImageGallery(
                images = images,
                imageUri = imageUri,
                onAddImage = onAddImage,
                onDeleteImage = onDeleteImage
            )
        }

        // Faint separator divider
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
    }
}

// Helper functions
private fun getInputGuidance(text: String): String {
    if (text.isEmpty()) {
        return "Andika jina la huduma (mfano: kusafisha)"
    }

    // Check for duration patterns:
    // - Numeric: masaa 2, saa 12, dakika 30, wiki 1, siku 5, miezi 3
    // - Abbreviations: dk (dakika), wk (wiki), sk (siku)
    // - Time periods: kucha, mchana, asubuhi, kutwa, usiku
    val hasDuration = text.contains(Regex(
        "\\b(masaa|saa|dakika|dk|wiki|wk|siku|sk|miezi|mwezi)\\s*\\d+|\\d+\\s*(masaa|saa|dakika|dk|wiki|wk|siku|sk|miezi|mwezi)|\\b(kucha|mchana|asubuhi|kutwa|usiku)\\b",
        RegexOption.IGNORE_CASE
    ))

    // Check for price (numbers, possibly with comma separators)
    val hasPrice = text.contains(Regex("\\b\\d{3,}\\b"))

    return when {
        // Has everything
        hasDuration && hasPrice -> "✓ Kamili - bonyeza Done"

        // Has duration but no price
        hasDuration -> "Ongeza bei (mfano: 50000)"

        // Has price but no duration (unusual order, but guide them to add duration)
        hasPrice && !hasDuration -> "Ongeza muda (mfano: masaa 2)"

        // Only has service name
        text.length > 2 -> "Ongeza muda (mfano: masaa 2, dakika 30)"

        // Still typing service name
        else -> "Andika jina la huduma"
    }
}

private fun getTimeInputGuidance(text: String): String {
    if (text.isEmpty()) {
        return "Andika muda wa kazi (mfano: saa 7 mpaka 18)"
    }

    val parsed = parseTimeInput(text)
    return if (parsed != null) {
        "✓ Kamili: ${parsed.first} - ${parsed.second}"
    } else {
        "Andika muda (mfano: saa 7 mpaka 6, au 07:00 mpaka 18:00)"
    }
}

private fun parseTimeInput(text: String): Pair<String, String>? {
    // Match patterns like "saa 2 mapaka saa 5", "7 mapaka 18", "07:00 mpaka 18:00"
    // Check more specific patterns first (with colons) before generic number patterns

    // Pattern 3: "HH:MM mapaka HH:MM" or "HH:MM mpaka HH:MM" (time format)
    val pattern3 = Regex("(\\d{1,2}:\\d{2})\\s*(?:mapaka|mpaka)\\s*(\\d{1,2}:\\d{2})", RegexOption.IGNORE_CASE)
    pattern3.find(text)?.let {
        return Pair(it.groupValues[1], it.groupValues[2])
    }

    // Pattern 1: "saa X mapaka saa Y" or "saa X mpaka saa Y"
    val pattern1 = Regex("saa\\s*(\\d+)\\s*(?:mapaka|mpaka)\\s*(?:saa\\s*)?(\\d+)", RegexOption.IGNORE_CASE)
    pattern1.find(text)?.let {
        val start = it.groupValues[1].padStart(2, '0') + ":00"
        val end = it.groupValues[2].padStart(2, '0') + ":00"
        return Pair(start, end)
    }

    // Pattern 2: "X mapaka Y" or "X mpaka Y" (just numbers, no colons)
    // Only match if there are no colons in the text to avoid matching parts of HH:MM format
    if (!text.contains(":")) {
        val pattern2 = Regex("(\\d+)\\s*(?:mapaka|mpaka)\\s*(\\d+)", RegexOption.IGNORE_CASE)
        pattern2.find(text)?.let {
            val start = it.groupValues[1].padStart(2, '0') + ":00"
            val end = it.groupValues[2].padStart(2, '0') + ":00"
            return Pair(start, end)
        }
    }

    return null
}

private data class ParsedService(
    val name: String,
    val duration: String? = null,
    val price: String? = null
)

private fun parseServiceText(text: String): ParsedService {
    // Extract duration:
    // - Numeric: masaa 2, saa 12, dakika 30, wiki 1, siku 5, miezi 3
    // - Abbreviations: dk 30 (dakika), wk 2 (wiki), sk 5 (siku)
    // - Time periods: kucha, mchana, asubuhi, kutwa, usiku
    val durationRegex = Regex(
        "(\\d+)\\s*(masaa|saa|dakika|dk|wiki|wk|siku|sk|miezi|mwezi)|(masaa|saa|dakika|dk|wiki|wk|siku|sk|miezi|mwezi)\\s*(\\d+)|\\b(kucha|mchana|asubuhi|kutwa|usiku)\\b",
        RegexOption.IGNORE_CASE
    )
    val durationMatch = durationRegex.find(text)
    val duration = durationMatch?.value

    // Extract price:
    // - With currency prefix: sh 20, tsh 50000
    // - Plain numbers: 3+ digits to avoid matching duration numbers
    val priceWithCurrency = Regex("\\b(tsh|sh)\\s*(\\d+)", RegexOption.IGNORE_CASE).find(text)
    val priceStandalone = Regex("\\b(\\d{3,})\\b").find(text)

    val price = when {
        priceWithCurrency != null -> priceWithCurrency.groupValues[2] // Extract just the number
        priceStandalone != null -> priceStandalone.value
        else -> null
    }

    // Extract service name (everything else, cleaned up)
    var name = text
    if (duration != null) {
        name = name.replace(duration, "")
    }
    if (price != null) {
        name = name.replace(price, "")
    }
    // Clean up commas, "tsh", "sh", extra spaces
    name = name.replace(Regex("\\b(tsh|sh)\\b", RegexOption.IGNORE_CASE), "")
        .replace(",", "")
        .trim()
        .replace(Regex("\\s+"), " ")

    return ParsedService(
        name = if (name.isNotBlank()) name else text,
        duration = duration,
        price = price
    )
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

/**
 * Image gallery component for service offerings
 * Shows uploaded images with add/delete capabilities
 */
@Composable
private fun ServiceImageGallery(
    images: List<ServiceImage>,
    imageUri: android.net.Uri? = null,
    onAddImage: () -> Unit,
    onDeleteImage: (ServiceImage) -> Unit
) {
    val totalImages = images.size + (if (imageUri != null) 1 else 0)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Picha za Huduma ($totalImages)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            // Selected image URI (pending upload)
            imageUri?.let { uri ->
                item {
                    LocalImageThumbnail(
                        imageUri = uri,
                        onDelete = { /* TODO: Clear selected image */ }
                    )
                }
            }

            // Existing uploaded images
            items(images) { image ->
                ServiceImageThumbnail(
                    image = image,
                    onDelete = { onDeleteImage(image) }
                )
            }

            // Add image button
            item {
                AddImageButton(onClick = onAddImage)
            }
        }
    }
}

/**
 * Thumbnail for a single service image with delete button
 */
@Composable
private fun ServiceImageThumbnail(
    image: ServiceImage,
    onDelete: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(80.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(8.dp)
            )
    ) {
        // Image
        Image(
            painter = rememberAsyncImagePainter(
                model = com.africapoa.hubi.BuildConfig.API_URL + image.url
            ),
            contentDescription = image.caption,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Primary badge
        if (image.isPrimary) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp),
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = "Kuu",
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }

        // Delete button
        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(24.dp)
                .padding(2.dp)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Futa",
                    tint = Color.White,
                    modifier = Modifier
                        .padding(4.dp)
                        .size(12.dp)
                )
            }
        }
    }
}

/**
 * Thumbnail for a local image URI (not yet uploaded)
 */
@Composable
private fun LocalImageThumbnail(
    imageUri: android.net.Uri,
    onDelete: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(80.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(
                width = 2.dp,
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(8.dp)
            )
    ) {
        // Image
        Image(
            painter = rememberAsyncImagePainter(model = imageUri),
            contentDescription = "Selected image",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // "Pending" badge
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(4.dp),
            color = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(4.dp)
        ) {
            Text(
                text = "Mpya",
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White
            )
        }

        // Delete button
        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(24.dp)
                .padding(2.dp)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Futa",
                    tint = Color.White,
                    modifier = Modifier
                        .padding(4.dp)
                        .size(12.dp)
                )
            }
        }
    }
}

/**
 * Add image button - dashed border placeholder
 */
@Composable
private fun AddImageButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(80.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                Icons.Default.Add,
                contentDescription = "Ongeza picha",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = "Picha",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
