package com.wherever.mobile.feature.plans.ui

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.common.map
import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.feature.places.domain.PlacesRepository
import com.wherever.mobile.feature.plans.domain.Mobility
import com.wherever.mobile.feature.plans.domain.Plan
import com.wherever.mobile.feature.plans.domain.PlanStop
import com.wherever.mobile.feature.plans.domain.PlansRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** Parada a la que se va en 15_Llegar y 18_Navegando: su número, su punto y lo que necesita «Ya llegué». */
data class RouteTarget(
    val planId: String,
    val name: String,
    val number: Int,
    val point: GeoPoint,
    val mobility: Mobility,
    val arrival: ArrivalTarget,
    val stopId: String = ""
)

/** El plan da la parada y su orden; la ficha del lugar da sus coordenadas (como 13_Mapa, D-30f). */
suspend fun loadRouteTarget(
    plans: PlansRepository,
    places: PlacesRepository,
    planId: String,
    stopId: String
): Result<RouteTarget> = when (val loaded = plans.get(planId)) {
    is Result.Failure -> loaded
    is Result.Success -> {
        val ordered = loaded.data.stops.sortedBy { it.arrives }
        val index = ordered.indexOfFirst { it.id == stopId }
        if (index < 0) {
            Result.Failure(AppError.NotFound())
        } else {
            places.detail(ordered[index].placeId).map { loaded.data.target(ordered, index, it.location) }
        }
    }
}

/**
 * Todas las paradas en orden, para iniciar el plan completo (specs/nv-94). Las fichas se piden a la vez; si una
 * falla, falla todo.
 */
suspend fun loadRouteTargets(
    plans: PlansRepository,
    places: PlacesRepository,
    planId: String
): Result<List<RouteTarget>> = when (val loaded = plans.get(planId)) {
    is Result.Failure -> loaded
    is Result.Success -> coroutineScope {
        val ordered = loaded.data.stops.sortedBy { it.arrives }
        val details = ordered.map { stop -> async { places.detail(stop.placeId) } }.awaitAll()
        val failure = details.firstOrNull { it is Result.Failure } as Result.Failure?
        failure ?: Result.Success(
            details.mapIndexed { index, detail ->
                loaded.data.target(ordered, index, (detail as Result.Success).data.location)
            }
        )
    }
}

private fun Plan.target(ordered: List<PlanStop>, index: Int, point: GeoPoint): RouteTarget {
    val stop = ordered[index]
    val next = ordered.getOrNull(index + 1)
    val transfer = transfers.firstOrNull { it.fromStopId == stop.id && it.toStopId == next?.id }
    return RouteTarget(
        planId = id,
        name = stop.name,
        number = index + 1,
        point = point,
        mobility = mobility,
        stopId = stop.id,
        arrival = ArrivalTarget(stop.placeId, stop.name, id, next?.name, transfer?.minutes)
    )
}
