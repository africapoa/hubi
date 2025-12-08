package com.africapoa.hubi.ui.map

import android.graphics.Bitmap
import android.util.Log
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.layers.PropertyFactory.*
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import com.africapoa.hubi.ui.screens.ServiceProvider

/**
 * Map layer management - handles all MapLibre layer updates.
 * Extracted from MapScreen for single responsibility.
 */

// Layer and source IDs
const val PROVIDER_SOURCE_ID = "providers-source"
const val PROVIDER_LAYER_ID = "providers-layer"
const val PROVIDER_ICON_ID = "providers-icon"
const val PROVIDER_ID_PROPERTY = "provider_id"
const val PROVIDER_NAME_PROPERTY = "provider_name"
const val SELECTION_SOURCE_ID = "selection-source"
const val SELECTION_LAYER_ID = "selection-layer"
const val USER_LOCATION_SOURCE_ID = "user-location-source"
const val USER_LOCATION_LAYER_ID = "user-location-layer"
const val ROUTE_SOURCE_ID = "route-source"
const val ROUTE_LAYER_ID = "route-layer"
const val ROUTE_COLOR_HEX = "#FF9800"

private const val TAG = "MapLayers"

/**
 * Update provider markers on the map.
 */
fun updateProviderLayer(
    style: Style,
    providers: List<ServiceProvider>,
    markerBitmap: Bitmap
) {
    val features = providers.mapNotNull { provider ->
        val lat = provider.latitude
        val lng = provider.longitude
        if (lat != null && lng != null) {
            Feature.fromGeometry(Point.fromLngLat(lng, lat)).apply {
                addStringProperty(PROVIDER_ID_PROPERTY, provider.id)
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
        Log.w(TAG, "Provider layer skipped; style not ready", it)
    }
}

/**
 * Update selection indicator circle around selected provider.
 */
fun updateSelectionIndicator(
    style: Style,
    providers: List<ServiceProvider>,
    selectedProviderId: String?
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
                org.maplibre.android.style.layers.PropertyFactory.circleTranslate(arrayOf(0f, -12f))
            )
            if (style.getLayer(PROVIDER_LAYER_ID) != null) {
                style.addLayerBelow(layer, PROVIDER_LAYER_ID)
            } else {
                style.addLayer(layer)
            }
        }
    }.onFailure {
        Log.w(TAG, "Selection indicator skipped; style not ready", it)
    }
}

/**
 * Update user location marker (blue dot).
 */
fun updateUserLocationMarker(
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
                org.maplibre.android.style.layers.PropertyFactory.circleColor("#4285F4"),
                org.maplibre.android.style.layers.PropertyFactory.circleOpacity(1.0f),
                org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth(3f),
                org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor("#FFFFFF"),
                org.maplibre.android.style.layers.PropertyFactory.circleStrokeOpacity(1.0f)
            )
            style.addLayer(layer)
        }
    }.onFailure {
        Log.w(TAG, "User location marker skipped; style not ready", it)
    }
}

/**
 * Update route layer (line from user to provider).
 */
fun updateRouteLayer(
    style: Style,
    routeGeometry: LineString?,
    isPlaceholder: Boolean = false
) {
    val featureCollection = routeGeometry?.let {
        FeatureCollection.fromFeature(Feature.fromGeometry(it))
    } ?: FeatureCollection.fromFeatures(arrayOf())

    val routeColor = if (isPlaceholder) "#FFCC80" else ROUTE_COLOR_HEX
    val routeOpacity = if (isPlaceholder) 0.5f else 1.0f

    runCatching {
        val source = style.getSourceAs<GeoJsonSource>(ROUTE_SOURCE_ID)
            ?: GeoJsonSource(ROUTE_SOURCE_ID, featureCollection).also {
                style.addSource(it)
            }
        source.setGeoJson(featureCollection)

        val existingLayer = style.getLayerAs<org.maplibre.android.style.layers.LineLayer>(ROUTE_LAYER_ID)
        if (existingLayer != null) {
            existingLayer.setProperties(
                org.maplibre.android.style.layers.PropertyFactory.lineColor(routeColor),
                org.maplibre.android.style.layers.PropertyFactory.lineOpacity(routeOpacity)
            )
        } else {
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
        Log.w(TAG, "Route layer skipped; style not ready", it)
    }
}

/**
 * Update camera position based on selected provider or provider average.
 */
fun updateCamera(
    map: MapLibreMap,
    providers: List<ServiceProvider>,
    selectedProviderId: String?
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

/**
 * Calculate average coordinate from a list of providers.
 */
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
