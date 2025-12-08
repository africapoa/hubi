package com.africapoa.hubi.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Reusable search bar component with consistent styling.
 *
 * @param value Current search query
 * @param onValueChange Callback when query changes
 * @param placeholder Placeholder text
 * @param onSearch Optional callback for search action (IME done)
 * @param onClear Optional custom clear action (defaults to setting value to "")
 * @param trailingIcon Optional additional trailing icon (shown before clear button)
 * @param variant Style variant: Filled (surface bg), Outlined, or Transparent
 * @param cornerRadius Corner radius for the search bar
 * @param modifier Modifier for the text field
 */
@Composable
fun SearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSearch: (() -> Unit)? = null,
    onClear: (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    variant: SearchBarVariant = SearchBarVariant.Filled,
    cornerRadius: Dp = 12.dp,
    enabled: Boolean = true
) {
    val colors = when (variant) {
        SearchBarVariant.Filled -> TextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedIndicatorColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent
        )
        SearchBarVariant.Outlined -> OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedBorderColor = MaterialTheme.colorScheme.primary
        )
        SearchBarVariant.Transparent -> TextFieldDefaults.colors(
            unfocusedContainerColor = Color.Transparent,
            focusedContainerColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent
        )
    }

    val shape = RoundedCornerShape(cornerRadius)

    if (variant == SearchBarVariant.Outlined) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, style = MaterialTheme.typography.bodyMedium) },
            leadingIcon = {
                Icon(
                    Icons.Default.Search,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    trailingIcon?.invoke()
                    if (value.isNotEmpty()) {
                        IconButton(onClick = { onClear?.invoke() ?: onValueChange("") }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Futa",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            },
            modifier = modifier.fillMaxWidth(),
            singleLine = true,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
            colors = colors,
            shape = shape,
            textStyle = MaterialTheme.typography.bodyMedium
        )
    } else {
        TextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, style = MaterialTheme.typography.bodyMedium) },
            leadingIcon = {
                Icon(
                    Icons.Default.Search,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    trailingIcon?.invoke()
                    if (value.isNotEmpty()) {
                        IconButton(onClick = { onClear?.invoke() ?: onValueChange("") }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Futa",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            },
            modifier = modifier.fillMaxWidth(),
            singleLine = true,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
            colors = colors,
            shape = shape,
            textStyle = MaterialTheme.typography.bodyMedium
        )
    }
}

/**
 * Style variants for SearchBar
 */
enum class SearchBarVariant {
    /** Surface background, no border */
    Filled,
    /** Surface background with border */
    Outlined,
    /** Transparent background, no border (for use in cards) */
    Transparent
}

/**
 * SearchBar wrapped in a Card with elevation.
 * Use this variant for floating search bars (like in MapScreen).
 */
@Composable
fun SearchBarCard(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSearch: (() -> Unit)? = null,
    onClear: (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    elevation: Dp = 4.dp,
    cornerRadius: Dp = 28.dp
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        SearchBar(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder,
            onSearch = onSearch,
            onClear = onClear,
            trailingIcon = trailingIcon,
            variant = SearchBarVariant.Transparent,
            cornerRadius = cornerRadius
        )
    }
}
