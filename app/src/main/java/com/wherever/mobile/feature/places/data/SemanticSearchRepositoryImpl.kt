package com.wherever.mobile.feature.places.data

import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.network.safeApiCall
import com.wherever.mobile.feature.places.domain.SEMANTIC_MAX_CHARS
import com.wherever.mobile.feature.places.domain.SemanticPlace
import com.wherever.mobile.feature.places.domain.SemanticResult
import com.wherever.mobile.feature.places.domain.SemanticSearchRepository
import com.wherever.mobile.feature.places.domain.SemanticSource
import javax.inject.Inject
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

/** Tarjeta de `GET /lugares` sin `distancia_m` y con `afinidad` de 0 a 1 cuando la fuente es `semantica`. */
@Serializable
data class SemanticCardDto(
    @SerialName("id") val id: String,
    @SerialName("nombre") val name: String = "",
    @SerialName("categoria") val category: String = "",
    @SerialName("nivel_precio") val priceLevel: Int = 0,
    @SerialName("precio_promedio") val averagePrice: Int = 0,
    @SerialName("calificacion") val rating: RatingSummaryDto? = null,
    @SerialName("foto_portada") val cover: String? = null,
    @SerialName("abierto_ahora") val openNow: Boolean = false,
    @SerialName("sello_excelencia") val seal: Boolean = false,
    @SerialName("ubicacion") val location: PointDto? = null,
    @SerialName("afinidad") val affinity: Double? = null
)

@Serializable
data class SemanticResultDto(
    @SerialName("fuente") val source: String = "",
    @SerialName("aviso") val notice: String? = null,
    @SerialName("items") val items: List<SemanticCardDto> = emptyList()
)

/** wherever-backend `docs/endpoints.md`: `GET /lugares/semantica` (backend nv-51). */
interface SemanticSearchApi {
    @GET("lugares/semantica")
    suspend fun search(@Query("q") query: String, @Query("limite") limit: Int): SemanticResultDto
}

/** El diseño muestra pocos resultados; la API da 10 por defecto y 30 como máximo. */
private const val SEMANTIC_LIMIT = 10

class SemanticSearchRepositoryImpl @Inject constructor(private val api: SemanticSearchApi) :
    SemanticSearchRepository {
    override suspend fun search(query: String): Result<SemanticResult> = safeApiCall {
        api.search(query.trim().take(SEMANTIC_MAX_CHARS), SEMANTIC_LIMIT).toDomain()
    }
}

internal fun SemanticResultDto.toDomain(): SemanticResult = SemanticResult(
    source = if (source == "semantica") SemanticSource.MEANING else SemanticSource.RULES,
    notice = notice?.takeIf { it.isNotBlank() },
    places = items.map { card ->
        SemanticPlace(
            place = PlaceCardDto(
                id = card.id,
                name = card.name,
                category = card.category,
                priceLevel = card.priceLevel,
                averagePrice = card.averagePrice,
                rating = card.rating,
                cover = card.cover,
                openNow = card.openNow,
                seal = card.seal,
                location = card.location
            ).toDomain(),
            affinity = card.affinity?.coerceIn(0.0, 1.0)
        )
    }
)
