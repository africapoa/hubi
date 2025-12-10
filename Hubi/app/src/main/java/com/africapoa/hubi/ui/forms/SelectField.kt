package com.africapoa.hubi.ui.forms

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.ui.design.HubiCard
import com.africapoa.hubi.ui.design.HubiRadius
import com.africapoa.hubi.ui.design.HubiSpacing

/**
 * Option for selection fields.
 */
data class SelectOption<T>(
    val value: T,
    val label: String,
    val description: String? = null,
    val icon: ImageVector? = null
)

/**
 * Dropdown select field using ExposedDropdownMenu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> DropdownSelectField(
    value: T?,
    options: List<SelectOption<T>>,
    onValueChange: (T) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = "Chagua..."
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedOption = options.find { it.value == value }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled) expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedOption?.label ?: "",
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            shape = RoundedCornerShape(HubiRadius.sm),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (option.icon != null) {
                                Icon(
                                    option.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(HubiSpacing.sm))
                            }
                            Column {
                                Text(option.label)
                                if (option.description != null) {
                                    Text(
                                        option.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    },
                    onClick = {
                        onValueChange(option.value)
                        expanded = false
                    },
                    trailingIcon = if (option.value == value) {
                        { Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary) }
                    } else null
                )
            }
        }
    }
}

/**
 * Radio button group for single selection.
 */
@Composable
fun <T> RadioSelectField(
    value: T?,
    options: List<SelectOption<T>>,
    onValueChange: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showDividers: Boolean = true
) {
    HubiCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(HubiSpacing.lg)) {
            options.forEachIndexed { index, option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = enabled) { onValueChange(option.value) }
                        .padding(vertical = HubiSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = option.value == value,
                        onClick = { onValueChange(option.value) },
                        enabled = enabled
                    )
                    Spacer(Modifier.width(HubiSpacing.sm))
                    if (option.icon != null) {
                        Icon(
                            option.icon,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = if (option.value == value)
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
                }
                if (showDividers && index < options.lastIndex) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = HubiSpacing.xs))
                }
            }
        }
    }
}

/**
 * Segment/chip selector for small option sets.
 */
@Composable
fun <T> SegmentedSelectField(
    value: T?,
    options: List<SelectOption<T>>,
    onValueChange: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HubiSpacing.sm)
    ) {
        options.forEach { option ->
            val isSelected = option.value == value
            FilterChip(
                selected = isSelected,
                onClick = { if (enabled) onValueChange(option.value) },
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
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}
