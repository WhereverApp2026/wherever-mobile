package com.wherever.mobile.feature.feed.domain

import com.wherever.mobile.core.common.Result

/** Quien publicó el momento. El feed solo trae `id`, usuario y foto; el nombre sale de la lista de amigos. */
data class MomentAuthor(val id: String, val username: String?, val photoUrl: String?)

/** Momento de un amigo (backend nv-63): una postal con texto, lugar y plan opcionales. */
data class Moment(
    val id: String,
    val author: MomentAuthor,
    val imageUrl: String?,
    val text: String?,
    val placeId: String?,
    val planId: String?,
    val createdAt: String,
    val own: Boolean,
    val likes: Int = 0,
    val comments: Int = 0,
    /** Texto del momento, sin el de su postal: lo que se edita (nv-83). */
    val momentText: String? = null,
    /** Versión para `If-Match` al editar o borrar (nv-83). */
    val version: Long = 0
)

data class MomentPage(val items: List<Moment>, val nextCursor: String?)

/** Quien publicó un plan de amigos: aquí la API sí manda el nombre. */
data class FriendPlanAuthor(val id: String, val name: String?, val username: String?, val photoUrl: String?)

/** Parada de un plan de amigos: hora y lugar (el lugar puede faltar si ya no es público). */
data class FriendPlanStop(val time: String, val placeId: String?, val placeName: String?)

/**
 * Plan `amigos` o `publico` de una amistad (backend nv-84, `GET /planes/amigos`): la publicación de plan de
 * 11_InicioAmigos y las tarjetas de «Planes de tus amigos» de 10_Inicio. Abre 29_PlanAmigo.
 */
data class FriendPlanPost(
    val id: String,
    val name: String,
    val date: String,
    val author: FriendPlanAuthor,
    val stops: List<FriendPlanStop>,
    /** Pesos por persona, como `costo_por_persona` del plan. */
    val costPerPerson: Int,
    val joinedTotal: Int,
    val joinedFriends: List<FriendPlanAuthor>,
    val likes: Int,
    val comments: Int,
    val joinedByMe: Boolean
)

data class FriendPlanPage(val items: List<FriendPlanPost>, val nextCursor: String?)

/** Feed de amigos de Inicio (specs/nv-17): momentos, planes de amigos y "Me apunto" a un plan. */
interface FeedRepository {
    suspend fun feed(cursor: String?): Result<MomentPage>

    suspend fun moment(id: String): Result<Moment>

    /** `GET /planes/amigos`: planes de amistades de hoy a 30 días, del más cercano al más lejano. */
    suspend fun friendPlans(cursor: String? = null): Result<FriendPlanPage>

    /** `POST /planes/{id}/me-apunto`: entra confirmado al grupo del plan público de un amigo. */
    suspend fun joinPlan(planId: String): Result<Unit>

    /** `DELETE /planes/{id}/me-apunto`: «Ya no voy», sale del grupo del plan (specs/nv-74). */
    suspend fun leavePlan(planId: String): Result<Unit>

    /** `PATCH /momentos/{id}` con `If-Match`: el texto vuelve a moderarse (nv-83). Solo la autora. */
    suspend fun updateMomentText(moment: Moment, text: String): Result<Moment>

    /** `DELETE /momentos/{id}` con `If-Match`: la postal se queda (nv-83). Solo la autora. */
    suspend fun deleteMoment(moment: Moment): Result<Unit>
}
