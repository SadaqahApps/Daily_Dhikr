package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat

/**
 * Lightweight backend-only helper that fetches an approximate (coarse) device location
 * solely to compute internal prayer-window transitions for After-Salah tabs.
 * Never requests fine or background location and exposes no UI.
 */
object ApproxLocationProvider {

    fun hasCoarseLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Reads the freshest last-known location available without turning on GPS or blocking.
     * Returns null if permission is not granted or no cached location exists.
     */
    @SuppressLint("MissingPermission")
    fun getLastKnownCoordinates(context: Context): Pair<Double, Double>? {
        if (!hasCoarseLocationPermission(context)) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null

        val providers = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
            LocationManager.GPS_PROVIDER,
        )
        var best: Location? = null
        for (provider in providers) {
            val loc = runCatching {
                if (manager.isProviderEnabled(provider) || provider == LocationManager.PASSIVE_PROVIDER) {
                    manager.getLastKnownLocation(provider)
                } else {
                    null
                }
            }.getOrNull() ?: continue
            if (best == null || loc.time > best.time) {
                best = loc
            }
        }
        return best?.let { it.latitude to it.longitude }
    }

    /**
     * Requests a single approximate (coarse) location fix asynchronously and invokes [onResult].
     * Falls back immediately to last-known location when available if a live fix fails.
     */
    @SuppressLint("MissingPermission")
    fun fetchSingleApproxLocation(
        context: Context,
        onResult: (Pair<Double, Double>) -> Unit,
    ) {
        if (!hasCoarseLocationPermission(context)) return
        val appContext = context.applicationContext
        val manager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return

        getLastKnownCoordinates(appContext)?.let(onResult)

        val provider = when {
            runCatching { manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) ->
                LocationManager.NETWORK_PROVIDER
            runCatching { manager.isProviderEnabled(LocationManager.PASSIVE_PROVIDER) }.getOrDefault(false) ->
                LocationManager.PASSIVE_PROVIDER
            else -> return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val cancellationSignal = CancellationSignal()
                manager.getCurrentLocation(
                    provider,
                    cancellationSignal,
                    ContextCompat.getMainExecutor(appContext),
                ) { location ->
                    if (location != null) {
                        onResult(location.latitude to location.longitude)
                    }
                }
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        onResult(location.latitude to location.longitude)
                        runCatching { manager.removeUpdates(this) }
                    }
                }
                manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            }
        }
    }
}
