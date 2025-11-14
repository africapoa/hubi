package com.africapoa.hubi.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Enhanced searchable dropdown component with advanced features.
 * Switches between editable dropdown and confirmed InfoListItem display.
 *
 * @param T The type of items in the dropdown
 * @param value Current selected value (text representation)
 * @param isConfirmed Whether the field is in confirmed/display mode
 * @param items List of items to choose from
 * @param itemToString Function to convert item to display string
 * @param itemToDescription Optional function to convert item to description/subtitle
 * @param itemToIcon Optional function to provide icon for each item
 * @param itemFilter Function to filter items based on search text
 * @param label Field label (e.g., "Aina ya Huduma")
 * @param placeholder Placeholder text (e.g., "Andika au chagua...")
 * @param confirmedLabel Label shown in confirmed state (defaults to label)
 * @param focusManager FocusManager for keyboard handling
 * @param onValueChange Callback when value changes (value, isConfirmed)
 * @param recentSelections Optional list of recent selections to show at top
 * @param maxHeight Maximum height for dropdown menu
 * @param showSearchIcon Show search icon in text field
 * @param enableFuzzySearch Enable fuzzy matching for search
 * @param enableVoiceSearch Show voice search button
 * @param highlightMatches Highlight matching text in results
 * @param modifier Optional modifier
 */
