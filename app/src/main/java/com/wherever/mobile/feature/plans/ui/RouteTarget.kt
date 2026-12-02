package com.wherever.mobile.feature.plans.ui

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.common.map
import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.feature.places.domain.PlacesRepository
import com.wherever.mobile.feature.plans.domain.Mobility
import com.wherever.mobile.feature.plans.domain.PlansRepository

/** Parada a la que se va en 15_Llegar y 18_Navegando: su número, su punto y lo que necesita «Ya llegué». */
data class RouteTarget(
    val planId: String,
    val name: String,
    val number: Int,
    val point: GeoPoint,
    val mobility: Mobility,
    val arrival: ArrivalTarget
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
        val plan = loaded.data
        val ordered = plan.stops.sortedBy { it.arrives }
        val index = ordered.indexOfFirst { it.id == stopId }
        val stop = ordered.getOrNull(index)
        if (stop == null) {
            Result.Failure(AppError.NotFound())
        } else {
            places.detail(stop.placeId).map { detail ->
                val next = ordered.getOrNull(index + 1)
                val transfer = plan.transfers.firstOrNull { it.fromStopId == stop.id && it.toStopId == next?.id }
                RouteTarget(
                    planId = plan.id,
                    name = stop.name,
                    number = index + 1,
                    point = detail.location,
                    mobility = plan.mobility,
                    arrival = ArrivalTarget(stop.placeId, stop.name, plan.id, next?.name, transfer?.minutes)
                )
            }
        }
    }
}
