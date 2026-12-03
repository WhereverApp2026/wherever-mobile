package com.wherever.mobile.feature.plans.ui

import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.feature.plans.domain.Directions
import com.wherever.mobile.feature.plans.domain.Maneuver
import com.wherever.mobile.feature.plans.domain.Mobility
import com.wherever.mobile.feature.plans.domain.NavigationProgress
import com.wherever.mobile.feature.plans.domain.PlanTrip
import com.wherever.mobile.feature.plans.domain.RouteStep
import com.wherever.mobile.feature.plans.domain.TravelMode

// Datos solo para las vistas previas y las capturas: los textos de la maqueta (15_Llegar y 18_Navegando).

private const val PREVIEW_LAT = 20.0517
private const val PREVIEW_LNG = -99.3417
private const val PREVIEW_STEP = 0.002
private const val PREVIEW_NUMBER = 2
private const val PREVIEW_NEXT_MIN = 12
private const val PREVIEW_METERS = 650
private const val PREVIEW_WALK_S = 480
private const val PREVIEW_CAR_S = 180
private const val PREVIEW_BUS_S = 840
private const val PREVIEW_LEG1_M = 200
private const val PREVIEW_LEG1_S = 150
private const val PREVIEW_LEG2_M = 300
private const val PREVIEW_LEG2_S = 230
private const val PREVIEW_LEG3_M = 150
private const val PREVIEW_LEG3_S = 100
private const val PREVIEW_ARRIVES = "2026-10-11T16:58:00Z"

private val PREVIEW_START = GeoPoint(PREVIEW_LAT, PREVIEW_LNG)
private val PREVIEW_CORNER = GeoPoint(PREVIEW_LAT + PREVIEW_STEP, PREVIEW_LNG)
private val PREVIEW_END = GeoPoint(PREVIEW_LAT + PREVIEW_STEP, PREVIEW_LNG + PREVIEW_STEP)

private val PREVIEW_TARGET = RouteTarget(
    planId = "plan1",
    name = "Jardín del Cerro",
    number = PREVIEW_NUMBER,
    point = PREVIEW_END,
    mobility = Mobility.WALK,
    arrival = ArrivalTarget("p2", "Jardín del Cerro", "plan1", "Fonda Doña Meche", PREVIEW_NEXT_MIN)
)

private val PREVIEW_WALK = Directions(
    estimated = false,
    mode = TravelMode.WALK,
    meters = PREVIEW_METERS,
    seconds = PREVIEW_WALK_S,
    path = listOf(PREVIEW_START, PREVIEW_CORNER, PREVIEW_END),
    steps = listOf(
        RouteStep(
            "Sal de Café Raíz y camina al norte por Av. Hidalgo",
            PREVIEW_LEG1_M,
            PREVIEW_LEG1_S,
            Maneuver.DEPART,
            null
        ),
        RouteStep("Gira a la derecha en Calle Juárez", PREVIEW_LEG2_M, PREVIEW_LEG2_S, Maneuver.RIGHT, null),
        RouteStep(
            "Cruza la plaza; el jardín queda a tu izquierda",
            PREVIEW_LEG3_M,
            PREVIEW_LEG3_S,
            Maneuver.LEFT,
            null
        ),
        RouteStep("Llegaste a tu destino", 0, 0, Maneuver.ARRIVE, null)
    )
)

internal fun previewArriveState() = PlanArriveUiState(
    phase = RoutePhase.READY,
    target = PREVIEW_TARGET,
    origin = PREVIEW_START,
    routes = mapOf(
        TravelMode.WALK to PREVIEW_WALK,
        TravelMode.CAR to PREVIEW_WALK.copy(mode = TravelMode.CAR, seconds = PREVIEW_CAR_S),
        TravelMode.TRANSIT to PREVIEW_WALK.copy(
            estimated = true,
            mode = TravelMode.TRANSIT,
            seconds = PREVIEW_BUS_S,
            path = listOf(PREVIEW_START, PREVIEW_END),
            steps = emptyList()
        )
    ),
    arrivesAt = PREVIEW_ARRIVES
)

internal fun previewNavigateState(arrived: Boolean = false) = PlanNavigateUiState(
    phase = RoutePhase.READY,
    target = PREVIEW_TARGET,
    route = PREVIEW_WALK,
    position = if (arrived) PREVIEW_END else PREVIEW_START,
    progress = NavigationProgress(
        nextStep = if (arrived) null else 1,
        metersToStep = if (arrived) 0 else PREVIEW_LEG2_M,
        remainingMeters = if (arrived) 0 else PREVIEW_METERS,
        remainingSeconds = if (arrived) 0 else PREVIEW_WALK_S,
        offRoute = false,
        arrived = arrived
    ),
    arrivesAt = PREVIEW_ARRIVES,
    following = arrived,
    precise = true
)

private const val PREVIEW_STOP1_MIN = 30
private const val PREVIEW_STOP3_MIN = 15
private const val PREVIEW_LEG_FACTOR = 2

private val PREVIEW_STOPS = listOf(
    PREVIEW_TARGET.copy(
        name = "Café Raíz",
        number = 1,
        point = PREVIEW_CORNER,
        stopId = "s1",
        arrival = ArrivalTarget("p1", "Café Raíz", "plan1", "Jardín del Cerro", PREVIEW_STOP1_MIN)
    ),
    PREVIEW_TARGET.copy(stopId = "s2"),
    PREVIEW_TARGET.copy(
        name = "Fonda Doña Meche",
        number = PREVIEW_NUMBER + 1,
        point = GeoPoint(PREVIEW_LAT, PREVIEW_LNG + PREVIEW_STEP),
        stopId = "s3",
        arrival = ArrivalTarget("p3", "Fonda Doña Meche", "plan1", null, PREVIEW_STOP3_MIN)
    )
)

/** «Tu recorrido» de la maqueta: tú → Café Raíz → Jardín del Cerro → Fonda Doña Meche (specs/nv-94). */
internal fun previewTripState(estimated: Boolean = false): PlanTripUiState {
    val walk = PREVIEW_WALK.copy(estimated = estimated, steps = if (estimated) emptyList() else PREVIEW_WALK.steps)
    val trip = PlanTrip(
        listOf(
            walk.copy(meters = PREVIEW_LEG1_M, seconds = PREVIEW_LEG1_S, path = listOf(PREVIEW_START, PREVIEW_CORNER)),
            walk.copy(path = listOf(PREVIEW_CORNER, PREVIEW_END)),
            walk.copy(
                meters = PREVIEW_METERS * PREVIEW_LEG_FACTOR,
                seconds = PREVIEW_WALK_S * PREVIEW_LEG_FACTOR,
                path = listOf(PREVIEW_END, PREVIEW_STOPS.last().point)
            )
        )
    )
    return PlanTripUiState(
        phase = RoutePhase.READY,
        stops = PREVIEW_STOPS,
        origin = PREVIEW_START,
        trips = mapOf(TravelMode.WALK to trip)
    )
}

/** 18_Navegando en modo plan, en la parada 2 de 3 (specs/nv-94). */
internal fun previewTripNavigateState(arrived: Boolean = false) =
    previewNavigateState(arrived).copy(target = PREVIEW_STOPS[1], stops = PREVIEW_STOPS)
