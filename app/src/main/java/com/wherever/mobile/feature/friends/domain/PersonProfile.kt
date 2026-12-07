package com.wherever.mobile.feature.friends.domain

import com.wherever.mobile.core.common.PageResult
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.feed.domain.Moment

/**
 * Contadores del perfil de otra persona. Cada uno es nulo si su privacidad no deja verlo (`actividad`,
 * `compartir_planes` o `compartir_resenas`, backend nv-81 y nv-82): nunca se muestra un número inventado.
 */
data class PersonCounters(val plans: Int?, val friends: Int?, val reviews: Int?) {
    /** Su `actividad` no deja ver nada a quien mira: la API manda los tres en nulo. */
    val hidden: Boolean get() = plans == null && friends == null && reviews == null
}

/** Insignia ganada de otra persona: sin avance ni descripción (backend nv-78). */
data class PersonBadge(val id: String, val name: String, val earnedAt: String)

/** Parada de un plan público de otra persona; el lugar puede faltar si ya no es visible. */
data class PersonPlanStop(val placeName: String?, val photoUrl: String?)

/** Plan `publico` de otra persona (`GET /personas/{id}/planes`): sin dueño, integrantes ni grupo. */
data class PersonPlan(
    val id: String,
    val name: String,
    val people: Int,
    val costPerPerson: Int,
    val copies: Int,
    val stops: List<PersonPlanStop>
)

/** Reseña publicada de otra persona (`GET /personas/{id}/resenas`), con la respuesta del negocio si la hay. */
data class PersonReview(
    val id: String,
    val placeId: String,
    val placeName: String,
    val rating: Int,
    val comment: String?,
    val createdAt: String,
    val reply: String?
)

/** Pestañas de 26_PerfilAmigo (specs/nv-77); la API filtra por privacidad y bloqueo. */
interface PersonProfileRepository {
    suspend fun moments(personId: String, cursor: String? = null): Result<PageResult<Moment>>

    suspend fun plans(personId: String, cursor: String? = null): Result<PageResult<PersonPlan>>

    suspend fun reviews(personId: String, cursor: String? = null): Result<PageResult<PersonReview>>

    /** Todas las ganadas, en el orden del catálogo. */
    suspend fun badges(personId: String): Result<List<PersonBadge>>
}
