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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.*

/**
 * Reusable form components for consistent UI across the app.
 * All components follow Material Design 3 guidelines.
 */

// ============================================================================
// CONFIRMABLE FIELDS (Edit/Display Toggle)
// ============================================================================

/**
 * Text field that toggles between edit and display modes.
 * Matches the original ProviderRegistrationScreen styling exactly.
 */
@Composable
fun ConfirmableTextField(
    value: String,
    onValueChange: (String) -> Unit,
    isConfirmed: Boolean,
    onConfirmedChange: (Boolean) -> Unit,
    label: String,
    placeholder: String? = null,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    modifier: Modifier = Modifier
) {
    if (!isConfirmed) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = placeholder?.let { { Text(it) } },
            modifier = modifier.fillMaxWidth(),
            singleLine = singleLine,
            maxLines = if (singleLine) 1 else maxLines,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (value.isNotBlank()) {
                        onConfirmedChange(true)
                    }
                }
            )
        )
    } else {
        // Display mode - matches original styling
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    value,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
            }
            IconButton(
                onClick = { onConfirmedChange(false) },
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

// ============================================================================
// DATE & TIME PICKERS
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    OutlinedTextField(
        value = value,
        onValueChange = {},
        label = { Text(label) },
        enabled = enabled,
        readOnly = true,
        trailingIcon = {
            IconButton(onClick = { if (enabled) showPicker = true }) {
                Icon(Icons.Default.CalendarToday, contentDescription = "Chagua tarehe")
            }
        },
        modifier = modifier.fillMaxWidth()
    )

    if (showPicker) {
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                        onValueChange(dateFormat.format(Date(millis)))
                    }
                    showPicker = false
                }) {
                    Text("Sawa")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Sitisha")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }
    val timePickerState = rememberTimePickerState()

    OutlinedTextField(
        value = value,
        onValueChange = {},
        label = { Text(label) },
        enabled = enabled,
        readOnly = true,
        trailingIcon = {
            IconButton(onClick = { if (enabled) showPicker = true }) {
                Icon(Icons.Default.Schedule, contentDescription = "Chagua muda")
            }
        },
        modifier = modifier.fillMaxWidth()
    )

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val hour = String.format("%02d", timePickerState.hour)
                    val minute = String.format("%02d", timePickerState.minute)
                    onValueChange("$hour:$minute")
                    showPicker = false
                }) {
                    Text("Sawa")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Sitisha")
                }
            },
            text = {
                TimePicker(state = timePickerState)
            }
        )
    }
}

// ============================================================================
// BUTTON GROUPS
// ============================================================================

data class ButtonAction(
    val label: String,
    val icon: ImageVector? = null,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val colors: ButtonColors? = null
)

@Composable
fun ActionButtonRow(
    primaryAction: ButtonAction,
    secondaryAction: ButtonAction? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = primaryAction.onClick,
            enabled = primaryAction.enabled,
            colors = primaryAction.colors ?: ButtonDefaults.buttonColors(),
            modifier = Modifier.weight(1f)
        ) {
            primaryAction.icon?.let { icon ->
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(primaryAction.label)
        }

        secondaryAction?.let { action ->
            OutlinedButton(
                onClick = action.onClick,
                enabled = action.enabled,
                modifier = Modifier.weight(1f)
            ) {
                action.icon?.let { icon ->
                    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(action.label)
            }
        }
    }
}

// ============================================================================
// DIALOGS
// ============================================================================

@Composable
fun ConfirmationDialog(
    icon: ImageVector,
    title: String,
    message: String,
    confirmLabel: String = "Sawa",
    onDismiss: () -> Unit,
    additionalContent: (@Composable () -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
        },
        title = { Text(title) },
        text = {
            Column {
                Text(message)
                additionalContent?.let {
                    Spacer(modifier = Modifier.height(16.dp))
                    it()
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(confirmLabel)
            }
        }
    )
}

// ============================================================================
// LIST ITEMS
// ============================================================================

@Composable
fun DetailItem(
    icon: ImageVector,
    text: String,
    iconTint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
fun SubServiceListItem(
    subService: ProviderSubService,
    showCheckbox: Boolean = false,
    checked: Boolean = false,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showCheckbox && onCheckedChange != null) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = onCheckedChange
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subService.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    subService.duration?.takeIf { it.isNotBlank() }?.let { duration ->
                        Text(
                            text = duration,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (!subService.availableFrom.isNullOrBlank() && !subService.availableTo.isNullOrBlank()) {
                        Text("•", color = MaterialTheme.colorScheme.outline)
                        Text(
                            text = "${subService.availableFrom} - ${subService.availableTo}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = subService.price,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
