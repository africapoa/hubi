package com.africapoa.hubi.ui.screens

import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import com.africapoa.hubi.data.auth.AuthRepository
import com.africapoa.hubi.ui.components.BusinessAddressField
import kotlinx.coroutines.launch

data class ServiceCategory(
    val id: String,
    val name: String
)

data class ServiceItem(
    val text: String = "",  // Format: "service name, duration, price" (e.g., "Kusafisha vyumba, 2hrs, 2000")
    val isConfirmed: Boolean = false,
    val imageUri: android.net.Uri? = null
)

data class ServiceOffering(
    val category: String = "",
    val isCategoryConfirmed: Boolean = false,
    val availabilityStart: String = "07:00",
    val isStartTimeConfirmed: Boolean = false,
    val availabilityEnd: String = "18:00",
    val isEndTimeConfirmed: Boolean = false,
    val items: List<ServiceItem> = listOf()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderRegistrationScreen(
    authToken: String,
    currentRole: String = "customer",
    onBack: () -> Unit = {},
    onRegistrationComplete: (updatedRole: String) -> Unit = {},
    onPickServiceImage: (offeringIndex: Int, itemIndex: Int) -> Unit = { _, _ -> },
    selectedServiceImages: Map<Pair<Int, Int>, android.net.Uri> = emptyMap(),
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current

    // Form state
    var businessName by remember { mutableStateOf("") }
    var isBusinessNameConfirmed by remember { mutableStateOf(false) }
    var serviceOfferings by remember { mutableStateOf(listOf(ServiceOffering())) }

    // Service type state
    var acceptsHomeVisits by remember { mutableStateOf(true) }
    var acceptsAtLocation by remember { mutableStateOf(false) }
    var businessAddress by remember { mutableStateOf("") }
    var isBusinessAddressConfirmed by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    // Available service categories
    val availableCategories = remember {
        listOf(
            ServiceCategory("cleaning", "Usafi"),
            ServiceCategory("plumbing", "Mabomba"),
            ServiceCategory("electrical", "Umeme"),
            ServiceCategory("carpentry", "Useremala"),
            ServiceCategory("painting", "Rangi"),
            ServiceCategory("gardening", "Bustani"),
            ServiceCategory("security", "Ulinzi"),
            ServiceCategory("moving", "Usafirishaji"),
            ServiceCategory("repairs", "Ukarabati"),
            ServiceCategory("other", "Nyingine")
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Sajili Kama Mtoa Huduma") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Rudi")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF2196F3),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Error message
            errorMessage?.let { error ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // Single scrollable content
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Basic Info Section
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Maelezo ya Msingi",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Business Name
                            val businessNameFocusRequester = remember { FocusRequester() }
                            if (!isBusinessNameConfirmed) {
                                OutlinedTextField(
                                    value = businessName,
                                    onValueChange = {
                                        businessName = it
                                        errorMessage = null
                                    },
                                    label = { Text("Jina la Biashara") },
                                    placeholder = { Text("Mfano: Fundi Bora Services") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(businessNameFocusRequester),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (businessName.isNotBlank()) {
                                                isBusinessNameConfirmed = true
                                                focusManager.clearFocus()
                                            }
                                        }
                                    )
                                )

                                LaunchedEffect(isBusinessNameConfirmed) {
                                    if (!isBusinessNameConfirmed) {
                                        businessNameFocusRequester.requestFocus()
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Jina la Biashara",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            businessName,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    IconButton(
                                        onClick = { isBusinessNameConfirmed = false },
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
                    }
                }

                item {
                    Spacer(Modifier.height(8.dp))
                }

                // Service Type Section
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Aina ya Huduma",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                "Wapi utatoa huduma?",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Checkbox 1: I come to customers
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = acceptsHomeVisits,
                                    onCheckedChange = { acceptsHomeVisits = it }
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        "Ninakwenda kwa wateja",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        "Ninatoa huduma kwenye nyumba/ofisi za wateja",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Checkbox 2: Customers come to me
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = acceptsAtLocation,
                                    onCheckedChange = { acceptsAtLocation = it }
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        "Wateja wanakuja kwangu",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        "Nina ofisi/duka/studio ambapo wateja wanakuja",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Validation message if neither is selected
                            if (!acceptsHomeVisits && !acceptsAtLocation) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Chagua angalau njia moja ya kutoa huduma",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }

                            // Business Address (only show if "at location" is selected)
                            if (acceptsAtLocation) {
                                HorizontalDivider()

                                BusinessAddressField(
                                    address = businessAddress,
                                    isConfirmed = isBusinessAddressConfirmed,
                                    focusManager = focusManager,
                                    onAddressChange = { newAddress, confirmed ->
                                        businessAddress = newAddress
                                        isBusinessAddressConfirmed = confirmed
                                        errorMessage = null
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(8.dp))
                }

                // Services Section
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(bottom = 8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Build,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Huduma Unazotoa",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        serviceOfferings.forEachIndexed { offeringIndex, offering ->
                            item {
                                ServiceOfferingCard(
                                    offering = offering,
                                    offeringIndex = offeringIndex,
                                    totalOfferings = serviceOfferings.size,
                                    availableCategories = availableCategories,
                                    focusManager = focusManager,
                                    onOfferingChange = { updatedOffering ->
                                        serviceOfferings = serviceOfferings.mapIndexed { idx, offer ->
                                            if (idx == offeringIndex) updatedOffering else offer
                                        }
                                    },
                                    onDelete = {
                                        serviceOfferings = serviceOfferings.filterIndexed { index, _ ->
                                            index != offeringIndex
                                        }
                                    },
                                    onPickImage = { itemIndex ->
                                        onPickServiceImage(offeringIndex, itemIndex)
                                    },
                                    selectedServiceImages = selectedServiceImages
                                )
                            }
                        }

                // Add service offering button
                item {
                    OutlinedButton(
                        onClick = {
                            serviceOfferings = serviceOfferings + ServiceOffering()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ongeza Aina Nyingine ya Huduma")
                    }
                }

                item { Spacer(Modifier.height(100.dp)) }
            }

            // Submit button
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shadowElevation = 8.dp
            ) {
                Button(
                    onClick = {
                        errorMessage = null

                        // Validate form
                        if (businessName.isBlank()) {
                            errorMessage = "Jaza jina la biashara"
                        } else if (!acceptsHomeVisits && !acceptsAtLocation) {
                            errorMessage = "Chagua angalau njia moja ya kutoa huduma"
                        } else if (acceptsAtLocation && businessAddress.isBlank()) {
                            errorMessage = "Jaza anwani ya biashara"
                        } else {
                            val hasValidOffering = serviceOfferings.any { offering ->
                                offering.category.isNotBlank() &&
                                offering.items.any { it.text.isNotBlank() }
                            }

                            if (!hasValidOffering) {
                                errorMessage = "Ongeza angalau huduma moja"
                            } else {
                                // Submit registration
                                isLoading = true
                                errorMessage = null

                                scope.launch {
                                    // Check if already a provider
                                    val isAlreadyProvider = currentRole == "provider"

                                    if (!isAlreadyProvider) {
                                        // Extract categories
                                        val categories = serviceOfferings
                                            .filter { it.category.isNotBlank() }
                                            .map {
                                                // Try to match to known categories, otherwise use "other"
                                                availableCategories.find { cat ->
                                                    cat.name.equals(it.category, ignoreCase = true)
                                                }?.id ?: "other"
                                            }
                                            .distinct()

                                        // Build bio
                                        val bio = buildString {
                                            serviceOfferings.forEach { offering ->
                                                if (offering.category.isNotBlank()) {
                                                    appendLine("${offering.category}:")
                                                    appendLine("Muda: ${offering.availabilityStart} - ${offering.availabilityEnd}")
                                                    offering.items.filter { it.text.isNotBlank() }.forEach { item ->
                                                        appendLine("• ${item.text}")
                                                    }
                                                    appendLine()
                                                }
                                            }
                                        }

                                        AuthRepository.registerAsProvider(
                                            authToken = authToken,
                                            businessName = businessName,
                                            categories = categories,
                                            bio = bio,
                                            serviceArea = businessAddress.ifBlank { "Dar es Salaam" },
                                            yearsExperience = 0,
                                            businessAddress = if (acceptsAtLocation) businessAddress else null,
                                            acceptsHomeVisits = acceptsHomeVisits,
                                            acceptsAtLocation = acceptsAtLocation
                                        ).onSuccess { response ->
                                            Log.d("ProviderRegistration", "Provider registration successful. Now creating service offerings...")
                                        }.onFailure { error ->
                                            isLoading = false
                                            errorMessage = error.message ?: "Imeshindwa kusajili. Jaribu tena."
                                            Log.e("ProviderRegistration", "Registration failed", error)
                                            return@launch
                                        }
                                    } else {
                                        Log.d("ProviderRegistration", "User already a provider. Skipping registration, creating service offerings only...")
                                    }

                                    // Now create service offerings in the backend (for both new and existing providers)
                                    val serviceRepo = com.africapoa.hubi.data.ServiceOfferingsRepository(context)
                                    var createdCount = 0
                                    var uploadedImageCount = 0

                                    serviceOfferings.forEachIndexed { index, offering ->
                                            if (offering.category.isNotBlank()) {
                                                // Find category ID
                                                val categoryId = availableCategories.find { cat ->
                                                    cat.name.equals(offering.category, ignoreCase = true)
                                                }?.id?.toIntOrNull()

                                                // Parse each service item
                                                offering.items.forEachIndexed { itemIndex, item ->
                                                    if (item.text.isNotBlank()) {
                                                        // Parse item text: "name, duration, price"
                                                        val parts = item.text.split(",").map { it.trim() }
                                                        val name = parts.getOrNull(0) ?: item.text
                                                        val durationStr = parts.getOrNull(1)
                                                        val priceStr = parts.getOrNull(2)

                                                        // Parse duration (e.g., "2hrs", "30min")
                                                        val durationMinutes = durationStr?.let {
                                                            parseDurationToMinutes(it)
                                                        }

                                                        // Parse price (e.g., "50000", "TSh 5000")
                                                        val priceTsh = priceStr?.let {
                                                            parsePriceToInt(it)
                                                        }

                                                        // Create offering
                                                        scope.launch {
                                                            val createResult = serviceRepo.createServiceOffering(
                                                                categoryId = categoryId,
                                                                name = name,
                                                                description = offering.category,
                                                                priceTsh = priceTsh,
                                                                durationMinutes = durationMinutes,
                                                                availableFrom = offering.availabilityStart,
                                                                availableTo = offering.availabilityEnd,
                                                                displayOrder = index
                                                            )

                                                            createResult.onSuccess { created ->
                                                                createdCount++
                                                                Log.d("ProviderRegistration", "Created service offering: ${created.name} (ID: ${created.id})")

                                                                // Upload image if one was selected for this specific item
                                                                val imageUri = selectedServiceImages[Pair(index, itemIndex)]
                                                                imageUri?.let { uri ->
                                                                    val uploadResult = serviceRepo.uploadServiceImage(
                                                                        offeringId = created.id,
                                                                        imageUri = uri,
                                                                        isPrimary = true
                                                                    )

                                                                    uploadResult.onSuccess { img ->
                                                                        uploadedImageCount++
                                                                        Log.d("ProviderRegistration", "Uploaded image for offering ${created.id}: ${img.imageUrl}")
                                                                    }.onFailure { err ->
                                                                        Log.e("ProviderRegistration", "Failed to upload image: ${err.message}")
                                                                    }
                                                                }
                                                            }.onFailure { err ->
                                                                Log.e("ProviderRegistration", "Failed to create offering: ${err.message}")
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                    Log.d("ProviderRegistration", "Created $createdCount service offerings, uploaded $uploadedImageCount images")

                                    isLoading = false
                                    onRegistrationComplete("provider")
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    enabled = !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Wasilisha")
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Default.Check, null, Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

/**
 * Parse duration string to minutes
 * Examples: "2hrs" -> 120, "30min" -> 30, "2 masaa" -> 120
 */
private fun parseDurationToMinutes(durationStr: String): Int? {
    val normalized = durationStr.lowercase().trim()

    // Extract number
    val numberMatch = Regex("\\d+").find(normalized)
    val number = numberMatch?.value?.toIntOrNull() ?: return null

    return when {
        normalized.contains("hour") || normalized.contains("hr") || normalized.contains("masaa") || normalized.contains("saa") -> number * 60
        normalized.contains("min") || normalized.contains("dakika") || normalized.contains("dk") -> number
        normalized.contains("day") || normalized.contains("siku") || normalized.contains("sk") -> number * 24 * 60
        normalized.contains("week") || normalized.contains("wiki") || normalized.contains("wk") -> number * 7 * 24 * 60
        else -> number // Assume minutes if no unit specified
    }
}

/**
 * Parse price string to integer
 * Examples: "50000" -> 50000, "TSh 5000" -> 5000, "sh 5000" -> 5000
 */
private fun parsePriceToInt(priceStr: String): Int? {
    val normalized = priceStr.replace(Regex("[^0-9]"), "").trim()
    return normalized.toIntOrNull()
}

/**
 * Format price with comma separators
 * Example: "50000" -> "50,000"
 */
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
