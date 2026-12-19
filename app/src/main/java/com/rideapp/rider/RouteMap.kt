package com.rideapp.rider

import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource

/** Light, clean map style (Apple Maps jaisa look). Bina API key ke. */
private const val STYLE_URL = "https://tiles.openfreemap.org/styles/positron"

private const val ROUTE_SRC = "route-src"
private const val ORIGIN_SRC = "origin-src"
private const val DEST_SRC = "dest-src"
private const val EMPTY_FC = """{"type":"FeatureCollection","features":[]}"""

private const val VIOLET_HEX = "#7C3AED"
private const val PINK_HEX = "#EC3B93"

/**
 * Real map: origin se destination tak route, origin/destination ke dots.
 * Padding (px) se sheet ke neeche ka hissa camera ke bahar rehta hai.
 */
@Composable
fun RouteMap(
    origin: GeoPoint,
    destination: GeoPoint,
    path: List<GeoPoint>,
    topPaddingPx: Int,
    bottomPaddingPx: Int,
    recenterTick: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context).apply { onCreate(null) }
    }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }

    // Lifecycle ko MapView ke saath sync rakho (crash aur leak se bachne ke liye)
    DisposableEffect(lifecycleOwner, mapView) {
        var started = false
        var resumed = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    if (!started) {
                        started = true
                        mapView.onStart()
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (!resumed) {
                        resumed = true
                        mapView.onResume()
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    if (resumed) {
                        resumed = false
                        mapView.onPause()
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    if (started) {
                        started = false
                        mapView.onStop()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (resumed) mapView.onPause()
            if (started) mapView.onStop()
            mapView.onDestroy()
        }
    }

    // Map aur style sirf ek baar load hote hain
    LaunchedEffect(mapView) {
        mapView.getMapAsync { m ->
            map = m
            m.uiSettings.isCompassEnabled = false
            m.uiSettings.isRotateGesturesEnabled = false
            m.setStyle(STYLE_URL) { loaded ->
                addRouteLayers(loaded)
                style = loaded
            }
        }
    }

    // Route aur dots ka data update
    LaunchedEffect(style, origin, destination, path) {
        val s = style ?: return@LaunchedEffect
        val line = if (path.size >= 2) path else listOf(origin, destination)
        s.getSourceAs<GeoJsonSource>(ROUTE_SRC)?.setGeoJson(lineJson(line))
        s.getSourceAs<GeoJsonSource>(ORIGIN_SRC)?.setGeoJson(pointJson(origin))
        s.getSourceAs<GeoJsonSource>(DEST_SRC)?.setGeoJson(pointJson(destination))
    }

    // Camera: route fit karo, sheet ke upar wali jagah ka padding rakho
    LaunchedEffect(style, map, path, topPaddingPx, bottomPaddingPx, recenterTick) {
        val m = map ?: return@LaunchedEffect
        if (style == null) return@LaunchedEffect
        val pts = if (path.size >= 2) path else listOf(origin, destination)
        val builder = LatLngBounds.Builder()
        pts.forEach { builder.include(LatLng(it.lat, it.lng)) }
        m.animateCamera(
            CameraUpdateFactory.newLatLngBounds(
                builder.build(),
                96,
                topPaddingPx,
                96,
                bottomPaddingPx
            ),
            900
        )
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

private fun addRouteLayers(style: Style) {
    style.addSource(GeoJsonSource(ROUTE_SRC, EMPTY_FC))
    style.addSource(GeoJsonSource(ORIGIN_SRC, EMPTY_FC))
    style.addSource(GeoJsonSource(DEST_SRC, EMPTY_FC))

    // Route ke neeche safed border (Apple jaisa clean look)
    style.addLayer(
        LineLayer("route-casing", ROUTE_SRC).withProperties(
            PropertyFactory.lineColor(AndroidColor.WHITE),
            PropertyFactory.lineWidth(10f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
        )
    )
    style.addLayer(
        LineLayer("route-line", ROUTE_SRC).withProperties(
            PropertyFactory.lineColor(AndroidColor.parseColor(VIOLET_HEX)),
            PropertyFactory.lineWidth(5.5f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
        )
    )

    // Origin: halka pulse jaisa halo + dot
    style.addLayer(
        CircleLayer("origin-halo", ORIGIN_SRC).withProperties(
            PropertyFactory.circleRadius(18f),
            PropertyFactory.circleColor(AndroidColor.parseColor(VIOLET_HEX)),
            PropertyFactory.circleOpacity(0.18f)
        )
    )
    style.addLayer(
        CircleLayer("origin-dot", ORIGIN_SRC).withProperties(
            PropertyFactory.circleRadius(7f),
            PropertyFactory.circleColor(AndroidColor.parseColor(VIOLET_HEX)),
            PropertyFactory.circleStrokeWidth(3f),
            PropertyFactory.circleStrokeColor(AndroidColor.WHITE)
        )
    )

    // Destination: pink pin dot
    style.addLayer(
        CircleLayer("dest-dot", DEST_SRC).withProperties(
            PropertyFactory.circleRadius(9f),
            PropertyFactory.circleColor(AndroidColor.parseColor(PINK_HEX)),
            PropertyFactory.circleStrokeWidth(3f),
            PropertyFactory.circleStrokeColor(AndroidColor.WHITE)
        )
    )
}

private fun lineJson(points: List<GeoPoint>): String {
    val coords = points.joinToString(",") { "[${it.lng},${it.lat}]" }
    return """{"type":"Feature","properties":{},"geometry":{"type":"LineString","coordinates":[$coords]}}"""
}

private fun pointJson(p: GeoPoint): String =
    """{"type":"Feature","properties":{},"geometry":{"type":"Point","coordinates":[${p.lng},${p.lat}]}}"""
