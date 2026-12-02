package com.wherever.mobile.feature.plans.data

import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.core.network.safeApiCall
import com.wherever.mobile.feature.plans.domain.Directions
import com.wherever.mobile.feature.plans.domain.DirectionsRepository
import com.wherever.mobile.feature.plans.domain.Maneuver
import com.wherever.mobile.feature.plans.domain.RouteStep
import com.wherever.mobile.feature.plans.domain.TravelMode
import java.util.Locale
import javax.inject.Inject

/**
 * Ruta contra la API real (specs/nv-30, D-30k). Las coordenadas solo viajan en la consulta: no se guardan
 * ni se registran (el log de red redacta la URL).
 */
class DirectionsRepositoryImpl @Inject constructor(private val api: DirectionsApi) : DirectionsRepository {
    override suspend fun route(from: GeoPoint, to: GeoPoint, mode: TravelMode): Result<Directions> = safeApiCall {
        api.route(from.query(), to.query(), mode.apiValue).toDomain(mode)
    }
}

/** 5 decimales (~1 m) con punto decimal aunque el teléfono esté en español. */
private fun GeoPoint.query() = String.format(Locale.US, "%.5f,%.5f", lat, lng)

private fun List<Double>.toPoint(): GeoPoint? = if (size >= 2) GeoPoint(this[0], this[1]) else null

internal fun RouteDto.toDomain(asked: TravelMode) = Directions(
    estimated = source != "ors",
    mode = if (mode.isBlank()) asked else TravelMode.from(mode),
    meters = meters,
    seconds = seconds,
    path = path.mapNotNull { it.toPoint() },
    steps = steps.map {
        RouteStep(it.instruction, it.meters, it.seconds, Maneuver.from(it.maneuver), it.point.toPoint())
    }
)
