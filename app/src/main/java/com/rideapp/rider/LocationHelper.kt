package com.rideapp.rider

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Current location se "City, State" nikalta hai (jaise "Pune, Maharashtra").
 * Location permission na ho ya location na mile to null.
 */
@SuppressLint("MissingPermission")
suspend fun currentCityName(context: Context): String? = withContext(Dispatchers.IO) {
    if (!Perms.locationGranted(context)) return@withContext null
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val loc = lastKnown(lm) ?: withTimeoutOrNull(12_000L) { oneShot(lm) } ?: return@withContext null
    cityLabel(context, loc.latitude, loc.longitude)
}

@SuppressLint("MissingPermission")
private fun lastKnown(lm: LocationManager): Location? =
    listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
        .maxByOrNull { it.time }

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

@Suppress("DEPRECATION")
private fun cityLabel(context: Context, lat: Double, lng: Double): String? {
    if (!Geocoder.isPresent()) return null
    val addr: Address = runCatching {
        Geocoder(context, Locale.getDefault()).getFromLocation(lat, lng, 1)?.firstOrNull()
    }.getOrNull() ?: return null
    val city = addr.locality ?: addr.subAdminArea
    return listOfNotNull(city, addr.adminArea).joinToString(", ").ifBlank { null }
}
