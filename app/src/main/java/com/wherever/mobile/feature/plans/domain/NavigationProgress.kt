package com.wherever.mobile.feature.plans.domain

import com.wherever.mobile.core.location.GeoPoint
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private const val EARTH_METERS = 6_371_000.0
private const val DEGREES_HALF_TURN = 180.0

/** A más de esto del trazo se pide otra ruta desde donde está la persona. */
const val OFF_ROUTE_METERS = 50.0

/** A menos de esto del destino se da por llegada. */
const val ARRIVED_METERS = 30.0

/** Un paso cuyo inicio quedó a menos de esto ya se considera alcanzado. */
private const val STEP_REACHED_METERS = 10.0

/**
 * Dónde va la persona en 18_Navegando: el siguiente paso, cuánto falta para él y para el destino.
 * [nextStep] es null con una ruta estimada (sin pasos) o cuando ya no quedan giros.
 */
data class NavigationProgress(
    val nextStep: Int?,
    val metersToStep: Int,
    val remainingMeters: Int,
    val remainingSeconds: Int,
    val offRoute: Boolean,
    val arrived: Boolean
)

/** Distancia en metros entre dos puntos (haversine). */
fun distanceMeters(a: GeoPoint, b: GeoPoint): Double {
    val dLat = (b.lat - a.lat).toRadians()
    val dLng = (b.lng - a.lng).toRadians()
    val h = sin(dLat / 2) * sin(dLat / 2) +
        cos(a.lat.toRadians()) * cos(b.lat.toRadians()) * sin(dLng / 2) * sin(dLng / 2)
    return 2 * EARTH_METERS * atan2(sqrt(h), sqrt(1 - h))
}

/**
 * Proyecta [at] sobre el trazo: lo recorrido es la distancia a lo largo del trazo hasta el punto más cercano.
 * Los pasos se ubican sumando sus metros, escalados al largo del trazo, así que no hace falta su `punto`.
 */
fun Directions.progress(at: GeoPoint): NavigationProgress {
    val (traveled, offset, length) = project(path, at)
    val total = if (length > 0) length else meters.toDouble()
    val remaining = (total - traveled).coerceAtLeast(0.0)
    val toEnd = path.lastOrNull()?.let { distanceMeters(at, it) } ?: remaining
    val arrived = toEnd < ARRIVED_METERS || remaining < ARRIVED_METERS
    val scale = steps.sumOf { it.meters }.takeIf { it > 0 }?.let { total / it } ?: 1.0
    var start = 0.0
    val starts = steps.map { step -> start.also { start += step.meters * scale } }
    val next = starts.indexOfFirst { it > traveled + STEP_REACHED_METERS }.takeIf { it >= 0 && !arrived }
    return NavigationProgress(
        nextStep = next,
        metersToStep = next?.let { (starts[it] - traveled).roundToInt() } ?: remaining.roundToInt(),
        remainingMeters = remaining.roundToInt(),
        remainingSeconds = if (total > 0) (seconds * remaining / total).roundToInt() else seconds,
        offRoute = !arrived && offset > OFF_ROUTE_METERS,
        arrived = arrived
    )
}

/** (recorrido a lo largo del trazo, distancia al trazo, largo del trazo), todo en metros. */
private fun project(path: List<GeoPoint>, at: GeoPoint): Triple<Double, Double, Double> {
    if (path.isEmpty()) return Triple(0.0, 0.0, 0.0)
    if (path.size == 1) return Triple(0.0, distanceMeters(at, path.first()), 0.0)
    // Plano local alrededor de la persona: basta para tramos de calle (menos de 100 km por contrato).
    val cosLat = cos(at.lat.toRadians())
    val x = { p: GeoPoint -> (p.lng - at.lng).toRadians() * cosLat * EARTH_METERS }
    val y = { p: GeoPoint -> (p.lat - at.lat).toRadians() * EARTH_METERS }
    var walked = 0.0
    var best = Double.MAX_VALUE
    var bestAlong = 0.0
    path.zipWithNext().forEach { (a, b) ->
        val ax = x(a)
        val ay = y(a)
        val dx = x(b) - ax
        val dy = y(b) - ay
        val segment = sqrt(dx * dx + dy * dy)
        val t = if (segment > 0) ((-ax * dx - ay * dy) / (segment * segment)).coerceIn(0.0, 1.0) else 0.0
        val px = ax + t * dx
        val py = ay + t * dy
        val gap = sqrt(px * px + py * py)
        if (gap < best) {
            best = gap
            bestAlong = walked + t * segment
        }
        walked += segment
    }
    return Triple(bestAlong, best, walked)
}

private fun Double.toRadians() = this * PI / DEGREES_HALF_TURN
