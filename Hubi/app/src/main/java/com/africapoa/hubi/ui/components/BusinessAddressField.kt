package com.africapoa.hubi.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.africapoa.hubi.data.location.LocationDatabase
import com.africapoa.hubi.data.location.LocationResult
import com.africapoa.hubi.location.LocationTracker
import com.africapoa.hubi.ui.screens.SearchableDropdown
import kotlinx.coroutines.launch
import org.maplibre.android.geometry.LatLng

/**
 * Business address field with location-aware autocomplete.
 *
 * - If location permission granted: Shows nearby locations
 * - If no permission: Shows district selector first, then locations in that district
 */
@Composable
fun BusinessAddressField(
    address: String,
    isConfirmed: Boolean,
    focusManager: FocusManager,
    onAddressChange: (String, Boolean) -> Unit,
    onPermissionRequested: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Location state
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var userLocation by remember { mutableStateOf<LatLng?>(null) }
    var locationTracker by remember { mutableStateOf<LocationTracker?>(null) }

    // District selection state (for no-location mode)
    var selectedDistrict by remember { mutableStateOf<String?>(null) }
    var showDistrictSelector by remember { mutableStateOf(false) }

    // Location results
    var locationResults by remember { mutableStateOf<List<LocationResult>>(emptyList()) }
    var districts by remember { mutableStateOf<List<LocationResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    // Database initialization
    var dbInitialized by remember { mutableStateOf(false) }

    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasLocationPermission = granted
        if (granted) {
            // Start location tracking
            locationTracker = LocationTracker(context).apply {
                start()
            }
        }
    }

    // Initialize database and location on first composition
    LaunchedEffect(Unit) {
        scope.launch {
            dbInitialized = LocationDatabase.initialize(context)

            if (hasLocationPermission) {
                locationTracker = LocationTracker(context).apply {
                    start()
                }
            } else {
                // Request permission immediately when field is shown
                onPermissionRequested()
                permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)

                // Load districts for fallback mode
                districts = LocationDatabase.getDistricts(context)
            }
        }
    }

    // Monitor location updates
    LaunchedEffect(locationTracker) {
        locationTracker?.location?.collect { location ->
            userLocation = location
        }
    }

    // Cleanup
    DisposableEffect(Unit) {
        onDispose {
            locationTracker?.stop()
        }
    }

    // Search function
    suspend fun searchLocations(query: String) {
        if (!dbInitialized || query.length < 2) {
            locationResults = emptyList()
            return
        }

        isSearching = true
        locationResults = LocationDatabase.searchLocations(
            query = query,
            context = context,
            type = null, // Search all types
            district = selectedDistrict, // Constrain to selected district if available
            lat = userLocation?.latitude,
            lng = userLocation?.longitude,
            radius = 10.0, // 10km radius
            limit = 20
        )
        isSearching = false
    }

    Column(modifier = modifier) {
        // Show district selector if no location permission
        if (!hasLocationPermission && selectedDistrict == null) {
            SearchableDropdown(
                value = selectedDistrict ?: "",
                isConfirmed = selectedDistrict != null,
                items = districts,
                itemToString = { it.displayName ?: it.name },
                label = "Chagua Wilaya",
                placeholder = "Andika au chagua wilaya...",
                focusManager = focusManager,
                onValueChange = { value, confirmed ->
                    if (confirmed) {
                        // Find the selected district
                        val district = districts.find {
                            it.displayName == value || it.name == value
                        }
                        selectedDistrict = district?.name
                    }
                }
            )

            if (selectedDistrict != null) {
                Spacer(Modifier.height(12.dp))
            }
        }

        // Show address field once we have location OR district selected
        if (hasLocationPermission || selectedDistrict != null) {
            SearchableDropdown(
                value = address,
                isConfirmed = isConfirmed,
                items = locationResults,
                itemToString = { it.displayName ?: it.name },
                label = "Anwani ya Biashara",
                placeholder = if (hasLocationPermission) {
                    "Tafuta eneo lako..."
                } else {
                    "Tafuta eneo katika ${selectedDistrict}..."
                },
                focusManager = focusManager,
                onValueChange = { value, confirmed ->
                    onAddressChange(value, confirmed)

                    // Search as user types (if not confirmed)
                    if (!confirmed) {
                        scope.launch {
                            searchLocations(value)
                        }
                    }
                },
                showSearchIcon = true,
                enableFuzzySearch = true,
                highlightMatches = true,
                maxHeight = 280.dp
            )

            // Show helpful text about location
            if (hasLocationPermission && userLocation != null) {
                Text(
                    text = "Inaonyesha maeneo karibu na wewe",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp)
                )
            } else if (selectedDistrict != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Wilaya: $selectedDistrict",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    TextButton(
                        onClick = {
                            selectedDistrict = null
                            showDistrictSelector = true
                            onAddressChange("", false)
                        },
                        modifier = Modifier.height(24.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = "Badilisha",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}
