package com.wherever.mobile.feature.plans.data

import com.wherever.mobile.feature.places.data.PlaceCardDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.POST

/** `{codigo}` del enlace: va en el cuerpo, nunca en la ruta (backend nv-38; specs/nv-75 §5). */
@Serializable
data class ShareCodeDto(@SerialName("codigo") val code: String)

@Serializable
data class SharedStopDto(
    @SerialName("lugar") val place: PlaceCardDto? = null,
    @SerialName("llega") val arrives: String = "",
    @SerialName("minutos") val minutes: Int = 0
)

@Serializable
data class SharedCapacityDto(@SerialName("max") val max: Int = 0, @SerialName("ocupados") val taken: Int = 0)

/** Vista pública de `POST /planes/compartidos`: sin personas, ids de cuentas, notas ni presupuesto. */
@Serializable
data class SharedPlanDto(
    @SerialName("nombre") val name: String = "",
    @SerialName("fecha") val date: String = "",
    @SerialName("personas") val people: Int = 1,
    @SerialName("movilidad") val mobility: String? = null,
    @SerialName("costo_por_persona") val costPerPerson: Int = 0,
    @SerialName("paradas") val stops: List<SharedStopDto> = emptyList(),
    @SerialName("cupo") val capacity: SharedCapacityDto = SharedCapacityDto(),
    @SerialName("vence_en") val expiresAt: String = ""
)

/** Solo el id del grupo al que se entró; la pantalla abre su chat. */
@Serializable
data class JoinedGroupDto(@SerialName("id") val id: String)

/** wherever-backend `docs/endpoints.md`: abrir un enlace de plan y unirse a su grupo (specs/nv-75). */
interface SharedPlansApi {
    @POST("planes/compartidos")
    suspend fun open(@Body body: ShareCodeDto): SharedPlanDto

    @POST("grupos/unirse")
    suspend fun join(@Body body: ShareCodeDto): JoinedGroupDto
}
