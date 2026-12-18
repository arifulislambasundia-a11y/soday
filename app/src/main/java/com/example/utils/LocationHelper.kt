package com.example.utils

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import androidx.core.content.ContextCompat
import com.example.domain.model.ShopProximityStatus
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Coordinates(
    val latitude: Double,
    val longitude: Double
)

object LocationHelper {

    private const val EARTH_RADIUS_METERS = 6_371_000.0

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    /**
     * Pure-Kotlin Haversine distance calculation in meters. Works 100% offline.
     */
    fun haversineMeters(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)

        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(rLat1) * cos(rLat2) * sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_METERS * c
    }

    fun formatBanglaDistance(meters: Double): String {
        val safe = if (meters.isNaN() || meters.isInfinite() || meters < 0) 0.0 else meters
        return if (safe < 1000.0) {
            val rounded = safe.toInt()
            "${FormatUtils.toBanglaDigits(rounded.toString())} মিটার"
        } else {
            val kmStr = String.format(Locale.US, "%.2f", safe / 1000.0)
            "${FormatUtils.toBanglaDigits(kmStr)} কিমি"
        }
    }

    fun classifyProximity(distanceMeters: Double?, thresholdMeters: Int): ShopProximityStatus {
        if (distanceMeters == null) return ShopProximityStatus.FAR
        return when {
            distanceMeters <= thresholdMeters -> ShopProximityStatus.NEARBY
            distanceMeters <= (thresholdMeters * 2.5).coerceAtLeast(thresholdMeters + 150.0) ->
                ShopProximityStatus.UPCOMING
            else -> ShopProximityStatus.FAR
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(context: Context): Coordinates? {
        if (!hasLocationPermission(context)) return null

        // Try FusedLocationProviderClient first (foreground single-shot request only)
        val fused = runCatching {
            val client = LocationServices.getFusedLocationProviderClient(context)
            suspendCancellableCoroutine<Location?> { cont ->
                val cts = CancellationTokenSource()
                cont.invokeOnCancellation { cts.cancel() }
                client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                    .addOnSuccessListener { loc ->
                        if (loc != null) {
                            if (cont.isActive) cont.resume(loc)
                        } else {
                            client.lastLocation
                                .addOnSuccessListener { last ->
                                    if (cont.isActive) cont.resume(last)
                                }
                                .addOnFailureListener {
                                    if (cont.isActive) cont.resume(null)
                                }
                        }
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }
        }.getOrNull()

        if (fused != null) {
            return Coordinates(fused.latitude, fused.longitude)
        }

        // Fallback to native Android LocationManager (works offline without Play Services)
        return runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val gps = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            val net = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            val passive = lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
            val best = listOfNotNull(gps, net, passive).maxByOrNull { it.time }
            best?.let { Coordinates(it.latitude, it.longitude) }
        }.getOrNull()
    }

    fun openInGoogleMaps(context: Context, latitude: Double, longitude: Double, label: String) {
        val encodedLabel = Uri.encode(label)
        val geoUri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($encodedLabel)")
        val mapsIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val pm = context.packageManager
        if (mapsIntent.resolveActivity(pm) != null) {
            context.startActivity(mapsIntent)
            return
        }

        val genericGeoIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (genericGeoIntent.resolveActivity(pm) != null) {
            context.startActivity(genericGeoIntent)
            return
        }

        val webUri = Uri.parse("https://maps.google.com/?q=$latitude,$longitude")
        val browserIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(browserIntent) }
    }
}
