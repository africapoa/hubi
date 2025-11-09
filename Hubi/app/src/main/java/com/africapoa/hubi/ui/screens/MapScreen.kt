package com.africapoa.hubi.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.R
import com.africapoa.hubi.ui.theme.HubiTheme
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    providers: List<ServiceProvider>,
    onBack: () -> Unit,
    onProviderSelected: (ServiceProvider) -> Unit,
    initialSelectedProviderId: Int? = null,
    areaName: String? = null,
    modifier: Modifier = Modifier
) {
    var selectedProviderId by rememberSaveable(initialSelectedProviderId) {
        mutableStateOf<Int?>(initialSelectedProviderId)
    }

    BackHandler(onBack = onBack)

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text(areaName?.let { "Nearby in $it" } ?: "Nearby on map") },
                actions = {
                    IconButton(onClick = { /* TODO filters */ }) {
                        Icon(Icons.Default.Tune, contentDescription = "Filters")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val styleUrl = remember(BuildConfig.MAPTILER_API_KEY) {
                BuildConfig.MAPTILER_API_KEY.takeIf { it.isNotBlank() }?.let { key ->
                    "https://api.maptiler.com/maps/streets-v2/style.json?key=$key"
                } ?: run {
                    Log.w("MapScreen", "MAPTILER_API_KEY missing, falling back to MapLibre demo tiles.")
                    "https://demotiles.maplibre.org/style.json"
                }
            }
            MapLibreBackground(
                providers = providers,
                selectedProviderId = selectedProviderId,
                onMarkerSelected = { provider ->
                    selectedProviderId = provider.id
                    onProviderSelected(provider)
                },
                styleUrl = styleUrl,
                modifier = Modifier.matchParentSize()
            )

            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                shape = RoundedCornerShape(12.dp),
                tonalElevation = 4.dp
            ) {
                Text(
                    text = "Coverage map",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                tonalElevation = 6.dp,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(providers, key = { it.id }) { provider ->
                        val selected = provider.id == selectedProviderId
                        ServiceOnMapCard(
                            provider = provider,
                            selected = selected,
                            onClick = {
                                selectedProviderId = provider.id
                                onProviderSelected(provider)
                            }
                        )
                    }
                    item { Spacer(Modifier.height(4.dp)) }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MapScreenPreview() {
    HubiTheme {
        MapScreen(
            providers = emptyList(),
            onBack = {},
            onProviderSelected = {}
        )
    }
}

@Composable
private fun StaticMapFallback(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.map_tanzania),
        contentDescription = "Map of Tanzania",
        modifier = modifier,
        contentScale = ContentScale.Crop
    )
}

@Composable
private fun MapLibreBackground(
    providers: List<ServiceProvider>,
    selectedProviderId: Int?,
    onMarkerSelected: (ServiceProvider) -> Unit,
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
            Log.d("MapScreen", "MapView acquired MapLibreMap instance.")
            mapLibreMap = map
            map.setStyle(Style.Builder().fromUri(styleUrl)) { loadedStyle ->
                Log.d("MapScreen", "MapLibre style loaded.")
                currentStyle = loadedStyle
                markerBitmap?.let {
                    updateProviderLayer(loadedStyle, providers, it)
                }
            }
        }
    }

    LaunchedEffect(currentStyle, providers, markerBitmap) {
        val style = currentStyle ?: return@LaunchedEffect
        Log.d("MapScreen", "Updating provider layer with ${providers.size} items.")
        markerBitmap?.let {
            updateProviderLayer(style, providers, it)
        }
    }

    LaunchedEffect(mapLibreMap, providers, selectedProviderId) {
        val map = mapLibreMap ?: return@LaunchedEffect
        Log.d("MapScreen", "Adjusting camera, selectedProviderId=$selectedProviderId.")
        updateCamera(map, providers, selectedProviderId)
    }

    DisposableEffect(mapLibreMap, providers) {
        val map = mapLibreMap ?: return@DisposableEffect onDispose {}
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
            override fun onStart(owner: LifecycleOwner) {
                mapView.onStart()
            }

            override fun onResume(owner: LifecycleOwner) {
                mapView.onResume()
            }

            override fun onPause(owner: LifecycleOwner) {
                mapView.onPause()
            }

            override fun onStop(owner: LifecycleOwner) {
                mapView.onStop()
            }

            override fun onDestroy(owner: LifecycleOwner) {
                mapView.onDestroy()
            }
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
        Log.d("MapScreen", "Initializing MapLibre with MapTiler key.")
        MapLibre.getInstance(appContext, apiKey, WellKnownTileServer.MapTiler)
    } else {
        Log.w("MapScreen", "MAPTILER_API_KEY is blank; initializing MapLibre without MapTiler presets.")
        MapLibre.getInstance(appContext)
    }
}

private fun updateProviderLayer(
    style: Style,
    providers: List<ServiceProvider>,
    markerBitmap: Bitmap
) {
    if (style.getImage(PROVIDER_ICON_ID) == null) {
        style.addImage(PROVIDER_ICON_ID, markerBitmap)
    } else {
        style.addImage(PROVIDER_ICON_ID, markerBitmap)
    }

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
        if (lat != null && lng != null) {
            lat to lng
        } else {
            null
        }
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
