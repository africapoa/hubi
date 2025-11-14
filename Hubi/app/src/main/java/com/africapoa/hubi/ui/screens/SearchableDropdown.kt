package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction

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
                onDismissRequest = { expanded = false }
            ) {
                items.filter { itemFilter(it, searchText) }.forEach { item ->
                    val itemText = itemToString(item)
                    DropdownMenuItem(
                        text = { Text(itemText) },
                        onClick = {
                            searchText = itemText
                            onValueChange(itemText, true)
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
