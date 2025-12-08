package com.africapoa.hubi.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.util.Log
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.africapoa.hubi.BuildConfig
import com.africapoa.hubi.R
import com.africapoa.hubi.ui.screens.ServiceProvider
import org.maplibre.android.MapLibre
import org.maplibre.android.WellKnownTileServer
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.geojson.LineString

/**
 * Map rendering composables - handles MapLibre view and lifecycle.
 * Extracted from MapScreen for single responsibility.
 */

private const val TAG = "MapRenderer"

/**
 * Main map background composable that renders the MapLibre map.
 */
@Composable
fun MapLibreBackground(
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
        Log.d(TAG, "Updating route layer with geometry: ${routeGeometry?.coordinates()?.size} points, placeholder=$isPlaceholderRoute")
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

/**
 * Remember a MapView with lifecycle management.
 */
@Composable
fun rememberMapViewWithLifecycle(): MapView {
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

/**
 * Ensure MapLibre is initialized with API key if available.
 */
fun ensureMapLibreInitialized(context: Context) {
    if (MapLibre.hasInstance()) return
    val appContext = context.applicationContext
    val apiKey = BuildConfig.MAPTILER_API_KEY.takeIf { it.isNotBlank() }
    if (apiKey != null) {
        MapLibre.getInstance(appContext, apiKey, WellKnownTileServer.MapTiler)
    } else {
        MapLibre.getInstance(appContext)
    }
}

/**
 * Convert a drawable to a bitmap for map markers.
 */
fun bitmapFromDrawable(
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
