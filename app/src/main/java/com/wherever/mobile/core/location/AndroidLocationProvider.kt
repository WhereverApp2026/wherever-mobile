package com.wherever.mobile.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.Executor
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.math.ceil
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

private const val FIX_TIMEOUT_MILLIS = 5_000L
private const val UPDATE_MILLIS = 2_000L
private const val UPDATE_METERS = 5f
private const val GPS_TIMEOUT_MILLIS = 20_000L
private const val FIX_MAX_AGE_MILLIS = 120_000L
private const val NANOS_PER_MILLI = 1_000_000L

/**
 * `ACCESS_COARSE_LOCATION` en general (US-004); `ACCESS_FINE_LOCATION` solo si se concedió al iniciar una ruta
 * (nv-30, D-30k). Sin la precisa todo funciona con la aproximada.
 * Usa `LocationManager` del sistema para no sumar Play Services al stack (constitución §3).
 */
class AndroidLocationProvider @Inject constructor(@ApplicationContext private val context: Context) :
    LocationProvider {
    private val manager = context.getSystemService(LocationManager::class.java)

    override fun hasPermission(): Boolean =
        granted(Manifest.permission.ACCESS_COARSE_LOCATION) || hasPrecisePermission()

    override fun hasPrecisePermission(): Boolean = granted(Manifest.permission.ACCESS_FINE_LOCATION)

    private fun granted(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    // El permiso se comprueba en la primera línea; lint no lo sigue entre funciones.
    @SuppressLint("MissingPermission")
    override suspend fun current(): GeoPoint? {
        if (!hasPermission() || manager == null) return null
        val last = manager.getProviders(true)
            .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
            .maxByOrNull { it.time }
        val location = last ?: freshLocation()
        return location?.toPoint()
    }

    /** Radio de precisión redondeado hacia arriba: la API pide un entero de al menos 1 metro. */
    private fun Location.accuracyMeters(): Int? = if (hasAccuracy()) ceil(accuracy).toInt().coerceAtLeast(1) else null

    /** GPS con la precisa; red con la aproximada. La última conocida sale primero para no esperar al primer fix. */
    @SuppressLint("MissingPermission")
    override fun updates(): Flow<GeoPoint> {
        val lm = manager?.takeIf { hasPermission() }
        val provider = lm?.let { m ->
            listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                .filter { hasPrecisePermission() || it != LocationManager.GPS_PROVIDER }
                .firstOrNull { runCatching { m.isProviderEnabled(it) }.getOrDefault(false) }
        }
        if (lm == null || provider == null) return emptyFlow()
        return callbackFlow {
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()?.let { trySend(it.toPoint()) }
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    trySend(location.toPoint())
                }

                override fun onProviderEnabled(provider: String) = Unit

                override fun onProviderDisabled(provider: String) = Unit

                // Android 8 a 10 llaman a este método; sin él la app se cierra.
                @Deprecated("Solo para Android 10 y anteriores")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            }
            lm.requestLocationUpdates(provider, UPDATE_MILLIS, UPDATE_METERS, listener, Looper.getMainLooper())
            awaitClose { lm.removeUpdates(listener) }
        }
    }

    /** GPS reciente con la precisa (D-98b); si no responde, la de [current] como de red (aproximada, D-98d). */
    @SuppressLint("MissingPermission")
    override suspend fun freshFix(): LocationFix? {
        val lm = manager?.takeIf { hasPermission() } ?: return null
        val gps = if (hasPrecisePermission()) gpsFix(lm) else null
        return gps?.let { LocationFix(it.toPoint(), FixSource.GPS) }
            ?: current()?.let { LocationFix(it, FixSource.NETWORK) }
    }

    /** Última del GPS si tiene menos de 2 min; si no, una nueva con hasta 20 s de espera. */
    @SuppressLint("MissingPermission")
    private suspend fun gpsFix(lm: LocationManager): Location? {
        val gps = LocationManager.GPS_PROVIDER
        if (!runCatching { lm.isProviderEnabled(gps) }.getOrDefault(false)) return null
        return runCatching { lm.getLastKnownLocation(gps) }.getOrNull()
            ?.takeIf { it.ageMillis() <= FIX_MAX_AGE_MILLIS }
            ?: newGpsFix(lm)
    }

    @SuppressLint("MissingPermission")
    private suspend fun newGpsFix(lm: LocationManager): Location? {
        val gps = LocationManager.GPS_PROVIDER
        return withTimeoutOrNull(GPS_TIMEOUT_MILLIS) {
            suspendCancellableCoroutine { continuation ->
                val deliver: (Location?) -> Unit = { if (continuation.isActive) continuation.resume(it) }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val signal = android.os.CancellationSignal()
                    continuation.invokeOnCancellation { signal.cancel() }
                    runCatching { lm.getCurrentLocation(gps, signal, Executor { it.run() }) { deliver(it) } }
                        .onFailure { deliver(null) }
                } else {
                    val listener = SingleFixListener(deliver)
                    continuation.invokeOnCancellation { lm.removeUpdates(listener) }
                    runCatching {
                        @Suppress("DEPRECATION") // getCurrentLocation es de Android 11; minSdk es 26.
                        lm.requestSingleUpdate(gps, listener, Looper.getMainLooper())
                    }.onFailure { deliver(null) }
                }
            }
        }
    }

    private fun Location.ageMillis() = (SystemClock.elapsedRealtimeNanos() - elapsedRealtimeNanos) / NANOS_PER_MILLI

    private fun Location.toPoint() = GeoPoint(latitude, longitude, accuracyMeters())

    @SuppressLint("MissingPermission")
    private suspend fun freshLocation(): Location? {
        val lm = manager ?: return null
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val provider = LocationManager.NETWORK_PROVIDER.takeIf { lm.isProviderEnabled(it) } ?: return null
        val executor = Executor { it.run() }
        return withTimeoutOrNull(FIX_TIMEOUT_MILLIS) {
            suspendCancellableCoroutine { continuation ->
                val signal = android.os.CancellationSignal()
                continuation.invokeOnCancellation { signal.cancel() }
                runCatching {
                    lm.getCurrentLocation(provider, signal, executor) { continuation.resume(it) }
                }.onFailure { continuation.resume(null) }
            }
        }
    }
}

