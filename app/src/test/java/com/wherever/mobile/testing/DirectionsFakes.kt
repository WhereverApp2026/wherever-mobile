package com.wherever.mobile.testing

import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.feature.plans.domain.Directions
import com.wherever.mobile.feature.plans.domain.DirectionsRepository
import com.wherever.mobile.feature.plans.domain.Maneuver
import com.wherever.mobile.feature.plans.domain.RouteStep
import com.wherever.mobile.feature.plans.domain.TravelMode

/** Ruta de 300 m hacia el norte y luego 200 m al este, con un giro a la derecha (datos de prueba). */
fun sampleDirections(mode: TravelMode = TravelMode.WALK, estimated: Boolean = false): Directions {
    val start = GeoPoint(20.0, -99.0)
    val corner = GeoPoint(20.0027, -99.0)
    val end = GeoPoint(20.0027, -98.99809)
    return Directions(
        estimated = estimated,
        mode = mode,
        meters = 500,
        seconds = 400,
        path = if (estimated) listOf(start, end) else listOf(start, corner, end),
        steps = if (estimated) {
            emptyList()
        } else {
            listOf(
                RouteStep("Sal hacia el norte por Av. Hidalgo", 300, 240, Maneuver.DEPART, start),
                RouteStep("Gire a la derecha por Calle Juárez", 200, 160, Maneuver.RIGHT, corner),
                RouteStep("Llegó a su destino", 0, 0, Maneuver.ARRIVE, end)
            )
        }
    )
}

/** Rutas en memoria; cada llamada queda en [calls] como `modo`. */
class FakeDirectionsRepository : DirectionsRepository {
    val calls = mutableListOf<TravelMode>()
    val origins = mutableListOf<GeoPoint>()
    var results: Map<TravelMode, Result<Directions>> = emptyMap()

    override suspend fun route(from: GeoPoint, to: GeoPoint, mode: TravelMode): Result<Directions> {
        calls += mode
        origins += from
        return results[mode] ?: Result.Success(sampleDirections(mode, estimated = mode == TravelMode.TRANSIT))
    }
}
