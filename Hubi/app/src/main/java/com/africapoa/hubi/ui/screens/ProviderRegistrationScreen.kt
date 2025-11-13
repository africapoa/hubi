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
import kotlinx.coroutines.launch

data class ServiceCategory(
    val id: String,
    val name: String
)

data class ServiceItem(
    val text: String = "",  // Format: "service name, price"
    val isConfirmed: Boolean = false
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
    onBack: () -> Unit = {},
    onRegistrationComplete: (updatedRole: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Form state
    var businessName by remember { mutableStateOf("") }
    var isBusinessNameConfirmed by remember { mutableStateOf(false) }
    var serviceArea by remember { mutableStateOf("") }
    var isServiceAreaConfirmed by remember { mutableStateOf(false) }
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
                        colors = CardDefaults.cardColors(containerColor = Color.White),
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

                            HorizontalDivider()

                            // Service Area
                            val serviceAreaFocusRequester = remember { FocusRequester() }
                            if (!isServiceAreaConfirmed) {
                                OutlinedTextField(
                                    value = serviceArea,
                                    onValueChange = {
                                        serviceArea = it
                                        errorMessage = null
                                    },
                                    label = { Text("Eneo la Huduma") },
                                    placeholder = { Text("Mfano: Kinondoni, Dar es Salaam") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(serviceAreaFocusRequester),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (serviceArea.isNotBlank()) {
                                                isServiceAreaConfirmed = true
                                                focusManager.clearFocus()
                                            }
                                        }
                                    )
                                )

                                LaunchedEffect(isServiceAreaConfirmed) {
                                    if (!isServiceAreaConfirmed) {
                                        serviceAreaFocusRequester.requestFocus()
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
                                            "Eneo la Huduma",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            serviceArea,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    IconButton(
                                        onClick = { isServiceAreaConfirmed = false },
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
                        colors = CardDefaults.cardColors(containerColor = Color.White),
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

                                val businessAddressFocusRequester = remember { FocusRequester() }
                                if (!isBusinessAddressConfirmed) {
                                    OutlinedTextField(
                                        value = businessAddress,
                                        onValueChange = {
                                            businessAddress = it
                                            errorMessage = null
                                        },
                                        label = { Text("Anwani ya Biashara") },
                                        placeholder = { Text("Mfano: Mkunguni Street, Kariakoo, Dar es Salaam") },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(businessAddressFocusRequester),
                                        singleLine = false,
                                        maxLines = 3,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                if (businessAddress.isNotBlank()) {
                                                    isBusinessAddressConfirmed = true
                                                    focusManager.clearFocus()
                                                }
                                            }
                                        )
                                    )

                                    LaunchedEffect(isBusinessAddressConfirmed) {
                                        if (!isBusinessAddressConfirmed && businessAddress.isEmpty()) {
                                            businessAddressFocusRequester.requestFocus()
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "Anwani ya Biashara",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                businessAddress,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        IconButton(
                                            onClick = { isBusinessAddressConfirmed = false },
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
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        // Header with delete
                                        if (serviceOfferings.size > 1) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    "Huduma ${offeringIndex + 1}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                IconButton(
                                                    onClick = {
                                                        serviceOfferings = serviceOfferings.filterIndexed { index, _ ->
                                                            index != offeringIndex
                                                        }
                                                    },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Close,
                                                        contentDescription = "Futa",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }

                                        // Category with autocomplete (FIRST - show before times)
                                        var categoryExpanded by remember { mutableStateOf(false) }
                                        var categorySearch by remember { mutableStateOf(offering.category) }
                                        val categoryFocusRequester = remember { FocusRequester() }

                                        if (!offering.isCategoryConfirmed) {
                                            ExposedDropdownMenuBox(
                                                expanded = categoryExpanded,
                                                onExpandedChange = { categoryExpanded = it },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                OutlinedTextField(
                                                    value = categorySearch,
                                                    onValueChange = {
                                                        categorySearch = it
                                                        categoryExpanded = true
                                                        serviceOfferings = serviceOfferings.mapIndexed { idx, offer ->
                                                            if (idx == offeringIndex) offer.copy(category = it) else offer
                                                        }
                                                    },
                                                    label = { Text("Aina ya Huduma") },
                                                    placeholder = { Text("Andika au chagua...") },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .menuAnchor()
                                                        .focusRequester(categoryFocusRequester),
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                                    keyboardActions = KeyboardActions(
                                                        onDone = {
                                                            if (offering.category.isNotBlank()) {
                                                                serviceOfferings = serviceOfferings.mapIndexed { idx, offer ->
                                                                    if (idx == offeringIndex) {
                                                                        offer.copy(isCategoryConfirmed = true)
                                                                    } else offer
                                                                }
                                                                categoryExpanded = false
                                                                focusManager.clearFocus()
                                                            }
                                                        }
                                                    ),
                                                    trailingIcon = {
                                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded)
                                                    }
                                                )

                                                ExposedDropdownMenu(
                                                    expanded = categoryExpanded,
                                                    onDismissRequest = { categoryExpanded = false }
                                                ) {
                                                    val filteredCategories = availableCategories.filter {
                                                        it.name.contains(categorySearch, ignoreCase = true)
                                                    }
                                                    filteredCategories.forEach { category ->
                                                        DropdownMenuItem(
                                                            text = { Text(category.name) },
                                                            onClick = {
                                                                serviceOfferings = serviceOfferings.mapIndexed { idx, offer ->
                                                                    if (idx == offeringIndex) {
                                                                        offer.copy(category = category.name, isCategoryConfirmed = true)
                                                                    } else offer
                                                                }
                                                                categorySearch = category.name
                                                                categoryExpanded = false
                                                                focusManager.clearFocus()
                                                            }
                                                        )
                                                    }
                                                }
                                            }

                                            // Auto-focus category field
                                            LaunchedEffect(offering.isCategoryConfirmed) {
                                                if (!offering.isCategoryConfirmed) {
                                                    categoryFocusRequester.requestFocus()
                                                }
                                            }
                                        } else {
                                            // Confirmed category - show as simple text
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        "Aina ya Huduma",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(
                                                        offering.category,
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        serviceOfferings = serviceOfferings.mapIndexed { idx, offer ->
                                                            if (idx == offeringIndex) {
                                                                offer.copy(isCategoryConfirmed = false)
                                                            } else offer
                                                        }
                                                    },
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

                                        HorizontalDivider()

                                        // Availability times (SECOND - show after category is confirmed)
                                        if (offering.isCategoryConfirmed) {
                                        val startTimeFocusRequester = remember { FocusRequester() }
                                        val endTimeFocusRequester = remember { FocusRequester() }

                                        // Default times to confirmed state
                                        LaunchedEffect(offering.isCategoryConfirmed) {
                                            if (offering.isCategoryConfirmed && !offering.isStartTimeConfirmed && !offering.isEndTimeConfirmed) {
                                                serviceOfferings = serviceOfferings.mapIndexed { idx, offer ->
                                                    if (idx == offeringIndex) {
                                                        offer.copy(
                                                            isStartTimeConfirmed = true,
                                                            isEndTimeConfirmed = true
                                                        )
                                                    } else offer
                                                }
                                            }
                                        }

                                        if (!offering.isStartTimeConfirmed || !offering.isEndTimeConfirmed) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                OutlinedTextField(
                                                    value = offering.availabilityStart,
                                                    onValueChange = { newValue ->
                                                        serviceOfferings = serviceOfferings.mapIndexed { index, item ->
                                                            if (index == offeringIndex) {
                                                                item.copy(availabilityStart = newValue)
                                                            } else item
                                                        }
                                                    },
                                                    label = { Text("Kuanzia") },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .focusRequester(startTimeFocusRequester),
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                                    keyboardActions = KeyboardActions(
                                                        onDone = {
                                                            if (offering.availabilityStart.isNotBlank()) {
                                                                serviceOfferings = serviceOfferings.mapIndexed { idx, offer ->
                                                                    if (idx == offeringIndex) {
                                                                        offer.copy(isStartTimeConfirmed = true)
                                                                    } else offer
                                                                }
                                                                focusManager.clearFocus()
                                                            }
                                                        }
                                                    )
                                                )

                                                OutlinedTextField(
                                                    value = offering.availabilityEnd,
                                                    onValueChange = { newValue ->
                                                        serviceOfferings = serviceOfferings.mapIndexed { index, item ->
                                                            if (index == offeringIndex) {
                                                                item.copy(availabilityEnd = newValue)
                                                            } else item
                                                        }
                                                    },
                                                    label = { Text("Mpaka") },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .focusRequester(endTimeFocusRequester),
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                                    keyboardActions = KeyboardActions(
                                                        onDone = {
                                                            if (offering.availabilityEnd.isNotBlank()) {
                                                                serviceOfferings = serviceOfferings.mapIndexed { idx, offer ->
                                                                    if (idx == offeringIndex) {
                                                                        offer.copy(isEndTimeConfirmed = true)
                                                                    } else offer
                                                                }
                                                                focusManager.clearFocus()
                                                            }
                                                        }
                                                    )
                                                )
                                            }
                                        } else {
                                            // Show confirmed times as simple text
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        "Muda wa Kazi",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(
                                                        "Kuanzia: ${offering.availabilityStart} Mpaka: ${offering.availabilityEnd}",
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        serviceOfferings = serviceOfferings.mapIndexed { idx, offer ->
                                                            if (idx == offeringIndex) {
                                                                offer.copy(
                                                                    isStartTimeConfirmed = false,
                                                                    isEndTimeConfirmed = false
                                                                )
                                                            } else offer
                                                        }
                                                    },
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

                                        // Auto-focus start time field when edit is clicked
                                        LaunchedEffect(offering.isStartTimeConfirmed, offering.isEndTimeConfirmed) {
                                            if (!offering.isStartTimeConfirmed || !offering.isEndTimeConfirmed) {
                                                startTimeFocusRequester.requestFocus()
                                            }
                                        }
                                        } // End if (offering.isCategoryConfirmed) - time fields only shown after category

                                        HorizontalDivider()

                                        // Service items (show after category is confirmed)
                                        if (offering.isCategoryConfirmed) {
                                        Text(
                                            "Mchanganuo wa Huduma",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        offering.items.forEachIndexed { itemIndex, item ->
                                            val itemFocusRequester = remember(offeringIndex, itemIndex) { FocusRequester() }

                                            if (!item.isConfirmed) {
                                                OutlinedTextField(
                                                    value = item.text,
                                                    onValueChange = { newValue ->
                                                        serviceOfferings = serviceOfferings.mapIndexed { idx, offer ->
                                                            if (idx == offeringIndex) {
                                                                offer.copy(
                                                                    items = offer.items.mapIndexed { itemIdx, serviceItem ->
                                                                        if (itemIdx == itemIndex) {
                                                                            serviceItem.copy(text = newValue)
                                                                        } else serviceItem
                                                                    }
                                                                )
                                                            } else offer
                                                        }
                                                        errorMessage = null
                                                    },
                                                    label = { Text("Huduma, Bei") },
                                                    placeholder = { Text("Kusafisha vyumba 3 tsh 50000") },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .focusRequester(itemFocusRequester)
                                                        .onFocusChanged { focusState ->
                                                            // Auto-confirm when focus is lost (blur event)
                                                            if (!focusState.isFocused && item.text.isNotBlank() && !item.isConfirmed) {
                                                                serviceOfferings = serviceOfferings.mapIndexed { idx, offer ->
                                                                    if (idx == offeringIndex) {
                                                                        offer.copy(
                                                                            items = offer.items.mapIndexed { itemIdx, serviceItem ->
                                                                                if (itemIdx == itemIndex) {
                                                                                    serviceItem.copy(isConfirmed = true)
                                                                                } else serviceItem
                                                                            }
                                                                        )
                                                                    } else offer
                                                                }
                                                            }
                                                        },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                                    keyboardActions = KeyboardActions(
                                                        onDone = {
                                                            if (item.text.isNotBlank()) {
                                                                // Confirm item when done is pressed
                                                                serviceOfferings = serviceOfferings.mapIndexed { idx, offer ->
                                                                    if (idx == offeringIndex) {
                                                                        offer.copy(
                                                                            items = offer.items.mapIndexed { itemIdx, serviceItem ->
                                                                                if (itemIdx == itemIndex) {
                                                                                    serviceItem.copy(isConfirmed = true)
                                                                                } else serviceItem
                                                                            }
                                                                        )
                                                                    } else offer
                                                                }
                                                                focusManager.clearFocus()
                                                            }
                                                        }
                                                    )
                                                )

                                                // Auto-focus when item becomes editable
                                                LaunchedEffect(item.isConfirmed) {
                                                    if (!item.isConfirmed && item.text.isEmpty()) {
                                                        // Only auto-focus newly added empty items
                                                        itemFocusRequester.requestFocus()
                                                    }
                                                }
                                            } else {
                                                // Confirmed item - show as simple list item
                                                // Parse item text - supports multiple formats:
                                                // "service name tsh 50000", "service name TSh 50000", "service name sh 50000"
                                                // "service name, 50000", "service name 50000"
                                                // Use word boundaries on both ends to avoid matching "sh" in words like "kuosha"
                                                val parts = when {
                                                    item.text.contains(Regex("\\btsh\\b\\s*", RegexOption.IGNORE_CASE)) ->
                                                        item.text.split(Regex("\\btsh\\b\\s*", RegexOption.IGNORE_CASE), limit = 2).map { it.trim() }
                                                    item.text.contains(Regex("\\bsh\\b\\s*", RegexOption.IGNORE_CASE)) ->
                                                        item.text.split(Regex("\\bsh\\b\\s*", RegexOption.IGNORE_CASE), limit = 2).map { it.trim() }
                                                    item.text.contains(",") ->
                                                        item.text.split(",", limit = 2).map { it.trim() }
                                                    item.text.contains(Regex("\\s+\\d+")) ->
                                                        item.text.split(Regex("(?=\\d)"), limit = 2).map { it.trim() }
                                                    else -> listOf(item.text)
                                                }
                                                val serviceName = parts.getOrNull(0) ?: item.text
                                                val price = parts.getOrNull(1)?.replace(Regex("[^0-9]"), "")

                                                Column(modifier = Modifier.fillMaxWidth()) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 1.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Icon(
                                                                Icons.Default.ArrowRight,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                            Spacer(Modifier.width(4.dp))
                                                            Text(
                                                                serviceName,
                                                                style = MaterialTheme.typography.bodyMedium
                                                            )
                                                        }

                                                        if (price != null && price.isNotBlank()) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                modifier = Modifier.padding(end = 4.dp)
                                                            ) {
                                                                Text(
                                                                    "TSh ",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Normal,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                                Text(
                                                                    formatPrice(price),
                                                                    style = MaterialTheme.typography.titleSmall,
                                                                    fontWeight = FontWeight.Normal,
                                                                    color = MaterialTheme.colorScheme.primary
                                                                )
                                                            }
                                                        }

                                                        Row(
                                                            horizontalArrangement = Arrangement.spacedBy(0.dp)
                                                        ) {
                                                            IconButton(
                                                                onClick = {
                                                                    serviceOfferings = serviceOfferings.mapIndexed { idx, offer ->
                                                                        if (idx == offeringIndex) {
                                                                            offer.copy(
                                                                                items = offer.items.mapIndexed { itemIdx, serviceItem ->
                                                                                    if (itemIdx == itemIndex) {
                                                                                        serviceItem.copy(isConfirmed = false)
                                                                                    } else serviceItem
                                                                                }
                                                                            )
                                                                        } else offer
                                                                    }
                                                                },
                                                                modifier = Modifier.size(32.dp)
                                                            ) {
                                                                Icon(
                                                                    Icons.Default.Edit,
                                                                    contentDescription = "Badilisha",
                                                                    modifier = Modifier.size(16.dp),
                                                                    tint = MaterialTheme.colorScheme.primary
                                                                )
                                                            }
                                                            IconButton(
                                                                onClick = {
                                                                    serviceOfferings = serviceOfferings.mapIndexed { idx, offer ->
                                                                        if (idx == offeringIndex) {
                                                                            offer.copy(
                                                                                items = offer.items.filterIndexed { itemIdx, _ ->
                                                                                    itemIdx != itemIndex
                                                                                }
                                                                            )
                                                                        } else offer
                                                                    }
                                                                },
                                                                modifier = Modifier.size(32.dp)
                                                            ) {
                                                                Icon(
                                                                    Icons.Default.Delete,
                                                                    contentDescription = "Futa",
                                                                    modifier = Modifier.size(16.dp),
                                                                    tint = MaterialTheme.colorScheme.error
                                                                )
                                                            }
                                                        }
                                                    }

                                                    // Faint bottom border for all items
                                                    HorizontalDivider(
                                                        thickness = 0.5.dp,
                                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                                    )
                                                }

                                                // Auto-focus when user clicks edit
                                                LaunchedEffect(item.isConfirmed) {
                                                    if (!item.isConfirmed && item.text.isNotEmpty()) {
                                                        // Auto-focus when editing existing confirmed items
                                                        itemFocusRequester.requestFocus()
                                                    }
                                                }
                                            }
                                        }

                                        // Add item button
                                        TextButton(
                                            onClick = {
                                                serviceOfferings = serviceOfferings.mapIndexed { idx, offer ->
                                                    if (idx == offeringIndex) {
                                                        offer.copy(items = offer.items + ServiceItem())
                                                    } else offer
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Ongeza Kipengele")
                                        }
                                    }
                                }
                            }
                        }
                        } // End if (offering.isCategoryConfirmed && offering.isStartTimeConfirmed && offering.isEndTimeConfirmed)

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
                        } else if (serviceArea.isBlank()) {
                            errorMessage = "Jaza eneo la huduma"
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
                                        serviceArea = serviceArea,
                                        yearsExperience = 0,
                                        businessAddress = if (acceptsAtLocation) businessAddress else null,
                                        acceptsHomeVisits = acceptsHomeVisits,
                                        acceptsAtLocation = acceptsAtLocation
                                    ).onSuccess { response ->
                                        isLoading = false
                                        Log.d("ProviderRegistration", "Registration successful")
                                        if (response.user != null) {
                                            onRegistrationComplete(response.user.role ?: "provider")
                                        } else {
                                            onRegistrationComplete("provider")
                                        }
                                    }.onFailure { error ->
                                        isLoading = false
                                        errorMessage = error.message ?: "Imeshindwa kusajili. Jaribu tena."
                                        Log.e("ProviderRegistration", "Registration failed", error)
                                    }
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
