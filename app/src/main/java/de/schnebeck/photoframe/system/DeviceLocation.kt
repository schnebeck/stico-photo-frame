// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.system

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import de.schnebeck.photoframe.domain.model.GeoPoint
import kotlin.coroutines.resume
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/** Approximate position of the device from the location service of Android itself. */
class DeviceLocation(private val context: Context) {
    private val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    /** Position the system already knows; costs neither time nor energy. */
    fun lastKnown(): GeoPoint? = latest()?.toPoint()

    /**
     * A position the system learned recently is good enough for the weather. Otherwise one provider after
     * the other is asked; null if none has an answer in time.
     */
    suspend fun determine(): GeoPoint? {
        latest()?.takeIf { it.age() < RECENT }?.let { return it.toPoint() }
        for (provider in manager.getProviders(true).sortedBy(providerOrder::indexOf)) {
            if (provider in providerOrder) {
                val location = withTimeoutOrNull(TIME_PER_PROVIDER) { currentOf(provider) }
                if (location != null) {
                    return location.toPoint()
                }
            }
        }
        return lastKnown()
    }

    private fun latest(): Location? = manager.getProviders(true)
        .mapNotNull(::lastKnownOf)
        .maxByOrNull { it.elapsedRealtimeNanos }

    private fun Location.age(): Duration = (SystemClock.elapsedRealtimeNanos() - elapsedRealtimeNanos).nanoseconds

    /** Before Android 12, some providers refuse apps that may only know the approximate position. */
    @SuppressLint("MissingPermission")
    private fun lastKnownOf(provider: String): Location? = try {
        manager.getLastKnownLocation(provider)
    } catch (_: SecurityException) {
        null
    }

    @SuppressLint("MissingPermission")
    private suspend fun currentOf(provider: String): Location? = suspendCancellableCoroutine { continuation ->
        val cancellation = CancellationSignal()
        continuation.invokeOnCancellation { cancellation.cancel() }
        try {
            LocationManagerCompat.getCurrentLocation(
                manager,
                provider,
                cancellation,
                ContextCompat.getMainExecutor(context),
            ) { location: Location? ->
                if (continuation.isActive) {
                    continuation.resume(location)
                }
            }
        } catch (_: SecurityException) {
            continuation.resume(null)
        }
    }

    private fun Location.toPoint() = GeoPoint(latitude, longitude)

    private companion object {
        const val FUSED_PROVIDER = "fused"
        val RECENT = 1.hours
        val TIME_PER_PROVIDER = 15.seconds
        val providerOrder = listOf(FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
    }
}