@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun <T> SearchableDropdown(
    value: String,
    isConfirmed: Boolean,
    items: List<T>,
    itemToString: (T) -> String,
    itemToDescription: ((T) -> String)? = null,
    itemToIcon: ((T) -> @Composable () -> Unit)? = null,
    itemFilter: (T, String) -> Boolean = { item, query ->
        itemToString(item).contains(query, ignoreCase = true)
    },
    label: String,
    placeholder: String = "Andika au chagua...",
    confirmedLabel: String = label,
    focusManager: FocusManager,
    onValueChange: (String, Boolean) -> Unit,
    recentSelections: List<T> = emptyList(),
    maxHeight: androidx.compose.ui.unit.Dp = 320.dp,
    showSearchIcon: Boolean = true,
    enableFuzzySearch: Boolean = true,
    enableVoiceSearch: Boolean = false,
    highlightMatches: Boolean = true,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    var searchText by remember(value) { mutableStateOf(value) }
    val focusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()

    // Debounced search for performance
    val searchFlow = remember { MutableStateFlow("") }
    val debouncedSearch by searchFlow
        .debounce(300)
        .distinctUntilChanged()
        .collectAsState(initial = searchText)

    // Update search flow for debouncing
    LaunchedEffect(searchText) {
        searchFlow.value = searchText
    }

    // Fuzzy search implementation
    fun fuzzyMatch(text: String, query: String): Boolean {
        if (query.isEmpty()) return true
        var textIndex = 0
        var queryIndex = 0
        while (textIndex < text.length && queryIndex < query.length) {
            if (text[textIndex].equals(query[queryIndex], ignoreCase = true)) {
                queryIndex++
            }
            textIndex++
        }
        return queryIndex == query.length
    }

    if (!isConfirmed) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = searchText,
                onValueChange = {
                    searchText = it
                    expanded = true
                    onValueChange(it, false)
                },
                label = { Text(label) },
                placeholder = { Text(placeholder) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor()
                    .focusRequester(focusRequester),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (value.isNotBlank()) {
                            onValueChange(value, true)
                            expanded = false
                            focusManager.clearFocus()
                        }
                    }
                ),
                leadingIcon = if (showSearchIcon) {
                    { Icon(Icons.Default.Search, contentDescription = "Search", tint = Color(0xFF1565C0)) }
                } else null,
                trailingIcon = {
                    Row {
                        // Clear button when text is present
                        if (searchText.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    searchText = ""
                                    onValueChange("", false)
                                }
                            ) {
                                Icon(
                                    Icons.Default.Clear,
                                    contentDescription = "Clear",
                                    tint = Color.Gray,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        // Voice search button (if enabled)
                        if (enableVoiceSearch) {
                            IconButton(
                                onClick = { /* Voice search implementation */ }
                            ) {
                                Icon(
                                    Icons.Default.Mic,
                                    contentDescription = "Voice search",
                                    tint = Color(0xFF1565C0),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        // Dropdown indicator
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    }
                }
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .shadow(8.dp, RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.White, Color(0xFFF8F9FA))
                        ),
                        RoundedCornerShape(12.dp)
                    )
            ) {
                // Filter items based on search (with fuzzy matching if enabled)
                val filteredItems = items.filter { item ->
                    if (enableFuzzySearch) {
                        fuzzyMatch(itemToString(item), debouncedSearch)
                    } else {
                        itemFilter(item, debouncedSearch)
                    }
                }

                // Separate recent selections
                val recentFiltered = recentSelections.filter { recent ->
                    filteredItems.contains(recent)
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Recent selections section
                    if (recentFiltered.isNotEmpty() && searchText.isEmpty()) {
                        item {
                            Column {
                                Text(
                                    "Zilizotumika hivi karibuni",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Gray,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }

                        itemsIndexed(recentFiltered) { index, item ->
                            DropdownItemContent(
                                item = item,
                                itemToString = itemToString,
                                itemToDescription = itemToDescription,
                                itemToIcon = itemToIcon,
                                searchText = if (highlightMatches) searchText else "",
                                isRecent = true,
                                onClick = {
                                    searchText = itemToString(item)
                                    onValueChange(itemToString(item), true)
                                    expanded = false
                                    focusManager.clearFocus()
                                }
                            )

                            if (index < recentFiltered.size - 1) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                    thickness = 0.5.dp,
                                    color = Color(0xFFE0E0E0)
                                )
                            }
                        }

                        // Divider between recent and all items
                        if (filteredItems.size > recentFiltered.size) {
                            item {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    thickness = 1.dp,
                                    color = Color(0xFFBDBDBD)
                                )
                            }
                        }
                    }

                    // All items
                    val nonRecentItems = filteredItems.filter { !recentFiltered.contains(it) }

                    if (nonRecentItems.isNotEmpty()) {
                        itemsIndexed(nonRecentItems) { index, item ->
                            DropdownItemContent(
                                item = item,
                                itemToString = itemToString,
                                itemToDescription = itemToDescription,
                                itemToIcon = itemToIcon,
                                searchText = if (highlightMatches) searchText else "",
                                isRecent = false,
                                onClick = {
                                    searchText = itemToString(item)
                                    onValueChange(itemToString(item), true)
                                    expanded = false
                                    focusManager.clearFocus()
                                }
                            )

                            if (index < nonRecentItems.size - 1) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                    thickness = 0.5.dp,
                                    color = Color(0xFFE0E0E0)
                                )
                            }
                        }
                    }

                    // Empty state
                    if (filteredItems.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.SearchOff,
                                    contentDescription = null,
                                    tint = Color.Gray,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Hakuna matokeo",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.Gray
                                )
                                if (searchText.isNotEmpty()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Jaribu maneno mengine",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
        }
    } else {
        // Confirmed state - use InfoListItem
        InfoListItem(
            label = confirmedLabel,
            value = value,
            trailingActions = listOf(
                IconActions.Edit(onClick = { onValueChange(value, false) })
            )
        )
    }
}

/**
 * Enhanced dropdown item with icons, descriptions, and highlighted text
 */
