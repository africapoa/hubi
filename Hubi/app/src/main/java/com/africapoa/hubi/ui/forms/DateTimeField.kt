package com.africapoa.hubi.ui.forms

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.africapoa.hubi.ui.design.HubiRadius
import java.text.SimpleDateFormat
import java.util.*

/**
 * Date picker field with calendar dialog.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = "yyyy-MM-dd",
    dateFormat: String = "yyyy-MM-dd"
) {
    var showPicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    OutlinedTextField(
        value = value,
        onValueChange = {},
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        enabled = enabled,
        readOnly = true,
        trailingIcon = {
            IconButton(onClick = { if (enabled) showPicker = true }) {
                Icon(Icons.Default.CalendarToday, contentDescription = "Chagua tarehe")
            }
        },
        shape = RoundedCornerShape(HubiRadius.sm),
        modifier = modifier.fillMaxWidth()
    )

    if (showPicker) {
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val formatter = SimpleDateFormat(dateFormat, Locale.getDefault())
                        onValueChange(formatter.format(Date(millis)))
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

/**
 * Time picker field with clock dialog.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = "HH:mm",
    is24Hour: Boolean = true
) {
    var showPicker by remember { mutableStateOf(false) }
    val timePickerState = rememberTimePickerState(is24Hour = is24Hour)

    OutlinedTextField(
        value = value,
        onValueChange = {},
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        enabled = enabled,
        readOnly = true,
        trailingIcon = {
            IconButton(onClick = { if (enabled) showPicker = true }) {
                Icon(Icons.Default.Schedule, contentDescription = "Chagua muda")
            }
        },
        shape = RoundedCornerShape(HubiRadius.sm),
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

/**
 * Combined date and time field.
 */
@Composable
fun DateTimeField(
    dateValue: String,
    timeValue: String,
    onDateChange: (String) -> Unit,
    onTimeChange: (String) -> Unit,
    dateLabel: String = "Tarehe",
    timeLabel: String = "Muda",
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(com.africapoa.hubi.ui.design.HubiSpacing.md)
    ) {
        DateField(
            value = dateValue,
            onValueChange = onDateChange,
            label = dateLabel,
            enabled = enabled,
            modifier = Modifier.weight(1f)
        )
        TimeField(
            value = timeValue,
            onValueChange = onTimeChange,
            label = timeLabel,
            enabled = enabled,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Time range field (start and end time).
 */
@Composable
fun TimeRangeField(
    startTime: String,
    endTime: String,
    onStartTimeChange: (String) -> Unit,
    onEndTimeChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    startLabel: String = "Kuanzia",
    endLabel: String = "Mpaka",
    enabled: Boolean = true
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(com.africapoa.hubi.ui.design.HubiSpacing.md)
    ) {
        TimeField(
            value = startTime,
            onValueChange = onStartTimeChange,
            label = startLabel,
            enabled = enabled,
            modifier = Modifier.weight(1f)
        )
        TimeField(
            value = endTime,
            onValueChange = onEndTimeChange,
            label = endLabel,
            enabled = enabled,
            modifier = Modifier.weight(1f)
        )
    }
}
