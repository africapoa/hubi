package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

/**
 * Reusable searchable dropdown component.
 * Switches between editable dropdown and confirmed InfoListItem display.
 *
 * @param T The type of items in the dropdown
 * @param value Current selected value (text representation)
 * @param isConfirmed Whether the field is in confirmed/display mode
 * @param items List of items to choose from
 * @param itemToString Function to convert item to display string
 * @param itemFilter Function to filter items based on search text
 * @param label Field label (e.g., "Aina ya Huduma")
 * @param placeholder Placeholder text (e.g., "Andika au chagua...")
 * @param confirmedLabel Label shown in confirmed state (defaults to label)
 * @param focusManager FocusManager for keyboard handling
 * @param onValueChange Callback when value changes (value, isConfirmed)
 * @param modifier Optional modifier
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SearchableDropdown(
    value: String,
    isConfirmed: Boolean,
    items: List<T>,
    itemToString: (T) -> String,
    itemFilter: (T, String) -> Boolean = { item, query ->
        itemToString(item).contains(query, ignoreCase = true)
    },
    label: String,
    placeholder: String = "Andika au chagua...",
    confirmedLabel: String = label,
    focusManager: FocusManager,
    onValueChange: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    var searchText by remember(value) { mutableStateOf(value) }
    val focusRequester = remember { FocusRequester() }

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
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(8.dp, RoundedCornerShape(12.dp))
                    .background(Color.White, RoundedCornerShape(12.dp))
            ) {
                val filteredItems = items.filter { itemFilter(it, searchText) }
                filteredItems.forEachIndexed { index, item ->
                    val itemText = itemToString(item)
                    DropdownMenuItem(
                        text = {
                            Text(
                                itemText,
                                fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                                color = Color(0xFF1565C0),  // Deep blue
                                fontWeight = FontWeight.Normal
                            )
                        },
                        onClick = {
                            searchText = itemText
                            onValueChange(itemText, true)
                            expanded = false
                            focusManager.clearFocus()
                        },
                        colors = MenuDefaults.itemColors(
                            textColor = Color(0xFF1565C0)
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                    )

                    // Add divider between items (not after the last one)
                    if (index < filteredItems.size - 1) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            thickness = 0.5.dp,
                            color = Color(0xFFE0E0E0)
                        )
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