@Composable
private fun <T> DropdownItemContent(
    item: T,
    itemToString: (T) -> String,
    itemToDescription: ((T) -> String)?,
    itemToIcon: ((T) -> @Composable () -> Unit)?,
    searchText: String,
    isRecent: Boolean,
    onClick: () -> Unit
) {
    val itemText = itemToString(item)
    val description = itemToDescription?.invoke(item)
    val icon = itemToIcon?.invoke(item)

    DropdownMenuItem(
        onClick = onClick,
        colors = MenuDefaults.itemColors(
            textColor = Color(0xFF1565C0)
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        leadingIcon = if (icon != null || isRecent) {
            {
                if (icon != null) {
                    icon()
                } else if (isRecent) {
                    Icon(
                        Icons.Default.History,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else null,
        text = {
            Column {
                // Main text with highlighting
                Text(
                    text = buildHighlightedText(itemText, searchText),
                    fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                    fontWeight = FontWeight.Normal
                )

                // Description/subtitle if provided
                if (description != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        description,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
            }
        }
    )
}

/**
 * Build annotated string with highlighted search matches
 */
@Composable
private fun buildHighlightedText(text: String, query: String): androidx.compose.ui.text.AnnotatedString {
    if (query.isEmpty()) {
        return buildAnnotatedString {
            withStyle(SpanStyle(color = Color(0xFF1565C0))) {
                append(text)
            }
        }
    }

    return buildAnnotatedString {
        var lastIndex = 0
        val lowerText = text.lowercase()
        val lowerQuery = query.lowercase()

        var index = lowerText.indexOf(lowerQuery, lastIndex)
        while (index != -1) {
            // Add text before match
            if (index > lastIndex) {
                withStyle(SpanStyle(color = Color(0xFF1565C0))) {
                    append(text.substring(lastIndex, index))
                }
            }

            // Add highlighted match
            withStyle(
                SpanStyle(
                    color = Color(0xFF1565C0),
                    fontWeight = FontWeight.Bold,
                    background = Color(0xFFE3F2FD)
                )
            ) {
                append(text.substring(index, index + query.length))
            }

            lastIndex = index + query.length
            index = lowerText.indexOf(lowerQuery, lastIndex)
        }

        // Add remaining text
        if (lastIndex < text.length) {
            withStyle(SpanStyle(color = Color(0xFF1565C0))) {
                append(text.substring(lastIndex))
            }
        }
    }
}

/**
 * Simplified version for String lists
 */
@Composable
fun SearchableDropdownString(
    value: String,
    isConfirmed: Boolean,
    items: List<String>,
    label: String,
    placeholder: String = "Andika au chagua...",
    confirmedLabel: String = label,
    focusManager: FocusManager,
    onValueChange: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    SearchableDropdown(
        value = value,
        isConfirmed = isConfirmed,
        items = items,
        itemToString = { it },
        label = label,
        placeholder = placeholder,
        confirmedLabel = confirmedLabel,
        focusManager = focusManager,
        onValueChange = onValueChange,
        modifier = modifier
    )
}

// ============================================================================
// ANDROID STUDIO PREVIEWS
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@androidx.compose.ui.tooling.preview.Preview(name = "Dropdown - Edit Mode", showBackground = true)
@Composable
private fun PreviewSearchableDropdownEdit() {
    MaterialTheme {
        androidx.compose.material3.Surface {
            val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
            var value by remember { mutableStateOf("ku") }
            var isConfirmed by remember { mutableStateOf(false) }

            val categories = listOf(
                "Kusafisha",
                "Ujenzi",
                "Umemea",
                "Upambaji",
                "Usafiri",
                "Upikaji"
            )

            SearchableDropdownString(
                value = value,
                isConfirmed = isConfirmed,
                items = categories,
                label = "Aina ya Huduma",
                placeholder = "Andika au chagua...",
                focusManager = focusManager,
                onValueChange = { newValue, confirmed ->
                    value = newValue
                    isConfirmed = confirmed
                },
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@androidx.compose.ui.tooling.preview.Preview(name = "Dropdown - Confirmed State", showBackground = true)
@Composable
private fun PreviewSearchableDropdownConfirmed() {
    MaterialTheme {
        androidx.compose.material3.Surface {
            val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
            var value by remember { mutableStateOf("Kusafisha Nyumba") }
            var isConfirmed by remember { mutableStateOf(true) }

            val categories = listOf(
                "Kusafisha Nyumba",
                "Ujenzi wa Nyumba",
                "Umemea Bustani",
                "Upambaji Nyumba",
                "Usafiri Mizigo",
                "Upikaji Chakula"
            )

            SearchableDropdownString(
                value = value,
                isConfirmed = isConfirmed,
                items = categories,
                label = "Aina ya Huduma",
                placeholder = "Andika au chagua...",
                focusManager = focusManager,
                onValueChange = { newValue, confirmed ->
                    value = newValue
                    isConfirmed = confirmed
                },
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
