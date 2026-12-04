package com.wherever.mobile.feature.business.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

// Contratos de wherever-backend docs/endpoints.md (nv-55, nv-76, nv-88, nv-93), copiados en docs/routes.md (nv-73).

@Serializable
data class HourSeatsDto(
    @SerialName("hora") val hour: String,
    @SerialName("lugares") val seats: Int = 0,
    @SerialName("afluencia") val crowd: String? = null
)

@Serializable
data class CapacityDayDto(@SerialName("dia") val day: Int, @SerialName("horas") val hours: List<HourSeatsDto>? = null)

/** `GET`/`PUT /negocios/{id}/cupo` (55_NegHoras). */
@Serializable
data class CapacityGridDto(
    @SerialName("dias") val days: List<CapacityDayDto>? = null,
    @SerialName("capacidad_por_horario") val general: Int = 0,
    @SerialName("version") val version: Long = 0
)

@Serializable
data class SeatsOverrideDto(
    @SerialName("dia") val day: Int,
    @SerialName("hora") val hour: String,
    @SerialName("lugares") val seats: Int
)

@Serializable
data class CapacityGridBody(@SerialName("cupo_por_hora") val overrides: List<SeatsOverrideDto>)

@Serializable
data class CardDto(@SerialName("marca") val brand: String = "", @SerialName("ultimos4") val last4: String = "")

/** Un cobro de `GET /negocios/{id}/cobros`; montos en centavos. */
@Serializable
data class PayoutDto(
    @SerialName("pago_id") val id: String,
    @SerialName("fecha_reserva") val reservationAt: String? = null,
    @SerialName("fecha_cobro") val chargedAt: String? = null,
    @SerialName("anticipo") val deposit: Long = 0,
    @SerialName("reembolsos") val refunds: Long = 0,
    @SerialName("comision") val fee: Long = 0,
    @SerialName("neto") val net: Long = 0,
    @SerialName("estado") val status: String = "",
    @SerialName("tarjeta") val card: CardDto? = null
)

@Serializable
data class PayoutTotalsDto(
    @SerialName("pagos") val payments: Int = 0,
    @SerialName("anticipo") val deposit: Long = 0,
    @SerialName("reembolsos") val refunds: Long = 0,
    @SerialName("comision") val fee: Long = 0,
    @SerialName("neto") val net: Long = 0
)

@Serializable
data class PayoutPageDto(
    @SerialName("items") val items: List<PayoutDto>? = null,
    @SerialName("siguiente_cursor") val nextCursor: String? = null,
    @SerialName("totales") val totals: PayoutTotalsDto? = null
)

/** Metadatos de un documento del expediente; el archivo no se descarga. */
@Serializable
data class DocumentMetaDto(
    @SerialName("tipo") val type: String,
    @SerialName("subido_en") val uploadedAt: String? = null,
    @SerialName("estado") val state: String = "",
    @SerialName("borrar_despues_de") val deleteAfter: String? = null
)

@Serializable
data class DocumentsDto(@SerialName("items") val items: List<DocumentMetaDto>? = null)

/** Cupo por hora, cobros, documentos e insignia del Sello (specs/nv-73). */
interface BusinessOpsApi {
    @GET("negocios/{id}/cupo")
    suspend fun capacityGrid(@Path("id") id: String): CapacityGridDto

    @PUT("negocios/{id}/cupo")
    suspend fun saveCapacityGrid(
        @Path("id") id: String,
        @Header("If-Match") ifMatch: String,
        @Body body: CapacityGridBody
    ): CapacityGridDto

    // LongParameterList: cada parámetro es un `@Query` del contrato; agruparlos lo escondería.
    @Suppress("LongParameterList")
    @GET("negocios/{id}/cobros")
    suspend fun charges(
        @Path("id") id: String,
        @Query("cursor") cursor: String?,
        @Query("limite") limit: Int,
        @Query("desde") from: String?,
        @Query("hasta") to: String?,
        @Query("estado") status: String?
    ): PayoutPageDto

    @GET("negocios/{id}/documentos")
    suspend fun documents(@Path("id") id: String): DocumentsDto

    @Streaming
    @GET("negocios/{id}/sello/insignia")
    suspend fun sealBadge(@Path("id") id: String, @Query("formato") format: String = "svg"): ResponseBody
}
