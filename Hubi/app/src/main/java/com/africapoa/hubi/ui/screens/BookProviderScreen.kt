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
import com.africapoa.hubi.ui.components.Avatar
import com.africapoa.hubi.ui.components.AvatarShape
import com.africapoa.hubi.data.booking.BookingConfirmation
import com.africapoa.hubi.data.booking.BookingRepository
import com.africapoa.hubi.data.booking.CreateBookingRequest
import com.africapoa.hubi.data.booking.SelectedServiceItem
import com.africapoa.hubi.data.booking.buildScheduledAt
import com.africapoa.hubi.data.booking.calculatePlatformFee
import com.africapoa.hubi.ui.theme.bookingGradient
import com.africapoa.hubi.ui.theme.HubiTheme
import com.africapoa.hubi.utils.Lang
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
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Avatar(
                        imageUrl = provider.imageUrl,
                        size = 64.dp,
                        shape = AvatarShape.Circle
                    )
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(
                            provider.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                "${provider.category} · ${String.format("%.1f km", provider.distanceKm)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            "${provider.category} · Tangu ${provider.since}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "⭐ ${provider.rating} · ${String.format("%.1f", provider.distanceKm)} km",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )

                        // Business address for fixed-location providers (Phase 2)
                        if (provider.acceptsAtLocation && !provider.businessAddress.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Column {
                                    Text(
                                        "Anwani ya Ofisi:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        provider.businessAddress,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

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
            if (provider.acceptsHomeVisits && provider.acceptsAtLocation) {
                Text(
                    Lang.str("booking.serviceModel.title"),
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
                        // Home Visit option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = confirmation == null) { serviceModel = "home_visit" }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = serviceModel == "home_visit",
                                onClick = { serviceModel = "home_visit" },
                                enabled = confirmation == null
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                Icons.Default.Home,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = if (serviceModel == "home_visit") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    Lang.str("booking.serviceModel.homeVisit.title"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    Lang.str("booking.serviceModel.homeVisit.description"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        // At Location option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = confirmation == null) { serviceModel = "at_location" }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = serviceModel == "at_location",
                                onClick = { serviceModel = "at_location" },
                                enabled = confirmation == null
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                Icons.Default.Place,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = if (serviceModel == "at_location") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    Lang.str("booking.serviceModel.atLocation.title"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    Lang.str("booking.serviceModel.atLocation.description"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Payment Method Selection
            Text(
                "Njia ya malipo",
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
                    // Cash option
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = confirmation == null) { paymentMethod = "cash" }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = paymentMethod == "cash",
                            onClick = { paymentMethod = "cash" },
                            enabled = confirmation == null
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                "Taslimu (Cash)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                "Lipa mtoa huduma moja kwa moja",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    // Mobile Money option
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = confirmation == null) { paymentMethod = "mobile_money" }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = paymentMethod == "mobile_money",
                            onClick = { paymentMethod = "mobile_money" },
                            enabled = confirmation == null
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                "Simu ya mkononi (M-Pesa)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                "Malipo salama kupitia M-Pesa/Tigo Pesa",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Platform Fee Display
            val priceValue = priceExpectation.replace(Regex("[^0-9]"), "").toIntOrNull() ?: 0
            val platformFee = calculatePlatformFee(priceValue)

            if (priceValue > 0) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Muhtasari wa malipo",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Bei ya huduma:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                "TSh ${String.format("%,d", priceValue)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Ada ya jukwaa:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                "TSh ${String.format("%,d", platformFee)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.3f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                if (paymentMethod == "mobile_money") "Jumla (Mteja):" else "Bei ya huduma:",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                if (paymentMethod == "mobile_money")
                                    "TSh ${String.format("%,d", priceValue + platformFee)}"
                                else
                                    "TSh ${String.format("%,d", priceValue)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (paymentMethod == "mobile_money")
                                "* Ada ya jukwaa itakatwa kabla ya malipo kwa mtoa huduma"
                            else
                                "* Ada ya jukwaa italipwa baada ya huduma kukamilika",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                        )
                    }
                }
            }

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
            confirmation = state,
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

@Composable
private fun BookingConfirmationDialog(
    confirmation: BookingConfirmation,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { /* Don't allow dismissing by tapping outside */ },
        icon = {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp)
            )
        },
        title = {
            Text(
                text = "Ombi limetumwa!",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = confirmation.message
                        ?: "Tutakujulisha ${confirmation.providerName} atakapojibu.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text(
                        text = "Rejea: ${confirmation.jobId}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Sawa", style = MaterialTheme.typography.titleMedium)
            }
        },
        shape = RoundedCornerShape(24.dp)
    )
}

private fun validateBookingInputs(
    description: String,
    phone: String
): String? {
    if (phone.isBlank()) return "Ongeza namba ya simu ili mtoa huduma aweze kuwasiliana nawe."
    return null
}
