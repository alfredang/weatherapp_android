package com.tertiaryinfotech.weatherapp

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** Shared by the Weather and Nearby tabs. */
internal fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

/** A fresh device fix, else the last known one; null when none is available. */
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
    for (provider in providers) {
        val location = withTimeoutOrNull(8_000) { requestLocation(context, lm, provider) }
        if (location != null) return location
    }
    // A provider may have nothing fresh — fall back to the last known fix.
    return providers.firstNotNullOfOrNull { lm.getLastKnownLocation(it) }
}

@SuppressLint("MissingPermission")
private suspend fun requestLocation(
    context: Context, lm: LocationManager, provider: String,
): Location? = suspendCancellableCoroutine { cont ->
    val signal = CancellationSignal()
    cont.invokeOnCancellation { signal.cancel() }
    LocationManagerCompat.getCurrentLocation(
        lm, provider, signal, ContextCompat.getMainExecutor(context),
    ) { location -> cont.resume(location) }
}
