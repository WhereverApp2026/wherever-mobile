package com.wherever.mobile.feature.plans.domain

import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.GeoPoint

/** Modos de `GET /geo/ruta` (backend nv-102). 15_Llegar muestra a pie, coche y bus. */
enum class TravelMode(val apiValue: String) {
    WALK("a_pie"),
    CAR("auto"),
    BIKE("bicicleta"),
    TRANSIT("transporte_publico");

    companion object {
        /** Pestañas de 15_Llegar, en el orden de la maqueta. */
        val tabs = listOf(WALK, CAR, TRANSIT)

        fun from(raw: String?): TravelMode = entries.firstOrNull { it.apiValue == raw } ?: WALK
    }
}

/** El modo de la ruta según la movilidad del plan; bici no tiene pestaña y empieza a pie. */
fun Mobility.routeMode(): TravelMode = when (this) {
    Mobility.WALK, Mobility.BIKE -> TravelMode.WALK
    Mobility.CAR -> TravelMode.CAR
    Mobility.TRANSIT -> TravelMode.TRANSIT
}

/** `maniobra` de cada paso: elige el ícono. La API manda `recto` cuando no la conoce. */
enum class Maneuver(val apiValue: String) {
    LEFT("izquierda"),
    RIGHT("derecha"),
    SHARP_LEFT("izquierda_cerrada"),
    SHARP_RIGHT("derecha_cerrada"),
    SLIGHT_LEFT("izquierda_ligera"),
    SLIGHT_RIGHT("derecha_ligera"),
    STRAIGHT("recto"),
    ENTER_ROUNDABOUT("entrar_glorieta"),
    EXIT_ROUNDABOUT("salir_glorieta"),
    U_TURN("vuelta_en_u"),
    ARRIVE("llegada"),
    DEPART("salida"),
    KEEP_LEFT("mantener_izquierda"),
    KEEP_RIGHT("mantener_derecha");

    companion object {
        fun from(raw: String?): Maneuver = entries.firstOrNull { it.apiValue == raw } ?: STRAIGHT
    }
}

/** Un paso: la instrucción en español de la API, su tramo y dónde empieza. */
data class RouteStep(
    val instruction: String,
    val meters: Int,
    val seconds: Int,
    val maneuver: Maneuver,
    val start: GeoPoint?
)

/**
 * Ruta de `GET /geo/ruta`. `estimated` (fuente `estimada`): sin pasos y con solo los dos extremos; la UI la dibuja
 * punteada y dice «tiempo aproximado».
 */
data class Directions(
    val estimated: Boolean,
    val mode: TravelMode,
    val meters: Int,
    val seconds: Int,
    val path: List<GeoPoint>,
    val steps: List<RouteStep>
)

interface DirectionsRepository {
    suspend fun route(from: GeoPoint, to: GeoPoint, mode: TravelMode): Result<Directions>
}
