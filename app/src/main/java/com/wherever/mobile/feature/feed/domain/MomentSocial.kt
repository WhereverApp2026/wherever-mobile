package com.wherever.mobile.feature.feed.domain

import com.wherever.mobile.core.common.PageResult
import com.wherever.mobile.core.common.Result

/** Estado de un comentario (backend nv-83): solo la autora ve los suyos en moderación o rechazados. */
enum class CommentState(val apiValue: String) {
    PUBLISHED("publicado"),
    IN_MODERATION("en_moderacion"),
    REJECTED("rechazado"),
    DELETED("eliminado");

    companion object {
        fun from(value: String?): CommentState = entries.firstOrNull { it.apiValue == value } ?: PUBLISHED
    }
}

data class CommentAuthor(val id: String, val name: String, val username: String?, val photoUrl: String?)

/** Comentario de primer nivel con sus respuestas (un solo nivel). `author` es nulo si está eliminado. */
data class Comment(
    val id: String,
    val author: CommentAuthor?,
    val parentId: String?,
    val text: String,
    val state: CommentState,
    val own: Boolean,
    val canDelete: Boolean,
    val createdAt: String,
    val replies: List<Comment> = emptyList()
)

/** De qué es lo social: la API usa las mismas rutas bajo `momentos/{id}` y `planes/{id}` (backend nv-83, A4). */
enum class SocialTarget(val path: String) { MOMENT("momentos"), PLAN("planes") }

/** Pestañas de 13_Reacciones. En los momentos «Van» siempre viene vacía. */
enum class ReactionTab(val apiValue: String) { ALL("todos"), LIKES("me_gusta"), GOING("van") }

data class ReactionPerson(
    val id: String,
    val name: String,
    val username: String?,
    val photoUrl: String?,
    /** `yo`, `amigo`, `solicitud_enviada`, `solicitud_recibida` o `ninguna`. */
    val relation: String,
    val mutualFriends: Int,
    val liked: Boolean,
    val going: Boolean
) {
    val isMe: Boolean get() = relation == "yo"

    /** Sin amistad ni solicitud: 13_Reacciones ofrece «Agregar». */
    val canAdd: Boolean get() = relation == RELATION_NONE

    /** Ya le mandé solicitud: `Reacciones · solicitud enviada` muestra «Pendiente». */
    val requestSent: Boolean get() = relation == RELATION_SENT

    companion object {
        const val RELATION_NONE = "ninguna"
        const val RELATION_SENT = "solicitud_enviada"
    }
}

data class Reactions(val all: Int, val likes: Int, val going: Int, val people: List<ReactionPerson>) {
    /** Si yo di «me gusta»: la API me marca con la relación `yo`. */
    val likedByMe: Boolean get() = people.any { it.isMe && it.liked }

    /** Si yo voy al plan (pestaña «Todos» o «Van»); en los momentos siempre es falso. */
    val goingByMe: Boolean get() = people.any { it.isMe && it.going }
}

data class StoryMoment(
    val id: String,
    val imageUrl: String?,
    val placeName: String?,
    /** La autora hizo check-in en ese lugar ese día. */
    val verified: Boolean,
    val createdAt: String
)

/** Historias de una persona (últimas 24 h), de la más vieja a la más nueva. */
data class StoryPerson(
    val authorId: String,
    val username: String?,
    val photoUrl: String?,
    val moments: List<StoryMoment>
)

/**
 * Me gusta, comentarios, reacciones e historias de los momentos (backend nv-83, nv-84) y de los planes
 * (`target = PLAN`, specs/nv-74). `id` es el del momento o el del plan.
 */
interface MomentSocialRepository {
    /** `PUT` o `DELETE /{momentos|planes}/{id}/me-gusta`: idempotente, repetirlo no suma dos. */
    suspend fun setLiked(id: String, liked: Boolean, target: SocialTarget = SocialTarget.MOMENT): Result<Unit>

    suspend fun reactions(
        id: String,
        tab: ReactionTab = ReactionTab.ALL,
        target: SocialTarget = SocialTarget.MOMENT
    ): Result<Reactions>

    suspend fun comments(
        id: String,
        cursor: String? = null,
        target: SocialTarget = SocialTarget.MOMENT
    ): Result<PageResult<Comment>>

    /** El texto pasa por moderación: rechazado = error 422 sin guardar; dudoso = queda `en_moderacion`. */
    suspend fun addComment(
        id: String,
        text: String,
        parentId: String? = null,
        target: SocialTarget = SocialTarget.MOMENT
    ): Result<Comment>

    suspend fun deleteComment(commentId: String): Result<Unit>

    suspend fun stories(): Result<List<StoryPerson>>
}
