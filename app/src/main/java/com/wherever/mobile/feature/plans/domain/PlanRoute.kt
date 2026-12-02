package com.wherever.mobile.feature.plans.domain

import java.time.Duration
import java.time.Instant

/** Una parada del plan con su número (1, 2, 3…) y sus coordenadas de `GET /lugares/{id}` (specs/nv-30, D-30f). */
data class RoutePoint(val number: Int, val stop: PlanStop, val lat: Double, val lng: Double)

/** Totales de 13_Mapa y 14_MapaFull (D-30i): todo sale de la API, nada se estima. */
data class RouteTotals(val transferMinutes: Int, val km: Double, val spanMinutes: Long?)

/** El traslado que llega a la parada `stopId`, si la API lo dio. */
fun List<Transfer>.into(stopId: String): Transfer? = firstOrNull { it.toStopId == stopId }

/**
 * Suma los traslados y mide de la llegada a la primera parada al fin de la última (`llega` + `minutos`).
 * Sin fechas legibles, el lapso queda en null y la UI no lo muestra.
 */
fun routeTotals(stops: List<PlanStop>, transfers: List<Transfer>): RouteTotals {
    val start = stops.firstOrNull()?.let { parse(it.arrives) }
    val end = stops.lastOrNull()?.let { last -> parse(last.arrives)?.plus(Duration.ofMinutes(last.minutes.toLong())) }
    val span = if (start != null &&
        end != null &&
        end.isAfter(start)
    ) {
        Duration.between(start, end).toMinutes()
    } else {
        null
    }
    return RouteTotals(transfers.sumOf { it.minutes }, transfers.sumOf { it.km }, span)
}

private fun parse(iso: String): Instant? = runCatching { Instant.parse(iso) }.getOrNull()
