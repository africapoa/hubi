package com.africapoa.hubi.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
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
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.MiscellaneousServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import coil.compose.AsyncImage
import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.R
import com.africapoa.hubi.location.LocationTracker
import com.africapoa.hubi.ui.theme.LightBlue400
import com.africapoa.hubi.data.routing.OpenRouteService
import org.maplibre.geojson.LineString
import org.maplibre.android.MapLibre
import org.maplibre.android.WellKnownTileServer
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.iconAnchor
import org.maplibre.android.style.layers.PropertyFactory.iconIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.PropertyFactory.iconSize
import org.maplibre.android.style.layers.PropertyFactory.textAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.textAnchor
import org.maplibre.android.style.layers.PropertyFactory.textColor
import org.maplibre.android.style.layers.PropertyFactory.textField
import org.maplibre.android.style.layers.PropertyFactory.textHaloColor
import org.maplibre.android.style.layers.PropertyFactory.textHaloWidth
import org.maplibre.android.style.layers.PropertyFactory.textOffset
import org.maplibre.android.style.layers.PropertyFactory.textSize
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

private const val PROVIDER_SOURCE_ID = "providers-source"
private const val PROVIDER_LAYER_ID = "providers-layer"
private const val PROVIDER_ICON_ID = "providers-icon"
private const val PROVIDER_ID_PROPERTY = "provider_id"
private const val PROVIDER_NAME_PROPERTY = "provider_name"
private const val ROUTE_SOURCE_ID = "route-source"
private const val ROUTE_LAYER_ID = "route-layer"
private const val ROUTE_COLOR_HEX = "#FF9800"

