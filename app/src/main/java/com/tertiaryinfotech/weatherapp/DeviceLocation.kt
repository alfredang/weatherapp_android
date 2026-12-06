package com.tertiaryinfotech.weatherapp

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

/** Shared by the Weather and Nearby tabs. */
internal fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

private const val GOOD_ACCURACY_M = 50f
private const val TIMEOUT_MS = 10_000L
private const val MAX_AGE_MS = 2 * 60_000L

/** Age of a fix in milliseconds (elapsed-realtime based, so clock changes don't matter). */
private fun Location.ageMillis(): Long =
    (SystemClock.elapsedRealtimeNanos() - elapsedRealtimeNanos) / 1_000_000

/**
 * A fresh, high-accuracy (GPS) fix. Listens on every enabled provider at high
 * accuracy until a fix is within [GOOD_ACCURACY_M] metres or [TIMEOUT_MS] passes,
 * then returns the most accurate fix seen. A last-known fix is used only when it
 * is under two minutes old, so an old position from another place never shows.
 */
@SuppressLint("MissingPermission")   // callers gate on the runtime permission
internal suspend fun currentLocation(context: Context): Location? {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val providers = buildList {
        if (Build.VERSION.SDK_INT >= 31 &&
            lm.allProviders.contains(LocationManager.FUSED_PROVIDER)) {
            add(LocationManager.FUSED_PROVIDER)
        }
        if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) add(LocationManager.GPS_PROVIDER)
        if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) add(LocationManager.NETWORK_PROVIDER)
    }
    if (providers.isEmpty()) return null

    var best: Location? = null
    val good = CompletableDeferred<Location>()
    val listener = LocationListenerCompat { location ->
        if (location.ageMillis() > MAX_AGE_MS) return@LocationListenerCompat
        val current = best
        if (current == null || location.accuracy < current.accuracy) best = location
        if (location.hasAccuracy() && location.accuracy <= GOOD_ACCURACY_M) good.complete(location)
    }
    val request = LocationRequestCompat.Builder(1_000L)
        .setQuality(LocationRequestCompat.QUALITY_HIGH_ACCURACY)
        .setMinUpdateIntervalMillis(500L)
        .build()
    val executor = ContextCompat.getMainExecutor(context)
    try {
        providers.forEach { provider ->
            runCatching {
                LocationManagerCompat.requestLocationUpdates(lm, provider, request, executor, listener)
            }
        }
        withTimeoutOrNull(TIMEOUT_MS) { good.await() }
    } finally {
        LocationManagerCompat.removeUpdates(lm, listener)
    }
    best?.let { return it }

    // Nothing live: a recent last-known fix only.
    return providers
        .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
        .filter { it.ageMillis() <= MAX_AGE_MS }
        .minByOrNull { it.accuracy }
}
