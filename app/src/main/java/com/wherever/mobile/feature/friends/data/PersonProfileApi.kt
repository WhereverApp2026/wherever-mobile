package com.wherever.mobile.feature.friends.data

import com.wherever.mobile.core.common.PageResult
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.network.safeApiCall
import com.wherever.mobile.feature.feed.data.MomentPageDto
import com.wherever.mobile.feature.feed.data.toDomain
import com.wherever.mobile.feature.feed.domain.Moment
import com.wherever.mobile.feature.friends.domain.PersonBadge
import com.wherever.mobile.feature.friends.domain.PersonCounters
import com.wherever.mobile.feature.friends.domain.PersonPlan
import com.wherever.mobile.feature.friends.domain.PersonPlanStop
import com.wherever.mobile.feature.friends.domain.PersonProfileRepository
import com.wherever.mobile.feature.friends.domain.PersonReview
import javax.inject.Inject
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class PersonCountersDto(
    @SerialName("planes") val plans: Int? = null,
    @SerialName("amigos") val friends: Int? = null,
    @SerialName("resenas") val reviews: Int? = null
)

@Serializable
data class PersonBadgeDto(
    @SerialName("id") val id: String,
    @SerialName("nombre") val name: String = "",
    @SerialName("ganada_en") val earnedAt: String = ""
)

@Serializable
data class PersonBadgeListDto(@SerialName("insignias") val badges: List<PersonBadgeDto> = emptyList())

@Serializable
data class PersonPlanPlaceDto(
    @SerialName("nombre") val name: String? = null,
    @SerialName("foto_portada") val coverUrl: String? = null
)

@Serializable
data class PersonPlanStopDto(@SerialName("lugar") val place: PersonPlanPlaceDto? = null)

@Serializable
data class PersonPlanDto(
    @SerialName("id") val id: String,
    @SerialName("nombre") val name: String = "",
    @SerialName("personas") val people: Int = 0,
    @SerialName("costo_por_persona") val costPerPerson: Int = 0,
    @SerialName("veces_clonado") val copies: Int = 0,
    @SerialName("paradas") val stops: List<PersonPlanStopDto> = emptyList()
)

@Serializable
data class PersonPlanPageDto(
    @SerialName("items") val items: List<PersonPlanDto> = emptyList(),
    @SerialName("siguiente_cursor") val nextCursor: String? = null
)

@Serializable
data class PersonReviewPlaceDto(@SerialName("id") val id: String = "", @SerialName("nombre") val name: String = "")

@Serializable
data class PersonReviewReplyDto(@SerialName("texto") val text: String? = null)

@Serializable
data class PersonReviewDto(
    @SerialName("id") val id: String,
    @SerialName("negocio") val place: PersonReviewPlaceDto = PersonReviewPlaceDto(),
    @SerialName("calificacion") val rating: Int = 0,
    @SerialName("comentario") val comment: String? = null,
    @SerialName("creado_en") val createdAt: String = "",
    @SerialName("respuesta_negocio") val reply: PersonReviewReplyDto? = null
)

@Serializable
data class PersonReviewPageDto(
    @SerialName("items") val items: List<PersonReviewDto> = emptyList(),
    @SerialName("siguiente_cursor") val nextCursor: String? = null
)

/** wherever-backend `docs/endpoints.md`: pestañas del perfil de otra persona (nv-78, nv-81, nv-82). */
interface PersonProfileApi {
    @GET("personas/{id}/momentos")
    suspend fun moments(@Path("id") id: String, @Query("cursor") cursor: String?): MomentPageDto

    @GET("personas/{id}/planes")
    suspend fun plans(@Path("id") id: String, @Query("cursor") cursor: String?): PersonPlanPageDto

    @GET("personas/{id}/resenas")
    suspend fun reviews(@Path("id") id: String, @Query("cursor") cursor: String?): PersonReviewPageDto

    @GET("personas/{id}/insignias")
    suspend fun badges(@Path("id") id: String): PersonBadgeListDto
}

/** Nada de esto se guarda en Room: el contenido ajeno solo vive en la pantalla (spec nv-77 §5). */
class PersonProfileRepositoryImpl @Inject constructor(private val api: PersonProfileApi) : PersonProfileRepository {
    override suspend fun moments(personId: String, cursor: String?): Result<PageResult<Moment>> = safeApiCall {
        val page = api.moments(personId, cursor)
        PageResult(page.items.map { it.toDomain() }, page.nextCursor.orNullIfBlank())
    }

    override suspend fun plans(personId: String, cursor: String?): Result<PageResult<PersonPlan>> = safeApiCall {
        val page = api.plans(personId, cursor)
        PageResult(page.items.map { it.toDomain() }, page.nextCursor.orNullIfBlank())
    }

    override suspend fun reviews(personId: String, cursor: String?): Result<PageResult<PersonReview>> = safeApiCall {
        val page = api.reviews(personId, cursor)
        PageResult(page.items.map { it.toDomain() }, page.nextCursor.orNullIfBlank())
    }

    override suspend fun badges(personId: String): Result<List<PersonBadge>> = safeApiCall {
        api.badges(personId).badges.map { it.toDomain() }
    }
}

/** La API manda `""` en vez de null (cursor de la última página, foto o comentario vacíos). */
private fun String?.orNullIfBlank(): String? = this?.takeIf { it.isNotBlank() }

internal fun PersonBadgeDto.toDomain() = PersonBadge(id, name.ifBlank { id }, earnedAt)

internal fun PersonCountersDto.toDomain() = PersonCounters(plans, friends, reviews)

private fun PersonPlanDto.toDomain() = PersonPlan(
    id = id,
    name = name,
    people = people,
    costPerPerson = costPerPerson,
    copies = copies,
    stops = stops.map { PersonPlanStop(it.place?.name.orNullIfBlank(), it.place?.coverUrl.orNullIfBlank()) }
)

private fun PersonReviewDto.toDomain() = PersonReview(
    id = id,
    placeId = place.id,
    placeName = place.name,
    rating = rating,
    comment = comment.orNullIfBlank(),
    createdAt = createdAt,
    reply = reply?.text.orNullIfBlank()
)
