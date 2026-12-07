package com.wherever.mobile.feature.places.domain

import com.wherever.mobile.core.common.Result

/** Amistad aceptada con un plan activo que incluye el lugar (`GET /lugares/{id}/amigos`, specs/nv-78). */
data class PlaceFriend(val id: String, val name: String, val username: String, val photoUrl: String?)

/**
 * Amigos que tienen el lugar en un plan. [shown] trae hasta 3; [total] es el conteo completo.
 * `degraded`: la API no pudo contar (Neo4j caído o lento) y la ficha oculta el bloque sin error.
 */
data class PlaceFriends(val total: Int, val shown: List<PlaceFriend>, val degraded: Boolean) {
    val visible: Boolean get() = !degraded && total > 0
}

/** Postal pública y lista de un lugar (`GET /lugares/{id}/postales`, specs/nv-78). */
data class PlacePostcard(
    val id: String,
    val imageUrl: String,
    val text: String,
    val authorUsername: String,
    val authorPhotoUrl: String?
)

data class PlacePostcardPage(val items: List<PlacePostcard>, val nextCursor: String?)

/** Lo social de la ficha del lugar (33_Detalle): amigos y galería de postales. */
interface PlaceSocialRepository {
    suspend fun friends(placeId: String): Result<PlaceFriends>

    suspend fun postcards(placeId: String, cursor: String?, limit: Int): Result<PlacePostcardPage>
}