private data class RouteRequestKey(
    val providerId: Int,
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
    initialSelectedProviderId: Int? = null,
    areaName: String? = null,
    onBottomNavigation: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedProviderId by rememberSaveable(initialSelectedProviderId) {
        mutableStateOf<Int?>(initialSelectedProviderId)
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
                TopProviderDetailSheet(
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
                    onBook = { onBookProvider(provider) }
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
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                TextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Tafuta huduma au mtoa huduma...") },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Futa")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    singleLine = true
                )
            }
        }

        // Filter sheet
        if (showFilters) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable { showFilters = false }
            )
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.5f)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Drag handle
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(4.dp)
                                .background(
                                    Color.Gray.copy(alpha = 0.3f),
                                    RoundedCornerShape(2.dp)
                                )
                        )
                    }

                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Chagua aina ya huduma",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { showFilters = false }) {
                            Icon(
                                if (selectedCategories.isNotEmpty()) Icons.Default.Check else Icons.Default.Close,
                                contentDescription = if (selectedCategories.isNotEmpty()) "Tekeleza" else "Funga",
                                tint = if (selectedCategories.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Scrollable categories
                    val categories = remember(providers) {
                        providers.map { it.category }.distinct().sorted()
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        // "All" option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedCategories = emptySet()
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = selectedCategories.isEmpty(),
                                onCheckedChange = {
                                    selectedCategories = emptySet()
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Zote",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (selectedCategories.isEmpty()) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Color.Gray.copy(alpha = 0.2f))
                        )

                        // Category options
                        categories.forEach { category ->
                            val isSelected = selectedCategories.contains(category)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedCategories = if (isSelected) {
                                            selectedCategories - category
                                        } else {
                                            selectedCategories + category
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        selectedCategories = if (checked) {
                                            selectedCategories + category
                                        } else {
                                            selectedCategories - category
                                        }
                                    }
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    category,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(Color.Gray.copy(alpha = 0.2f))
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }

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
                            ServiceOnMapCardEnhanced(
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

@Composable
private fun MapLibreBackground(
    providers: List<ServiceProvider>,
    selectedProviderId: Int?,
    userLocation: LatLng?,
    routeGeometry: LineString?,
    isPlaceholderRoute: Boolean,
    onMarkerSelected: (ServiceProvider) -> Unit,
    onMapReady: (MapLibreMap) -> Unit = {},
    styleUrl: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mapView = rememberMapViewWithLifecycle()
    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var currentStyle by remember { mutableStateOf<Style?>(null) }
    val markerBitmap = remember {
        val drawable = ContextCompat.getDrawable(context, R.drawable.hubi)
        bitmapFromDrawable(context, drawable)
    }

    AndroidView(
        modifier = modifier,
        factory = { mapView }
    ) { view ->
        view.getMapAsync { map ->
            mapLibreMap = map
            onMapReady(map)
            map.setStyle(Style.Builder().fromUri(styleUrl)) { loadedStyle ->
                currentStyle = loadedStyle
                markerBitmap?.let {
                    updateProviderLayer(loadedStyle, providers, it)
                }
            }
        }
    }

    DisposableEffect(currentStyle, providers, markerBitmap) {
        val style = currentStyle ?: return@DisposableEffect onDispose { }
        markerBitmap?.let {
            updateProviderLayer(style, providers, it)
        }
        onDispose { }
    }

    LaunchedEffect(currentStyle, selectedProviderId, providers) {
        val style = currentStyle ?: return@LaunchedEffect
        updateSelectionIndicator(style, providers, selectedProviderId)
    }

    LaunchedEffect(currentStyle, userLocation) {
        val style = currentStyle ?: return@LaunchedEffect
        updateUserLocationMarker(style, userLocation)
    }

    LaunchedEffect(currentStyle, routeGeometry, isPlaceholderRoute) {
        val style = currentStyle ?: return@LaunchedEffect
        Log.d("MapScreen", "Updating route layer with geometry: ${routeGeometry?.coordinates()?.size} points, placeholder=$isPlaceholderRoute")
        updateRouteLayer(style, routeGeometry, isPlaceholderRoute)
    }

    DisposableEffect(mapLibreMap, providers, selectedProviderId) {
        val map = mapLibreMap ?: return@DisposableEffect onDispose { }
        updateCamera(map, providers, selectedProviderId)
        val listener = MapLibreMap.OnMapClickListener { point ->
            val screenPoint = map.projection.toScreenLocation(point)
            val features = map.queryRenderedFeatures(screenPoint, PROVIDER_LAYER_ID)
            val providerId = features.firstOrNull()
                ?.getNumberProperty(PROVIDER_ID_PROPERTY)
                ?.toInt()
            val provider = providers.firstOrNull { it.id == providerId }
            if (provider != null) {
                onMarkerSelected(provider)
                true
            } else {
                false
            }
        }
        map.addOnMapClickListener(listener)
        onDispose {
            map.removeOnMapClickListener(listener)
        }
    }
}

@Composable
private fun rememberMapViewWithLifecycle(): MapView {
    val context = LocalContext.current
    val mapView = remember {
        ensureMapLibreInitialized(context)
        MapView(context).apply {
            onCreate(null)
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) = mapView.onStart()
            override fun onResume(owner: LifecycleOwner) = mapView.onResume()
            override fun onPause(owner: LifecycleOwner) = mapView.onPause()
            override fun onStop(owner: LifecycleOwner) = mapView.onStop()
            override fun onDestroy(owner: LifecycleOwner) = mapView.onDestroy()
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    return mapView
}

private fun ensureMapLibreInitialized(context: Context) {
    if (MapLibre.hasInstance()) return
    val appContext = context.applicationContext
    val apiKey = BuildConfig.MAPTILER_API_KEY.takeIf { it.isNotBlank() }
    if (apiKey != null) {
        MapLibre.getInstance(appContext, apiKey, WellKnownTileServer.MapTiler)
    } else {
        MapLibre.getInstance(appContext)
    }
}

private fun updateProviderLayer(
    style: Style,
    providers: List<ServiceProvider>,
    markerBitmap: Bitmap
) {
    val features = providers.mapNotNull { provider ->
        val lat = provider.latitude
        val lng = provider.longitude
        if (lat != null && lng != null) {
            Feature.fromGeometry(Point.fromLngLat(lng, lat)).apply {
                addNumberProperty(PROVIDER_ID_PROPERTY, provider.id)
                addStringProperty(PROVIDER_NAME_PROPERTY, provider.name)
            }
        } else {
            null
        }
    }

    val featureCollection = FeatureCollection.fromFeatures(features)
    runCatching {
        style.addImage(PROVIDER_ICON_ID, markerBitmap)
        val source = style.getSourceAs<GeoJsonSource>(PROVIDER_SOURCE_ID)
            ?: GeoJsonSource(PROVIDER_SOURCE_ID, featureCollection).also {
                style.addSource(it)
            }
        source.setGeoJson(featureCollection)

        if (style.getLayer(PROVIDER_LAYER_ID) == null) {
            val layer = SymbolLayer(PROVIDER_LAYER_ID, PROVIDER_SOURCE_ID).withProperties(
                iconImage(PROVIDER_ICON_ID),
                iconAllowOverlap(true),
                iconIgnorePlacement(true),
                iconAnchor("bottom"),
                iconSize(0.5f),
                textField(Expression.get(PROVIDER_NAME_PROPERTY)),
                textSize(12f),
                textAnchor("top"),
                textOffset(arrayOf(0f, -0.6f)),
                textAllowOverlap(true),
                textColor("#FFFFFFFF"),
                textHaloColor("#B3000000"),
                textHaloWidth(1.5f)
            )
            style.addLayer(layer)
        }
    }.onFailure {
        Log.w("MapScreen", "Provider layer skipped; style not ready", it)
    }
}

private const val SELECTION_SOURCE_ID = "selection-source"
private const val SELECTION_LAYER_ID = "selection-layer"
private const val USER_LOCATION_SOURCE_ID = "user-location-source"
private const val USER_LOCATION_LAYER_ID = "user-location-layer"

private fun updateSelectionIndicator(
    style: Style,
    providers: List<ServiceProvider>,
    selectedProviderId: Int?
) {
    val selectedProvider = providers.firstOrNull { it.id == selectedProviderId }
    val feature = selectedProvider?.let { provider ->
        val lat = provider.latitude
        val lng = provider.longitude
        if (lat != null && lng != null) {
            Feature.fromGeometry(Point.fromLngLat(lng, lat))
        } else null
    }

    val featureCollection = if (feature != null) {
        FeatureCollection.fromFeature(feature)
    } else {
        FeatureCollection.fromFeatures(arrayOf())
    }

    runCatching {
        val source = style.getSourceAs<GeoJsonSource>(SELECTION_SOURCE_ID)
            ?: GeoJsonSource(SELECTION_SOURCE_ID, featureCollection).also {
                style.addSource(it)
            }
        source.setGeoJson(featureCollection)

        if (style.getLayer(SELECTION_LAYER_ID) == null) {
            val layer = org.maplibre.android.style.layers.CircleLayer(SELECTION_LAYER_ID, SELECTION_SOURCE_ID).withProperties(
                org.maplibre.android.style.layers.PropertyFactory.circleRadius(24f),
                org.maplibre.android.style.layers.PropertyFactory.circleColor("#FF9800"),
                org.maplibre.android.style.layers.PropertyFactory.circleOpacity(0.3f),
                org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth(3f),
                org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor("#FF9800"),
                org.maplibre.android.style.layers.PropertyFactory.circleStrokeOpacity(0.8f),
                // Offset circle upward to center around icon (icon is bottom-anchored)
                org.maplibre.android.style.layers.PropertyFactory.circleTranslate(arrayOf(0f, -12f))
            )
            // Add below provider layer so it shows behind the marker
            if (style.getLayer(PROVIDER_LAYER_ID) != null) {
                style.addLayerBelow(layer, PROVIDER_LAYER_ID)
            } else {
                style.addLayer(layer)
            }
        }
    }.onFailure {
        Log.w("MapScreen", "Selection indicator skipped; style not ready", it)
    }
}

private fun updateUserLocationMarker(
    style: Style,
    userLocation: LatLng?
) {
    val feature = userLocation?.let {
        Feature.fromGeometry(Point.fromLngLat(it.longitude, it.latitude))
    }

    val featureCollection = if (feature != null) {
        FeatureCollection.fromFeature(feature)
    } else {
        FeatureCollection.fromFeatures(arrayOf())
    }

    runCatching {
        val source = style.getSourceAs<GeoJsonSource>(USER_LOCATION_SOURCE_ID)
            ?: GeoJsonSource(USER_LOCATION_SOURCE_ID, featureCollection).also {
                style.addSource(it)
            }
        source.setGeoJson(featureCollection)

        if (style.getLayer(USER_LOCATION_LAYER_ID) == null) {
            val layer = org.maplibre.android.style.layers.CircleLayer(USER_LOCATION_LAYER_ID, USER_LOCATION_SOURCE_ID).withProperties(
                org.maplibre.android.style.layers.PropertyFactory.circleRadius(10f),
                org.maplibre.android.style.layers.PropertyFactory.circleColor("#4285F4"), // Google Maps blue
                org.maplibre.android.style.layers.PropertyFactory.circleOpacity(1.0f),
                org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth(3f),
                org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor("#FFFFFF"),
                org.maplibre.android.style.layers.PropertyFactory.circleStrokeOpacity(1.0f)
            )
            // Add on top of everything else
            style.addLayer(layer)
        }
    }.onFailure {
        Log.w("MapScreen", "User location marker skipped; style not ready", it)
    }
}

private fun updateCamera(
    map: MapLibreMap,
    providers: List<ServiceProvider>,
    selectedProviderId: Int?
) {
    val target = providers.firstOrNull { it.id == selectedProviderId }
        ?.let { provider ->
            provider.latitude?.let { lat ->
                provider.longitude?.let { lng ->
                    LatLng(lat, lng)
                }
            }
        } ?: averageCoordinate(providers)?.let { (lat, lng) -> LatLng(lat, lng) }

    val latLng = target ?: return
    val zoom = if (selectedProviderId != null) 14.0 else 12.0
    val position = CameraPosition.Builder()
        .target(latLng)
        .zoom(zoom)
        .build()
    map.animateCamera(CameraUpdateFactory.newCameraPosition(position))
}

private fun averageCoordinate(providers: List<ServiceProvider>): Pair<Double, Double>? {
    val coords = providers.mapNotNull { provider ->
        val lat = provider.latitude
        val lng = provider.longitude
        if (lat != null && lng != null) lat to lng else null
    }
    if (coords.isEmpty()) return null
    val latAvg = coords.sumOf { it.first } / coords.size
    val lngAvg = coords.sumOf { it.second } / coords.size
    return latAvg to lngAvg
}

private fun bitmapFromDrawable(
    context: Context,
    drawable: Drawable?,
    sizeDp: Float = 36f
): Bitmap? {
    drawable ?: return null
    val density = context.resources.displayMetrics.density
    val sizePx = (sizeDp * density).toInt().coerceAtLeast(24)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
}

private fun checkLocationPermission(context: Context): Boolean {
    val fineResult = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    )
    val coarseResult = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )
    val fineGranted = fineResult == PackageManager.PERMISSION_GRANTED
    val coarseGranted = coarseResult == PackageManager.PERMISSION_GRANTED

    Log.d("MapScreen", "checkLocationPermission: FINE=$fineResult (granted=$fineGranted), COARSE=$coarseResult (granted=$coarseGranted)")
    return fineGranted || coarseGranted
}

private val REQUIRED_LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION
)

@Composable
private fun RouteDistanceBadge(
    distanceKm: Double,
    durationMin: Int
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Distance and time badge
        Card(
            modifier = Modifier.padding(horizontal = 16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Navigation,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "%.1f km".format(distanceKm),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = " · ",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f)
                )
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "$durationMin min",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        // Tap hint chip
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFFF9800).copy(alpha = 0.9f),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Place,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Bofya duara kwa maelezo",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun TopProviderDetailSheet(
    provider: ServiceProvider,
    onDismiss: () -> Unit,
    onNavigate: () -> Unit,
    onViewProfile: () -> Unit,
    onCall: () -> Unit,
    onBook: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 0.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        shape = RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp, bottomStart = 24.dp, bottomEnd = 24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Close button at 16dp from top
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-4).dp),
                contentAlignment = Alignment.TopEnd
            ) {
                IconButton(
                    onClick = {
                        Log.d("MapScreen", "Close button clicked")
                        onDismiss()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .offset(x = 8.dp)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Funga",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Header with image and name
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = provider.imageUrl,
                    contentDescription = provider.name,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                    error = painterResource(R.drawable.hubi),
                    placeholder = painterResource(R.drawable.hubi)
                )

                Spacer(Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = provider.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2
                    )
                    Text(
                        text = provider.category,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            androidx.compose.material3.HorizontalDivider()
            Spacer(Modifier.height(16.dp))

            // Info rows
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Rating
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFFFFA000),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "${provider.rating}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Distance
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Place,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = String.format("%.1f km", provider.distanceKm),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Travel time
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "${provider.travelTimeMinutes} dak",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Status and Since
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (provider.isOpenNow)
                            MaterialTheme.colorScheme.primaryContainer
                        else
                            MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = if (provider.isOpenNow) "Wazi Sasa" else "Imefungwa",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (provider.isOpenNow)
                                MaterialTheme.colorScheme.onPrimaryContainer
                            else
                                MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }

                Text(
                    text = "Tangu ${provider.since}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Sub-services section
            if (provider.subServices.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                androidx.compose.material3.HorizontalDivider()
                Spacer(Modifier.height(16.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.MiscellaneousServices,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Huduma Zinazopatikana (${provider.subServices.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Add padding only to services section to avoid FAB overlap
                Column(
                    modifier = Modifier.padding(end = 70.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    provider.subServices.forEach { subService ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = subService.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (!subService.duration.isNullOrBlank()) {
                                            Text(
                                                text = subService.duration,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (!subService.availableFrom.isNullOrBlank() && !subService.availableTo.isNullOrBlank()) {
                                            Text("•", style = MaterialTheme.typography.bodySmall)
                                            Text(
                                                text = "${subService.availableFrom}-${subService.availableTo}",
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
                }
            }

            Spacer(Modifier.height(20.dp))

            // Action buttons - first row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 70.dp), // Add padding to avoid FAB overlap
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onBook,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.EventAvailable,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Miadi",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onViewProfile,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.MiscellaneousServices,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Wasifu",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Action buttons - second row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 70.dp), // Add padding to avoid FAB overlap
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onNavigate,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Navigation,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Nenda",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp
                        )
                    }
                }

                OutlinedButton(
                    onClick = onCall,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    enabled = provider.phoneNumber?.isNotBlank() == true,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Phone,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Piga",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedProviderDetailCard(
    provider: ServiceProvider,
    onNavigate: () -> Unit,
    onCall: () -> Unit,
    onBook: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AsyncImage(
                    model = provider.imageUrl,
                    contentDescription = provider.name,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                    error = painterResource(R.drawable.hubi),
                    placeholder = painterResource(R.drawable.hubi)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = provider.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${provider.travelTimeMinutes} dakika · ${String.format("%.1f km", provider.distanceKm)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = provider.category,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (provider.subServices.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.MiscellaneousServices,
                                contentDescription = "Huduma",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${provider.subServices.size} huduma",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = if (provider.isOpenNow) "Wazi" else "Imefungwa",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (provider.isOpenNow)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.error
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onBook,
                    modifier = Modifier.weight(1f),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                ) {
                    Text("Weka nafasi")
                }

                FilledTonalButton(
                    onClick = onNavigate,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Default.Navigation,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Elekea")
                }

                OutlinedButton(
                    onClick = onCall,
                    modifier = Modifier.weight(1f),
                    enabled = provider.phoneNumber?.isNotBlank() == true
                ) {
                    Icon(
                        Icons.Default.Phone,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Piga")
                }
            }
        }
    }
}

@Composable
private fun ServiceOnMapCardEnhanced(
    provider: ServiceProvider,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (selected) 4.dp else 1.dp
        ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
            else
                Color.White
        ),
        border = if (selected)
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsyncImage(
                model = provider.imageUrl,
                contentDescription = provider.name,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop,
                error = painterResource(R.drawable.hubi),
                placeholder = painterResource(R.drawable.hubi)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = provider.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    text = "${provider.travelTimeMinutes} dakika · ${String.format("%.1f km", provider.distanceKm)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (provider.subServices.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.MiscellaneousServices,
                            contentDescription = "Huduma",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${provider.subServices.size} huduma",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Text(
                    text = if (provider.isOpenNow) "Wazi" else "Imefungwa",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (provider.isOpenNow)
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private fun launchDialer(context: Context, phoneNumber: String) {
    val sanitized = phoneNumber.trim()
    if (sanitized.isEmpty()) return
    val uri = Uri.parse("tel:${Uri.encode(sanitized)}")
    val intent = Intent(Intent.ACTION_DIAL, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

private fun updateRouteLayer(
    style: Style,
    routeGeometry: LineString?,
    isPlaceholder: Boolean = false
) {
    val featureCollection = routeGeometry?.let {
        FeatureCollection.fromFeature(Feature.fromGeometry(it))
    } ?: FeatureCollection.fromFeatures(arrayOf())

    // Use faint color for placeholder, vivid color for real route
    val routeColor = if (isPlaceholder) "#FFCC80" else ROUTE_COLOR_HEX  // Faint orange vs vivid orange
    val routeOpacity = if (isPlaceholder) 0.5f else 1.0f

    runCatching {
        val source = style.getSourceAs<GeoJsonSource>(ROUTE_SOURCE_ID)
            ?: GeoJsonSource(ROUTE_SOURCE_ID, featureCollection).also {
                style.addSource(it)
            }
        source.setGeoJson(featureCollection)

        val existingLayer = style.getLayerAs<org.maplibre.android.style.layers.LineLayer>(ROUTE_LAYER_ID)
        if (existingLayer != null) {
            // Update existing layer color and opacity
            existingLayer.setProperties(
                org.maplibre.android.style.layers.PropertyFactory.lineColor(routeColor),
                org.maplibre.android.style.layers.PropertyFactory.lineOpacity(routeOpacity)
            )
        } else {
            // Create new layer
            val layer = org.maplibre.android.style.layers.LineLayer(ROUTE_LAYER_ID, ROUTE_SOURCE_ID).withProperties(
                org.maplibre.android.style.layers.PropertyFactory.lineColor(routeColor),
                org.maplibre.android.style.layers.PropertyFactory.lineWidth(7f),
                org.maplibre.android.style.layers.PropertyFactory.lineOpacity(routeOpacity),
                org.maplibre.android.style.layers.PropertyFactory.lineCap("round"),
                org.maplibre.android.style.layers.PropertyFactory.lineJoin("round")
            )
            if (style.getLayer(PROVIDER_LAYER_ID) != null) {
                style.addLayerBelow(layer, PROVIDER_LAYER_ID)
            } else {
                style.addLayer(layer)
            }
        }
    }.onFailure {
        Log.w("MapScreen", "Route layer skipped; style not ready", it)
    }
}

private fun buildStraightLine(
    userLocation: LatLng,
    provider: ServiceProvider
): LineString? {
    val lat = provider.latitude ?: return null
    val lng = provider.longitude ?: return null
    val points = listOf(
        Point.fromLngLat(userLocation.longitude, userLocation.latitude),
        Point.fromLngLat(lng, lat)
    )
    return LineString.fromLngLats(points)
}

/**
 * Calculate total distance in meters from a LineString using Haversine formula
 */
private fun calculateRouteDistance(lineString: LineString): Double {
    val coordinates = lineString.coordinates()
    if (coordinates.size < 2) return 0.0

    var totalDistance = 0.0
    for (i in 0 until coordinates.size - 1) {
        val start = coordinates[i]
        val end = coordinates[i + 1]
        totalDistance += haversineDistance(
            start.latitude(), start.longitude(),
            end.latitude(), end.longitude()
        )
    }
    return totalDistance
}

/**
 * Haversine formula to calculate distance between two points in meters
 */
private fun haversineDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val R = 6371000.0 // Earth radius in meters
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
            kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
            kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
    val c = 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
    return R * c
}

/**
 * Estimate travel time in minutes based on distance (assumes average speed of 30 km/h in city)
 */
private fun estimateTravelTime(distanceMeters: Double): Int {
    val avgSpeedKmh = 30.0 // Average city driving speed
    val distanceKm = distanceMeters / 1000.0
    val hours = distanceKm / avgSpeedKmh
    return (hours * 60).toInt().coerceAtLeast(1)
}
