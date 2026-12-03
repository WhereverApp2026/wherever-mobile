package com.wherever.mobile.core.location

import javax.inject.Qualifier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * Coordenadas sin dependencias de Android, para que `domain` las use. [accuracyM] es el radio de precisión en
 * metros (entero, mínimo 1) cuando el sistema lo da; el check-in lo manda como `precision_m` (D-30c).
 */
data class GeoPoint(val lat: Double, val lng: Double, val accuracyM: Int? = null)

/** Ubicación aproximada del teléfono (US-004). Sin permiso o sin señal devuelve `null`. */
interface LocationProvider {
    fun hasPermission(): Boolean

    suspend fun current(): GeoPoint?

    /** Ubicación precisa concedida (`ACCESS_FINE_LOCATION`): solo se pide al iniciar una ruta (nv-30, D-30k). */
    fun hasPrecisePermission(): Boolean = false

    /** Posiciones mientras se navega (18_Navegando). Sin permiso no emite; se detiene al dejar de recolectar. */
    fun updates(): Flow<GeoPoint> = emptyFlow()

    /**
     * Posición nueva para fijar un lugar (punto del negocio, specs/nv-98, D-98b): GPS reciente si hay permiso
     * preciso; si no, la de [current] marcada como de red. Sin permiso o sin señal, `null`.
     */
    suspend fun freshFix(): LocationFix? = current()?.let { LocationFix(it, FixSource.NETWORK) }
}

/** De dónde salió una posición. La red (Wi-Fi o antenas) puede estar mal ubicada aunque diga buena precisión. */
enum class FixSource { GPS, NETWORK }

data class LocationFix(val point: GeoPoint, val source: FixSource) {
    /** Solo el GPS con radio de 100 m o menos cuenta como precisa (D-98b, D-98d). */
    val isPrecise: Boolean
        get() = source == FixSource.GPS && (point.accuracyM ?: Int.MAX_VALUE) <= PRECISE_METERS
}

/** Radio con el que una ruta llega a la entrada de la cuadra (D-98d). */
const val PRECISE_METERS = 100

/** Cuántas veces se negó el permiso y si la persona eligió "Ahora no" (US-004, US-009). Sin datos personales. */
interface LocationPermissionPreferences {
    val deniedCount: Int
    val dismissed: Boolean

    fun recordDenied()

    fun dismiss()

    /** Ya se decidió sobre los avisos en `08_Permisos` (Ahora no o rechazo): Inicio no vuelve a pedirlos. */
    val notificationsDecided: Boolean

    fun recordNotificationsDecided()
}

/** Después de 2 rechazos el sistema ya no muestra el diálogo: solo queda mandar a Ajustes (US-004). */
const val MAX_LOCATION_DENIALS = 2

/** Punto que usa Inicio cuando no hay ubicación: la API exige `lat` y `lng` (specs/nv-47). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class FallbackPoint