/** Una sola posición para Android 8 a 10 (`requestSingleUpdate`). */
private class SingleFixListener(private val deliver: (Location?) -> Unit) : LocationListener {
    override fun onLocationChanged(location: Location) = deliver(location)

    override fun onProviderEnabled(provider: String) = Unit

    override fun onProviderDisabled(provider: String) = deliver(null)

    // Android 8 a 10 llaman a este método; sin él la app se cierra.
    @Deprecated("Solo para Android 10 y anteriores")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
}

class SharedLocationPermissionPreferences @Inject constructor(@ApplicationContext context: Context) :
    LocationPermissionPreferences {
    private val prefs = context.getSharedPreferences("permisos", Context.MODE_PRIVATE)

    override val deniedCount: Int get() = prefs.getInt(KEY_DENIED, 0)

    override val dismissed: Boolean get() = prefs.getBoolean(KEY_DISMISSED, false)

    override fun recordDenied() {
        prefs.edit { putInt(KEY_DENIED, deniedCount + 1) }
    }

    override fun dismiss() {
        prefs.edit { putBoolean(KEY_DISMISSED, true) }
    }

    override val notificationsDecided: Boolean get() = prefs.getBoolean(KEY_NOTIFICATIONS, false)

    override fun recordNotificationsDecided() {
        prefs.edit { putBoolean(KEY_NOTIFICATIONS, true) }
    }

    private companion object {
        const val KEY_DENIED = "ubicacion_negada"
        const val KEY_DISMISSED = "ubicacion_ahora_no"
        const val KEY_NOTIFICATIONS = "avisos_decididos"
    }
}
