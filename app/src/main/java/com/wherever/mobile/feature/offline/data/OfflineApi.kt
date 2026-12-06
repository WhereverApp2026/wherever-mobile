package com.wherever.mobile.feature.offline.data

import com.wherever.mobile.feature.places.data.PhotoDto
import com.wherever.mobile.feature.plans.data.PlanDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** Rutas sin conexión del backend (nv-47): paquete del plan, cambios y acciones pendientes. */
interface OfflineApi {
    /** 304 si el ETag sigue vigente; 422 `fuera_de_ventana` si el plan no es de hoy ni de mañana. */
    @GET("planes/{id}/paquete-offline")
    suspend fun offlinePackage(
        @Path("id") planId: String,
        @Header("If-None-Match") etag: String?
    ): Response<OfflinePackageDto>

    /** Sin `desde` es la descarga completa; 410 `requiere_completa` si el cursor tiene más de 30 días. */
    @GET("sync/cambios")
    suspend fun changes(@Query("desde") since: String?, @Query("limite") limit: Int): ChangesDto

    @POST("sync/pendientes")
    suspend fun sendPending(@Body body: PendingRequestDto): PendingResponseDto
}

@Serializable
data class OfflinePackageDto(
    @SerialName("plan") val plan: PlanDto,
    @SerialName("lugares") val places: List<PackagePlaceDto> = emptyList(),
    @SerialName("reservas") val reservations: List<PackageReservationDto> = emptyList(),
    @SerialName("generado_en") val generatedAt: String? = null
)

/** Lo que se guarda de la ficha: lo que pinta la parada. */
@Serializable
data class PackagePlaceDto(
    @SerialName("id") val id: String = "",
    @SerialName("nombre") val name: String = "",
    @SerialName("categoria") val category: String = "",
    @SerialName("nivel_precio") val priceLevel: Int = 0,
    @SerialName("fotos") val photos: List<PhotoDto>? = null
)

@Serializable
data class PackageReservationDto(
    @SerialName("id") val id: String = "",
    @SerialName("codigo") val code: String = "",
    @SerialName("negocio_id") val placeId: String = "",
    @SerialName("parada_id") val stopId: String? = null,
    @SerialName("fecha_hora") val dateTime: String = "",
    @SerialName("personas") val people: Int = 1,
    @SerialName("estado") val status: String = ""
)

@Serializable
data class ChangesDto(
    @SerialName("planes") val plans: List<PlanDto> = emptyList(),
    @SerialName("borrados") val deleted: List<DeletedDto> = emptyList(),
    @SerialName("siguiente") val next: String? = null,
    @SerialName("hay_mas") val hasMore: Boolean = false
)

@Serializable
data class DeletedDto(@SerialName("tipo") val type: String = "", @SerialName("id") val id: String = "")

@Serializable
data class PendingRequestDto(@SerialName("acciones") val actions: List<PendingActionDto>)

@Serializable
data class PendingActionDto(
    @SerialName("id_cliente") val clientId: String,
    @SerialName("tipo") val type: String,
    @SerialName("plan_id") val planId: String? = null,
    @SerialName("parada_id") val stopId: String? = null,
    @SerialName("version") val version: Int? = null,
    @SerialName("datos") val data: JsonObject? = null
)

@Serializable
data class PendingResponseDto(@SerialName("resultados") val results: List<PendingResultDto> = emptyList())

@Serializable
data class PendingResultDto(
    @SerialName("id_cliente") val clientId: String = "",
    @SerialName("resultado") val result: String = "",
    @SerialName("resultado_original") val originalResult: String? = null,
    @SerialName("plan") val plan: PlanDto? = null,
    @SerialName("error") val error: PendingErrorDto? = null
)

@Serializable
data class PendingErrorDto(
    @SerialName("codigo") val code: String? = null,
    @SerialName("mensaje") val message: String? = null
)
