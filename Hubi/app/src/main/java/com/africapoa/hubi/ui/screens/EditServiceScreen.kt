package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.africapoa.hubi.data.ServiceOfferingCreateResponse
import com.africapoa.hubi.data.ServiceOfferingsRepository
import com.africapoa.hubi.ui.components.HubiScaffold
import com.africapoa.hubi.ui.components.ServiceImagesSection
import com.africapoa.hubi.utils.Lang
import kotlinx.coroutines.launch

@Composable
fun EditServiceScreen(
    offering: ServiceOfferingCreateResponse,
    onBack: () -> Unit = {},
    onSaveSuccess: (ServiceOfferingCreateResponse) -> Unit = {},
    onAddImage: (Int) -> Unit = {},  // Called with service offering ID to add image
    uploadingCount: Int = 0,  // Number of images currently uploading
    imageUploadTrigger: Long = 0L,  // Changes when image upload completes
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember { ServiceOfferingsRepository(context) }
    val scope = rememberCoroutineScope()

    // Form state
    var name by remember { mutableStateOf(offering.name) }
    var description by remember { mutableStateOf(offering.description ?: "") }
    var priceTsh by remember { mutableStateOf(offering.priceTsh?.toString() ?: "") }
    var durationMinutes by remember { mutableStateOf(offering.durationMinutes?.toString() ?: "") }
    var availableFrom by remember { mutableStateOf(offering.availableFrom ?: "07:00") }
    var availableTo by remember { mutableStateOf(offering.availableTo ?: "18:00") }
    var isActive by remember { mutableStateOf(offering.isActive) }

    // UI state
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var nameError by remember { mutableStateOf<String?>(null) }

    // Image state
    var serviceImages by remember { mutableStateOf<List<ServiceImage>>(emptyList()) }
    var isLoadingImages by remember { mutableStateOf(true) }

    // Function to load/reload images
    suspend fun loadImages() {
        isLoadingImages = true
        repository.getServiceImages(offering.id).fold(
            onSuccess = { images ->
                serviceImages = images
                isLoadingImages = false
            },
            onFailure = {
                isLoadingImages = false
            }
        )
    }

    // Load images on screen mount
    LaunchedEffect(offering.id) {
        loadImages()
    }

    // Reload images when upload completes (trigger changes)
    LaunchedEffect(imageUploadTrigger) {
        if (imageUploadTrigger > 0) {
            loadImages()
        }
    }

    // Refresh images when returning from image picker (lifecycle resume)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                // Reload images when screen resumes (after image picker closes)
                scope.launch { loadImages() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    HubiScaffold(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(24.dp))
                Text(Lang.str("editService.title"))
            }
        },
        onBack = onBack,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Spacer(Modifier.height(8.dp))

                // Information card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFF5F5F5)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = Lang.str("editService.infoMessage"),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF424242)
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                // Error message
                error?.let { errorMsg ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = errorMsg,
                            modifier = Modifier.padding(12.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }

                // Service name field
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = null
                    },
                    label = { Text(Lang.str("editService.fields.name.label")) },
                    placeholder = { Text(Lang.str("editService.fields.name.placeholder")) },
                    isError = nameError != null,
                    supportingText = nameError?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(Modifier.height(16.dp))

                // Description field
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(Lang.str("editService.fields.description.label")) },
                    placeholder = { Text(Lang.str("editService.fields.description.placeholder")) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(Modifier.height(16.dp))

                // Price field
                OutlinedTextField(
                    value = priceTsh,
                    onValueChange = { priceTsh = it.filter { c -> c.isDigit() } },
                    label = { Text(Lang.str("editService.fields.price.label")) },
                    placeholder = { Text(Lang.str("editService.fields.price.placeholder")) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    prefix = { Text("TSh ") },
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(Modifier.height(16.dp))

                // Duration field
                OutlinedTextField(
                    value = durationMinutes,
                    onValueChange = { durationMinutes = it.filter { c -> c.isDigit() } },
                    label = { Text(Lang.str("editService.fields.duration.label")) },
                    placeholder = { Text(Lang.str("editService.fields.duration.placeholder")) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    suffix = { Text(Lang.str("editService.fields.duration.suffix")) },
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(Modifier.height(16.dp))

                // Availability time fields
                Text(
                    text = Lang.str("editService.fields.availability.label"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        value = availableFrom,
                        onValueChange = { availableFrom = it },
                        label = { Text(Lang.str("common.from")) },
                        placeholder = { Text("07:00") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = availableTo,
                        onValueChange = { availableTo = it },
                        label = { Text(Lang.str("common.to")) },
                        placeholder = { Text("18:00") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Spacer(Modifier.height(16.dp))

                // Active toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = Lang.str("editService.fields.active.label"),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = Lang.str("editService.fields.active.description"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it }
                    )
                }

                Spacer(Modifier.height(24.dp))

                // Service Images Section
                ServiceImagesSection(
                    images = serviceImages,
                    isLoading = isLoadingImages,
                    uploadingCount = uploadingCount,
                    onAddImage = { onAddImage(offering.id) },
                    onDeleteImage = { image ->
                        scope.launch {
                            repository.deleteServiceImage(image.id).fold(
                                onSuccess = {
                                    // Remove from local state
                                    serviceImages = serviceImages.filter { it.id != image.id }
                                },
                                onFailure = { e ->
                                    error = e.message ?: "Imeshindikana kufuta picha"
                                }
                            )
                        }
                    },
                    maxImages = 10,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(32.dp))

                // Save button
                Button(
                    onClick = {
                        // Validate
                        var hasError = false
                        if (name.isBlank()) {
                            nameError = Lang.str("editService.errors.nameRequired")
                            hasError = true
                        }

                        if (!hasError) {
                            isLoading = true
                            error = null
                            scope.launch {
                                repository.updateServiceOffering(
                                    offeringId = offering.id,
                                    name = name,
                                    description = description.ifBlank { null },
                                    priceTsh = priceTsh.toIntOrNull(),
                                    durationMinutes = durationMinutes.toIntOrNull(),
                                    availableFrom = availableFrom.ifBlank { null },
                                    availableTo = availableTo.ifBlank { null },
                                    isActive = isActive
                                ).fold(
                                    onSuccess = { updated ->
                                        isLoading = false
                                        onSaveSuccess(updated)
                                    },
                                    onFailure = { e ->
                                        isLoading = false
                                        error = e.message ?: Lang.str("editService.errors.saveFailed")
                                    }
                                )
                            }
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(Lang.str("editService.saveButton"))
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Cancel button
                OutlinedButton(
                    onClick = onBack,
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(Lang.str("editService.cancelButton"))
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
