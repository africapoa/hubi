package com.africapoa.hubi.ui.screens

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import com.africapoa.hubi.ui.components.FilterSheet
import com.africapoa.hubi.ui.components.SearchBarCard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.location.LocationTracker
import com.africapoa.hubi.ui.theme.LightBlue400
import com.africapoa.hubi.data.routing.OpenRouteService
import com.africapoa.hubi.ui.map.MapLibreBackground
import com.africapoa.hubi.ui.map.ProviderMapCard
import com.africapoa.hubi.ui.map.RouteDistanceBadge
import com.africapoa.hubi.ui.map.buildStraightLine
import com.africapoa.hubi.ui.map.calculateRouteDistance
import com.africapoa.hubi.ui.map.checkLocationPermission
import com.africapoa.hubi.ui.map.estimateTravelTime
import com.africapoa.hubi.ui.map.launchDialer
import com.africapoa.hubi.ui.map.REQUIRED_LOCATION_PERMISSIONS
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.geojson.LineString

/**
 * MapScreen - Main map view for discovering providers.
 *
 * Responsibilities:
 * - Screen composition and layout
 * - State management
 * - User interactions
 *
 * Delegates to:
 * - MapRenderer.kt: Map rendering and lifecycle
 * - MapLayers.kt: Layer management
 * - MapComponents.kt: UI components
 * - MapUtils.kt: Utility functions
 */

