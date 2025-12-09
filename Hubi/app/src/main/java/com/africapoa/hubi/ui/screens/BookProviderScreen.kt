package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.africapoa.hubi.ui.components.BookingProviderCard
import com.africapoa.hubi.ui.components.ServiceModelSelector
import com.africapoa.hubi.ui.components.PaymentMethodSelector
import com.africapoa.hubi.ui.components.PlatformFeeSummary
import com.africapoa.hubi.ui.components.BookingConfirmationDialog
import com.africapoa.hubi.data.booking.BookingConfirmation
import com.africapoa.hubi.data.booking.BookingRepository
import com.africapoa.hubi.data.booking.CreateBookingRequest
import com.africapoa.hubi.data.booking.SelectedServiceItem
import com.africapoa.hubi.data.booking.buildScheduledAt
import com.africapoa.hubi.data.booking.calculatePlatformFee
import com.africapoa.hubi.ui.theme.bookingGradient
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookProviderScreen(
    provider: ServiceProvider,
    onBack: () -> Unit,
    onBookingComplete: (ServiceProvider, BookingConfirmation) -> Unit,
    onViewMap: ((ServiceProvider) -> Unit)? = null,
    userName: String = "",
    userPhone: String = ""
) {
    val isDarkTheme = isSystemInDarkTheme()

    // Calculate default date/time: current time + travel time + 5 minutes
    val defaultDateTime = remember {
        val calendar = java.util.Calendar.getInstance()
        calendar.add(java.util.Calendar.MINUTE, provider.travelTimeMinutes + 5)
        val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        val timeFormat = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
        Pair(
            dateFormat.format(calendar.time),
            timeFormat.format(calendar.time)
        )
    }

    var description by rememberSaveable { mutableStateOf("") }
    var dateInput by rememberSaveable { mutableStateOf(defaultDateTime.first) }
    var timeInput by rememberSaveable { mutableStateOf(defaultDateTime.second) }
    var contactName by rememberSaveable { mutableStateOf(userName) }
    var contactPhone by rememberSaveable {
        mutableStateOf(userPhone.ifBlank { provider.phoneNumber.orEmpty() })
    }
    var priceExpectation by rememberSaveable {
        mutableStateOf("")
    }
    var selectedServices by remember {
        mutableStateOf(provider.subServices.mapIndexed { index, _ -> index to false }.toMap())
    }
    var paymentMethod by rememberSaveable { mutableStateOf("cash") }  // "cash" or "mobile_money"
    // Service model: home_visit (provider comes to customer) or at_location (customer goes to provider)
    // Default based on what provider supports
    var serviceModel by rememberSaveable {
        mutableStateOf(
            when {
                provider.acceptsHomeVisits -> "home_visit"
                provider.acceptsAtLocation -> "at_location"
                else -> "home_visit"  // fallback
            }
        )
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var confirmation by remember { mutableStateOf<BookingConfirmation?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()
    val timePickerState = rememberTimePickerState()

    val coroutineScope = rememberCoroutineScope()

    // Calculate total price from selected services
    LaunchedEffect(selectedServices) {
        val selectedServicesList = provider.subServices
            .filterIndexed { index, _ -> selectedServices[index] == true }

        if (selectedServicesList.isNotEmpty()) {
            val totalPrice = selectedServicesList
                .mapNotNull { service ->
                    // Extract numeric value from price string (e.g., "TSh 50,000" -> 50000)
                    service.price.replace(Regex("[^0-9]"), "").toIntOrNull()
                }
                .sum()

            if (totalPrice > 0) {
                priceExpectation = "TSh ${String.format("%,d", totalPrice)}"
            }
        }
    }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bookingGradient(isDarkTheme))
                    .statusBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Rudi",
                                    tint = Color.White
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Omba huduma",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // View on Map button
                        if (onViewMap != null) {
                            OutlinedButton(
                                onClick = { onViewMap(provider) },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color.White
                                ),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Place,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Ramani",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            // Provider Card
            BookingProviderCard(provider = provider)

            // Services Checklist Section
            if (provider.subServices.isNotEmpty()) {
                Text(
                    "Chagua huduma unazotaka",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        provider.subServices.forEachIndexed { index, subService ->
                            // Build value text with price, duration, and availability
                            val valueText = buildString {
                                append(subService.price)
                                if (!subService.duration.isNullOrBlank()) {
                                    append(" • ${subService.duration}")
                                }
                                if (!subService.availableFrom.isNullOrBlank() && !subService.availableTo.isNullOrBlank()) {
                                    append("\nUpatikanaji: ${subService.availableFrom} - ${subService.availableTo}")
                                }
                            }

                            InfoListItem(
                                showCheckbox = true,
                                checked = selectedServices[index] ?: false,
                                onCheckedChange = { checked ->
                                    selectedServices = selectedServices.toMutableMap().apply {
                                        this[index] = checked
                                    }
                                },
                                label = subService.name,
                                value = valueText,
                                labelStyle = MaterialTheme.typography.bodyMedium,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                valueStyle = MaterialTheme.typography.bodySmall,
                                valueFontWeight = FontWeight.Medium,
                                valueColor = MaterialTheme.colorScheme.primary,
                                enabled = confirmation == null,
                                onClick = if (confirmation == null) {
                                    {
                                        selectedServices = selectedServices.toMutableMap().apply {
                                            this[index] = !(this[index] ?: false)
                                        }
                                    }
                                } else null,
                                contentPadding = PaddingValues(vertical = 8.dp)
                            )

                            if (index < provider.subServices.size - 1) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            }
                        }

                        // Selected services summary
                        val selectedCount = selectedServices.values.count { it }
                        if (selectedCount > 0) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Huduma zilizochaguliwa:",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "$selectedCount",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Form Section 1: Service Details
            Text(
                "Maelezo ya huduma",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Eleza ombi lako") },
                placeholder = { Text("mf. Safisha kwa undani nyumba ya vyumba 2") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                enabled = confirmation == null,
                shape = RoundedCornerShape(12.dp)
            )

            // Form Section 2: Date & Time
            Text(
                "Tarehe na muda",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = dateInput,
                    onValueChange = {},
                    label = { Text("Tarehe") },
                    placeholder = { Text("Chagua tarehe") },
                    leadingIcon = {
                        Icon(Icons.Default.CalendarToday, contentDescription = null)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = confirmation == null) {
                            showDatePicker = true
                        },
                    enabled = false,
                    readOnly = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                OutlinedTextField(
                    value = timeInput,
                    onValueChange = {},
                    label = { Text("Muda") },
                    placeholder = { Text("Chagua muda") },
                    leadingIcon = {
                        Icon(Icons.Default.AccessTime, contentDescription = null)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = confirmation == null) {
                            showTimePicker = true
                        },
                    enabled = false,
                    readOnly = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }

            // Form Section 3: Contact Info
            Text(
                "Mawasiliano",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = contactName,
                onValueChange = { contactName = it },
                label = { Text("Jina lako") },
                placeholder = { Text("Juma Mohamed") },
                modifier = Modifier.fillMaxWidth(),
                enabled = confirmation == null,
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = contactPhone,
                onValueChange = { contactPhone = it },
                label = { Text("Namba ya simu") },
                placeholder = { Text("+255...") },
                leadingIcon = {
                    Icon(Icons.Default.Phone, contentDescription = null)
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = confirmation == null,
                shape = RoundedCornerShape(12.dp)
            )

            // Form Section 4: Budget
            Text(
                "Bajeti",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = priceExpectation,
                onValueChange = { priceExpectation = it },
                label = { Text("Matarajio ya bei") },
                placeholder = { Text("TSh 50,000") },
                modifier = Modifier.fillMaxWidth(),
                enabled = confirmation == null,
                shape = RoundedCornerShape(12.dp)
            )

            // Service Model Selection (only show if provider supports both)
            ServiceModelSelector(
                provider = provider,
                selectedModel = serviceModel,
                onModelSelected = { serviceModel = it },
                enabled = confirmation == null
            )

            // Payment Method Selection
            PaymentMethodSelector(
                selectedMethod = paymentMethod,
                onMethodSelected = { paymentMethod = it },
                enabled = confirmation == null
            )

            // Platform Fee Display
            val priceValue = priceExpectation.replace(Regex("[^0-9]"), "").toIntOrNull() ?: 0
            val platformFee = calculatePlatformFee(priceValue)

            PlatformFeeSummary(
                servicePrice = priceValue,
                platformFee = platformFee,
                paymentMethod = paymentMethod
            )

            errorMessage?.let {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = it,
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            if (confirmation == null) {
                Button(
                    onClick = {
                        val validation = validateBookingInputs(description, contactPhone)
                        if (validation != null) {
                            errorMessage = validation
                            return@Button
                        }
                        val scheduledAt = buildScheduledAt(dateInput.trim(), timeInput.trim())
                        // Send items with both name and price
                        val selectedServiceItems = provider.subServices
                            .filterIndexed { index, _ -> selectedServices[index] == true }
                            .map { svc ->
                                // Extract price from string (e.g., "TSh 50,000" -> 50000)
                                val priceInt = svc.price.replace(Regex("[^0-9]"), "").toIntOrNull() ?: 0
                                SelectedServiceItem(name = svc.name, price = priceInt)
                            }
                            .takeIf { it.isNotEmpty() }
                        val request = CreateBookingRequest(
                            providerId = provider.id,
                            providerName = provider.name,
                            category = provider.category,
                            description = description.trim(),
                            priceExpectation = priceExpectation.takeIf { it.isNotBlank() },
                            scheduledAt = scheduledAt,
                            contactName = contactName.takeIf { it.isNotBlank() },
                            contactPhone = contactPhone.takeIf { it.isNotBlank() },
                            selectedServices = selectedServiceItems,
                            paymentMethod = paymentMethod,
                            serviceModel = serviceModel
                        )
                        coroutineScope.launch {
                            isSubmitting = true
                            errorMessage = null
                            val result = runCatching { BookingRepository.createBooking(request) }
                            isSubmitting = false
                            result.onSuccess { confirmation = it }
                                .onFailure { throwable ->
                                    errorMessage = throwable.message ?: "Ombi la huduma limeshindikana."
                                }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color.White
                        )
                    } else {
                        Text(
                            "Wasilisha ombi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Booking confirmation popup dialog
    confirmation?.let { state ->
        BookingConfirmationDialog(
            jobId = state.jobId,
            providerName = state.providerName,
            message = state.message,
            onDismiss = {
                confirmation = null
                onBookingComplete(provider, state)
            }
        )
    }

    // Date Picker Dialog
    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val selectedMillis = datePickerState.selectedDateMillis
                    if (selectedMillis != null) {
                        val date = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                            .format(java.util.Date(selectedMillis))
                        dateInput = date
                    }
                    showDatePicker = false
                }) {
                    Text("Sawa")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Futa")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Time Picker Dialog
    if (showTimePicker) {
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Chagua muda") },
            text = {
                TimePicker(state = timePickerState)
            },
            confirmButton = {
                TextButton(onClick = {
                    val hour = timePickerState.hour
                    val minute = timePickerState.minute
                    timeInput = String.format("%02d:%02d", hour, minute)
                    showTimePicker = false
                }) {
                    Text("Sawa")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Futa")
                }
            }
        )
    }
}

private fun validateBookingInputs(
    description: String,
    phone: String
): String? {
    if (phone.isBlank()) return "Ongeza namba ya simu ili mtoa huduma aweze kuwasiliana nawe."
    return null
}
