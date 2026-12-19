package com.rideapp.rider

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume
import kotlin.math.roundToInt

data class GeoPoint(val lat: Double, val lng: Double)

data class RouteResult(val path: List<GeoPoint>, val distanceKm: Double, val durationMin: Int)

/** Location na mile to ye center use hoga (Pune) */
val FALLBACK_ORIGIN = GeoPoint(18.5204, 73.8567)

/** Destination: Pune Railway Station */
val RAILWAY_STATION = GeoPoint(18.5289, 73.8744)

/** Current GPS point. Permission ya location na ho to null. */
@SuppressLint("MissingPermission")
suspend fun currentGeoPoint(context: Context): GeoPoint? = withContext(Dispatchers.IO) {
    if (!Perms.locationGranted(context)) return@withContext null
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val last = listOf(
        LocationManager.GPS_PROVIDER,
        LocationManager.NETWORK_PROVIDER,
        LocationManager.PASSIVE_PROVIDER
    )
        .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
        .maxByOrNull { it.time }
    val loc = last ?: withTimeoutOrNull(8_000L) { oneShot(lm) }
    loc?.let { GeoPoint(it.latitude, it.longitude) }
}

@SuppressLint("MissingPermission")
private suspend fun oneShot(lm: LocationManager): Location? =
    suspendCancellableCoroutine { cont ->
        val provider = when {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> null
        }
        if (provider == null) {
            cont.resume(null)
            return@suspendCancellableCoroutine
        }
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                lm.removeUpdates(this)
                if (cont.isActive) cont.resume(location)
            }

            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        }
        cont.invokeOnCancellation { lm.removeUpdates(listener) }
        lm.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
    }

/** OSRM se driving route (real roads). Fail hone par null. */
suspend fun fetchRoute(from: GeoPoint, to: GeoPoint): RouteResult? = withContext(Dispatchers.IO) {
    runCatching {
        val url = URL(
            "https://router.project-osrm.org/route/v1/driving/" +
                "${from.lng},${from.lat};${to.lng},${to.lat}?overview=full&geometries=geojson"
        )
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 6_000
        conn.readTimeout = 6_000
        val body = try {
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
        val route = JSONObject(body).getJSONArray("routes").getJSONObject(0)
        val coords = route.getJSONObject("geometry").getJSONArray("coordinates")
        val path = List(coords.length()) { i ->
            val c = coords.getJSONArray(i)
            GeoPoint(c.getDouble(1), c.getDouble(0))
        }
        RouteResult(
            path = path,
            distanceKm = route.getDouble("distance") / 1000.0,
            durationMin = (route.getDouble("duration") / 60.0).roundToInt().coerceAtLeast(1)
        )
    }.getOrNull()
}

/** Seedha line wala fallback (internet ya route na mile to) */
fun straightRoute(from: GeoPoint, to: GeoPoint): RouteResult {
    val out = FloatArray(1)
    Location.distanceBetween(from.lat, from.lng, to.lat, to.lng, out)
    val km = out[0] / 1000.0
    return RouteResult(
        path = listOf(from, to),
        distanceKm = km,
        durationMin = (km / 0.4).roundToInt().coerceAtLeast(1)
    )
}
