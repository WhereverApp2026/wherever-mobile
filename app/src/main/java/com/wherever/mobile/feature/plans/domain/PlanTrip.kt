package com.wherever.mobile.feature.plans.domain

import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.GeoPoint
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * Todo el recorrido del plan (specs/nv-94): un tramo por par de puntos, en orden (tú → 1, 1 → 2, …).
 * `GET /geo/ruta` no acepta paradas intermedias (D-94a): cada tramo es una ruta de nv-30.
 */
data class PlanTrip(val legs: List<Directions>) {
    val meters: Int get() = legs.sumOf { it.meters }
    val seconds: Int get() = legs.sumOf { it.seconds }

    /** Con un solo tramo estimado el total ya es aproximado. */
    val estimated: Boolean get() = legs.any { it.estimated }
}

/**
 * Pide los tramos entre [points] a la vez y los une en orden. Si uno falla, falla todo: no se dibuja un recorrido
 * a medias (spec §2, Estados). Con menos de dos puntos no hay tramos.
 */
suspend fun DirectionsRepository.trip(points: List<GeoPoint>, mode: TravelMode): Result<PlanTrip> = coroutineScope {
    val results = points.zipWithNext().map { (from, to) -> async { route(from, to, mode) } }.awaitAll()
    val failure = results.firstOrNull { it is Result.Failure } as Result.Failure?
    failure ?: Result.Success(PlanTrip(results.map { (it as Result.Success).data }))
}