private data class RouteRequestKey(
    val providerId: String,
    val userLatBucket: Double,
    val userLngBucket: Double
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    providers: List<ServiceProvider>,
    onBack: () -> Unit,
    onProviderSelected: (ServiceProvider) -> Unit,
    onBookProvider: (ServiceProvider) -> Unit = {},
    initialSelectedProviderId: String? = null,
    areaName: String? = null,
    onBottomNavigation: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedProviderId by rememberSaveable(initialSelectedProviderId) {
        mutableStateOf<String?>(initialSelectedProviderId)
    }
    var showDetailSheet by rememberSaveable { mutableStateOf(false) }
    var sheetExpanded by rememberSaveable { mutableStateOf(false) }
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var selectedCategories by rememberSaveable { mutableStateOf<Set<String>>(emptySet()) }

    val locationTracker = remember {
        Log.d("MapScreen", "Creating LocationTracker")
        LocationTracker(context)
    }
    val userLocation by locationTracker.location.collectAsState()
    val directionsService = remember { OpenRouteService() }
    var mapInstance by remember { mutableStateOf<MapLibreMap?>(null) }

    LaunchedEffect(userLocation) {
        Log.d("MapScreen", "User location changed: $userLocation")
    }

    var hasLocationPermission by remember {
        val hasPermission = checkLocationPermission(context)
        Log.d("MapScreen", "Initial permission check: $hasPermission")
        mutableStateOf(hasPermission)
    }
    var routeGeometry by remember { mutableStateOf<LineString?>(null) }
    var isPlaceholderRoute by remember { mutableStateOf(false) }
    var lastSuccessfulRoute by remember { mutableStateOf<LineString?>(null) }
    var lastRouteRequestKey by remember { mutableStateOf<RouteRequestKey?>(null) }
    var routeDistance by remember { mutableStateOf<Double?>(null) }
    var routeDuration by remember { mutableStateOf<Int?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions.any { it.value }
        hasLocationPermission = granted || checkLocationPermission(context)
    }

    DisposableEffect(locationTracker) {
        onDispose { locationTracker.stop() }
    }

    // Request permissions on first load if not granted
    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            Log.d("MapScreen", "Requesting location permissions...")
            permissionLauncher.launch(REQUIRED_LOCATION_PERMISSIONS)
        }
    }

    LaunchedEffect(hasLocationPermission) {
        Log.d("MapScreen", "Permission check: hasLocationPermission=$hasLocationPermission")
        if (hasLocationPermission) {
            Log.d("MapScreen", "Starting location tracker...")
            locationTracker.start()
        } else {
            Log.d("MapScreen", "Stopping location tracker (no permission)")
            locationTracker.stop()
        }
    }

    BackHandler(onBack = onBack)

    val selectedProvider = providers.firstOrNull { it.id == selectedProviderId }

    // Extract unique categories for filtering
    val categories = remember(providers) {
        providers.map { it.category }.distinct().sorted()
    }

    // Filter providers based on search query and category
    val filteredProviders = remember(providers, searchQuery, selectedCategories) {
        providers.filter { provider ->
            val matchesSearch = if (searchQuery.isBlank()) {
                true
            } else {
                provider.name.contains(searchQuery, ignoreCase = true) ||
                provider.category.contains(searchQuery, ignoreCase = true) ||
                provider.subServices.any { it.name.contains(searchQuery, ignoreCase = true) }
            }
            val matchesCategory = selectedCategories.isEmpty() || selectedCategories.contains(provider.category)
            matchesSearch && matchesCategory
        }
    }

    // Fetch route when provider is selected
    LaunchedEffect(userLocation, selectedProviderId, providers) {
        val provider = providers.firstOrNull { it.id == selectedProviderId }
        if (provider == null) {
            Log.d("MapScreen", "No provider selected, clearing route")
            routeGeometry = null
            isPlaceholderRoute = false
            routeDistance = null
            routeDuration = null
            showDetailSheet = false
            return@LaunchedEffect
        }
        if (provider.latitude == null || provider.longitude == null) {
            Log.w("MapScreen", "Provider ${provider.id} has no coordinates")
            routeGeometry = null
            isPlaceholderRoute = false
            routeDistance = null
            routeDuration = null
            return@LaunchedEffect
        }
        val currentUserLocation = userLocation
        if (currentUserLocation == null) {
            Log.d("MapScreen", "User location unavailable, cannot fetch route")
            routeGeometry = null
            isPlaceholderRoute = false
            routeDistance = null
            routeDuration = null
            return@LaunchedEffect
        }

        // Show straight line placeholder immediately for instant feedback
        val straightLine = buildStraightLine(currentUserLocation, provider)
        if (straightLine != null) {
            routeGeometry = straightLine
            isPlaceholderRoute = true
            routeDistance = calculateRouteDistance(straightLine)
            routeDuration = routeDistance?.let { estimateTravelTime(it) }
            Log.d("MapScreen", "Showing placeholder straight line")
        }
        val orsApiKey = BuildConfig.ORS_API_KEY
        if (orsApiKey.isBlank()) {
            Log.d("MapScreen", "No ORS_API_KEY, keeping straight line")
            // Placeholder already shown above, just keep it
            return@LaunchedEffect
        }
        Log.d("MapScreen", "Fetching real route from ORS for provider ${provider.id}")
        val requestKey = RouteRequestKey(
            providerId = provider.id,
            userLatBucket = (currentUserLocation.latitude * 10000).toInt() / 10000.0,
            userLngBucket = (currentUserLocation.longitude * 10000).toInt() / 10000.0
        )
        if (requestKey == lastRouteRequestKey && !isPlaceholderRoute) {
            Log.d("MapScreen", "Real route already cached for this location")
            return@LaunchedEffect
        }
        lastRouteRequestKey = requestKey
        val route = directionsService.fetchRoute(
            apiKey = orsApiKey,
            origin = currentUserLocation,
            destination = LatLng(provider.latitude, provider.longitude)
        )
        if (route != null) {
            Log.d("MapScreen", "Real route received with ${route.coordinates().size} points")
            routeGeometry = route
            isPlaceholderRoute = false
            lastSuccessfulRoute = route
            routeDistance = calculateRouteDistance(route)
            routeDuration = routeDistance?.let { estimateTravelTime(it) }
            Log.d("MapScreen", "Route distance: ${routeDistance?.let { "%.2f km".format(it / 1000) }} duration: $routeDuration min")
        } else {
            Log.w("MapScreen", "Route fetch failed, keeping placeholder")
            // Keep the placeholder that's already showing
        }
    }

    val styleUrl = remember(BuildConfig.MAPTILER_API_KEY) {
        BuildConfig.MAPTILER_API_KEY.takeIf { it.isNotBlank() }?.let { key ->
            "https://api.maptiler.com/maps/streets-v2/style.json?key=$key"
        } ?: run {
            Log.w("MapScreen", "MAPTILER_API_KEY missing, falling back to demo tiles.")
            "https://demotiles.maplibre.org/style.json"
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            MapLibreBackground(
                providers = filteredProviders,
                selectedProviderId = selectedProviderId,
                userLocation = userLocation,
                routeGeometry = routeGeometry,
                isPlaceholderRoute = isPlaceholderRoute,
                onMarkerSelected = { provider ->
                    if (selectedProviderId == provider.id) {
                        // Tapping already selected marker opens detail sheet
                        Log.d("MapScreen", "Opening detail sheet for selected provider")
                        showDetailSheet = true
                    } else {
                        // Tapping new marker shows route
                        selectedProviderId = provider.id
                    }
                },
                onMapReady = { map -> mapInstance = map },
                styleUrl = styleUrl,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Location permission is handled by the system prompt
        // No need for overlay since map works without explicit user location

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            LightBlue400.copy(alpha = 0.8f),
                            Color.Transparent
                        )
                    )
                )
        )

        TopAppBar(
            title = {
                Text(
                    areaName?.let { "Karibu na $it" } ?: "Ramani",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Rudi",
                        tint = Color.White
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent
            )
        )

        // Distance badge chip (shows route info when route is present)
        AnimatedVisibility(
            visible = routeGeometry != null && routeDistance != null && !showDetailSheet,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 80.dp) // Below TopAppBar
        ) {
            RouteDistanceBadge(
                distanceKm = routeDistance?.div(1000) ?: 0.0,
                durationMin = routeDuration ?: 0
            )
        }

        // Top dropdown sheet for selected provider details (now AFTER TopAppBar to be on top)
        AnimatedVisibility(
            visible = showDetailSheet && selectedProvider != null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            selectedProvider?.let { provider ->
                ProviderDetailSheet(
                    provider = provider,
                    onDismiss = {
                        Log.d("MapScreen", "Dismissing sheet")
                        showDetailSheet = false
                        selectedProviderId = null
                    },
                    onNavigate = {
                        // Launch external navigation
                        val uri = Uri.parse("geo:0,0?q=${provider.latitude},${provider.longitude}(${provider.name})")
                        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                            setPackage("com.google.android.apps.maps")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(intent) }
                            .onFailure {
                                // Fallback without Google Maps package
                                val fallbackIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(fallbackIntent)
                            }
                    },
                    onViewProfile = { onProviderSelected(provider) },
                    onCall = { launchDialer(context, provider.phoneNumber.orEmpty()) },
                    onBook = { onBookProvider(provider) },
                    onShare = {
                        val deepLink = "https://hubi.co.tz/provider/${provider.id}"
                        val shareText = "Angalia mtoa huduma huyu kwenye Hubi: ${provider.name}\n$deepLink"
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Shiriki kupitia"))
                    }
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FloatingActionButton(
                onClick = {
                    userLocation?.let { location ->
                        mapInstance?.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(
                                LatLng(location.latitude, location.longitude),
                                15.0
                            )
                        )
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = "Mahali pangu")
            }

            FloatingActionButton(
                onClick = { showFilters = !showFilters },
                containerColor = if (selectedCategories.isNotEmpty()) MaterialTheme.colorScheme.primary else Color.White,
                contentColor = if (selectedCategories.isNotEmpty()) Color.White else MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Tune, contentDescription = "Vichujio")
            }

            FloatingActionButton(
                onClick = { showSearchBar = !showSearchBar },
                containerColor = if (searchQuery.isNotBlank()) MaterialTheme.colorScheme.primary else Color.White,
                contentColor = if (searchQuery.isNotBlank()) Color.White else MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Search, contentDescription = "Tafuta")
            }
        }

        // Search bar
        AnimatedVisibility(
            visible = showSearchBar,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 70.dp)
        ) {
            SearchBarCard(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "Tafuta huduma au mtoa huduma...",
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // Filter sheet
        FilterSheet(
            visible = showFilters,
            categories = categories,
            selectedCategories = selectedCategories,
            onSelectionChange = { selectedCategories = it },
            onDismiss = { showFilters = false }
        )

        Card(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White.copy(alpha = 0.95f)
            )
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(4.dp)
                            .background(
                                MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(2.dp)
                            )
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (sheetExpanded) "Watoa huduma (${filteredProviders.size})" else "Onyesha watoa huduma",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(onClick = { sheetExpanded = !sheetExpanded }) {
                        Icon(
                            imageVector = if (sheetExpanded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                            contentDescription = if (sheetExpanded) "Funga" else "Panua",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                AnimatedVisibility(
                    visible = sheetExpanded,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Watoa huduma wote",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )

                        providers.take(5).forEach { provider ->
                            ProviderMapCard(
                                provider = provider,
                                selected = provider.id == selectedProviderId,
                                onClick = {
                                    selectedProviderId = provider.id
                                    onProviderSelected(provider)
                                }
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                    }
                }

                AnimatedVisibility(
                    visible = !sheetExpanded,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    TextButton(
                        onClick = { sheetExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Text(
                            selectedProvider?.let { "${it.name} · gusa kupanua" }
                                ?: "${providers.size} watoa huduma",
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.align(Alignment.BottomCenter)) {
            BottomNavigationBar(selectedTab = 1, onTabSelected = onBottomNavigation)
        }
    }
}
