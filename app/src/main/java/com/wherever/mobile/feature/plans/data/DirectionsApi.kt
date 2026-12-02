package com.wherever.mobile.feature.plans.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

@Serializable
data class RouteStepDto(
    @SerialName("instruccion") val instruction: String = "",
    @SerialName("distancia_m") val meters: Int = 0,
    @SerialName("duracion_s") val seconds: Int = 0,
    @SerialName("maniobra") val maneuver: String? = null,
    /** `[lat, lng]` donde empieza el paso. */
    @SerialName("punto") val point: List<Double> = emptyList()
)

@Serializable
data class RouteDto(
    @SerialName("fuente") val source: String = "",
    @SerialName("modo") val mode: String = "",
    @SerialName("distancia_m") val meters: Int = 0,
    @SerialName("duracion_s") val seconds: Int = 0,
    /** Lista de `[lat, lng]`. */
    @SerialName("geometria") val path: List<List<Double>> = emptyList(),
    @SerialName("pasos") val steps: List<RouteStepDto> = emptyList()
)

/** wherever-backend nv-102 (`docs/endpoints.md`): ruta paso a paso con OpenRouteService o estimada. */
interface DirectionsApi {
    /** `desde` y `hasta` como `lat,lng`; `modo`: a_pie, auto, bicicleta o transporte_publico. */
    @GET("geo/ruta")
    suspend fun route(@Query("desde") from: String, @Query("hasta") to: String, @Query("modo") mode: String): RouteDto
}
