package com.wherever.mobile.feature.feed.data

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
data class MomentAuthorDto(
    @SerialName("id") val id: String,
    @SerialName("nombre_usuario") val username: String? = null,
    @SerialName("foto_url") val photoUrl: String? = null
)

@Serializable
data class MomentPostcardDto(
    @SerialName("id") val id: String,
    @SerialName("imagen_url") val imageUrl: String? = null,
    @SerialName("texto") val text: String? = null
)

@Serializable
data class MomentDto(
    @SerialName("id") val id: String,
    @SerialName("autor") val author: MomentAuthorDto,
    @SerialName("postal") val postcard: MomentPostcardDto? = null,
    @SerialName("negocio_id") val placeId: String? = null,
    @SerialName("texto") val text: String? = null,
    @SerialName("plan_id") val planId: String? = null,
    @SerialName("propio") val own: Boolean = false,
    @SerialName("creado_en") val createdAt: String = "",
    /** nv-83: me gusta y comentarios publicados. */
    @SerialName("reacciones_total") val likes: Int = 0,
    @SerialName("comentarios_total") val comments: Int = 0,
    @SerialName("version") val version: Long = 0
)

@Serializable
data class MomentPageDto(
    @SerialName("items") val items: List<MomentDto> = emptyList(),
    @SerialName("siguiente_cursor") val nextCursor: String? = null
)

@Serializable
data class FriendPlanAuthorDto(
    @SerialName("id") val id: String,
    @SerialName("nombre") val name: String? = null,
    @SerialName("nombre_usuario") val username: String? = null,
    @SerialName("foto_url") val photoUrl: String? = null
)

@Serializable
data class FriendPlanPlaceDto(@SerialName("id") val id: String = "", @SerialName("nombre") val name: String = "")

@Serializable
data class FriendPlanStopDto(
    @SerialName("hora") val time: String = "",
    @SerialName("lugar") val place: FriendPlanPlaceDto? = null
)

@Serializable
data class FriendPlanJoinedDto(
    @SerialName("total") val total: Int = 0,
    @SerialName("amigos") val friends: List<FriendPlanAuthorDto> = emptyList()
)

@Serializable
data class FriendPlanMeDto(
    @SerialName("apuntado") val joined: Boolean = false,
    @SerialName("me_gusta") val liked: Boolean = false
)

@Serializable
data class FriendPlanDto(
    @SerialName("id") val id: String,
    @SerialName("nombre") val name: String = "",
    @SerialName("fecha") val date: String = "",
    @SerialName("autor") val author: FriendPlanAuthorDto,
    @SerialName("paradas") val stops: List<FriendPlanStopDto> = emptyList(),
    @SerialName("costo_por_persona") val costPerPerson: Int = 0,
    @SerialName("apuntados") val joined: FriendPlanJoinedDto = FriendPlanJoinedDto(),
    @SerialName("me_gusta_total") val likes: Int = 0,
    @SerialName("comentarios_total") val comments: Int = 0,
    @SerialName("yo") val me: FriendPlanMeDto = FriendPlanMeDto()
)

@Serializable
data class FriendPlanPageDto(
    @SerialName("items") val items: List<FriendPlanDto> = emptyList(),
    @SerialName("siguiente_cursor") val nextCursor: String? = null
)

/** Solo interesa que respondió: el grupo se abrirá con nv-25. */
@Serializable
data class JoinedGroupDto(@SerialName("id") val id: String = "")

/** Cuerpo de `PATCH /momentos/{id}`: solo el texto (nv-83). */
@Serializable
data class MomentPatchDto(@SerialName("texto") val text: String)

interface FeedApi {
    @GET("momentos/feed")
    suspend fun feed(@Query("cursor") cursor: String?, @Query("limite") limit: Int): MomentPageDto

    @GET("momentos/{id}")
    suspend fun moment(@Path("id") id: String): MomentDto

    @GET("planes/amigos")
    suspend fun friendPlans(@Query("cursor") cursor: String?, @Query("limite") limit: Int): FriendPlanPageDto

    @POST("planes/{id}/me-apunto")
    suspend fun joinPlan(@Path("id") planId: String): JoinedGroupDto

    /** «Ya no voy» (specs/nv-74): 204; el organizador recibe 409 (que disuelva el plan). */
    @DELETE("planes/{id}/me-apunto")
    suspend fun leavePlan(@Path("id") planId: String)

    @PATCH("momentos/{id}")
    suspend fun updateMoment(
        @Path("id") id: String,
        @Header("If-Match") ifMatch: String,
        @Body body: MomentPatchDto
    ): MomentDto

    @DELETE("momentos/{id}")
    suspend fun deleteMoment(@Path("id") id: String, @Header("If-Match") ifMatch: String)
}
