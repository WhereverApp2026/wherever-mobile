package com.wherever.mobile.feature.events.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class EventDetailDto(
    @SerialName("id") val id: String,
    @SerialName("titulo") val title: String = "",
    @SerialName("descripcion") val description: String? = null,
    @SerialName("negocio_id") val businessId: String? = null,
    @SerialName("direccion") val address: String = "",
    @SerialName("inicio") val startsAt: String,
    @SerialName("fin") val endsAt: String,
    @SerialName("precio") val priceCents: Long = 0,
    @SerialName("foto_url") val photoUrl: String? = null,
    @SerialName("estado") val state: String = "",
    @SerialName("en_revision") val inReview: Boolean = false,
    @SerialName("version") val version: Int = 0
)

@Serializable
data class EventDetailPageDto(@SerialName("items") val items: List<EventDetailDto> = emptyList())

@Serializable
data class EventPointDto(@SerialName("lat") val lat: Double, @SerialName("lng") val lng: Double)

@Serializable
data class NewEventDto(
    @SerialName("titulo") val title: String,
    @SerialName("tipo") val type: String,
    @SerialName("descripcion") val description: String?,
    @SerialName("negocio_id") val businessId: String,
    @SerialName("ubicacion") val location: EventPointDto,
    @SerialName("direccion") val address: String,
    @SerialName("inicio") val startsAt: String,
    @SerialName("fin") val endsAt: String,
    @SerialName("precio") val priceCents: Long,
    @SerialName("foto_url") val photoUrl: String?
)

@Serializable
data class EventPatchDto(
    @SerialName("titulo") val title: String? = null,
    @SerialName("descripcion") val description: String? = null,
    @SerialName("inicio") val startsAt: String? = null,
    @SerialName("fin") val endsAt: String? = null,
    @SerialName("precio") val priceCents: Long? = null,
    @SerialName("foto_url") val photoUrl: String? = null,
    @SerialName("estado") val state: String? = null
)

/** wherever-backend nv-65: eventos (specs/nv-86). */
interface EventsApi {
    @GET("eventos")
    suspend fun near(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double,
        @Query("radio_m") radiusM: Int,
        @Query("dias") days: Int,
        @Query("limite") limit: Int
    ): EventDetailPageDto

    @GET("eventos/{id}")
    suspend fun detail(@Path("id") id: String): EventDetailDto

    @POST("eventos")
    suspend fun create(@Body body: NewEventDto): EventDetailDto

    @PATCH("eventos/{id}")
    suspend fun update(
        @Path("id") id: String,
        @Header("If-Match") ifMatch: String,
        @Body body: EventPatchDto
    ): EventDetailDto

    @DELETE("eventos/{id}")
    suspend fun delete(@Path("id") id: String, @Header("If-Match") ifMatch: String)
}
