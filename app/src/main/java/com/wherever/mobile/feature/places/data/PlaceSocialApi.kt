package com.wherever.mobile.feature.places.data

import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.network.safeApiCall
import com.wherever.mobile.feature.places.domain.PlaceFriend
import com.wherever.mobile.feature.places.domain.PlaceFriends
import com.wherever.mobile.feature.places.domain.PlacePostcard
import com.wherever.mobile.feature.places.domain.PlacePostcardPage
import com.wherever.mobile.feature.places.domain.PlaceSocialRepository
import javax.inject.Inject
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class PlaceFriendDto(
    @SerialName("id") val id: String,
    @SerialName("nombre") val name: String = "",
    @SerialName("nombre_usuario") val username: String = "",
    @SerialName("foto_url") val photoUrl: String? = null
)

@Serializable
data class PlaceFriendsDto(
    @SerialName("total") val total: Int = 0,
    @SerialName("amigos") val friends: List<PlaceFriendDto> = emptyList(),
    @SerialName("degradado") val degraded: Boolean = false
)

@Serializable
data class PostcardAuthorDto(
    @SerialName("id") val id: String = "",
    @SerialName("nombre_usuario") val username: String = "",
    @SerialName("foto_url") val photoUrl: String? = null
)

/** La postal de `GET /lugares/{id}/postales`: la de `GET /postales` sin ids propios y con `autor`. */
@Serializable
data class PlacePostcardDto(
    @SerialName("id") val id: String,
    @SerialName("imagen_url") val imageUrl: String? = null,
    @SerialName("texto") val text: String? = null,
    @SerialName("autor") val author: PostcardAuthorDto? = null
)

@Serializable
data class PlacePostcardPageDto(
    @SerialName("items") val items: List<PlacePostcardDto> = emptyList(),
    @SerialName("siguiente_cursor") val nextCursor: String? = null
)

/** wherever-backend `docs/endpoints.md` (specs/nv-78). */
interface PlaceSocialApi {
    @GET("lugares/{id}/amigos")
    suspend fun friends(@Path("id") id: String): PlaceFriendsDto

    @GET("lugares/{id}/postales")
    suspend fun postcards(
        @Path("id") id: String,
        @Query("cursor") cursor: String?,
        @Query("limite") limit: Int
    ): PlacePostcardPageDto
}

class PlaceSocialRepositoryImpl @Inject constructor(private val api: PlaceSocialApi) : PlaceSocialRepository {
    override suspend fun friends(placeId: String): Result<PlaceFriends> = safeApiCall {
        val dto = api.friends(placeId)
        PlaceFriends(
            total = dto.total.coerceAtLeast(dto.friends.size),
            shown = dto.friends.map { PlaceFriend(it.id, it.name, it.username, it.photoUrl.orNullIfBlank()) },
            degraded = dto.degraded
        )
    }

    /** Sin `imagen_url` no hay qué mostrar: la API solo manda listas, pero no se dibuja un hueco. */
    override suspend fun postcards(placeId: String, cursor: String?, limit: Int): Result<PlacePostcardPage> =
        safeApiCall {
            val page = api.postcards(placeId, cursor, limit)
            PlacePostcardPage(
                items = page.items.mapNotNull { dto ->
                    dto.imageUrl?.takeIf { it.isNotBlank() }?.let { url ->
                        PlacePostcard(
                            id = dto.id,
                            imageUrl = url,
                            text = dto.text.orEmpty(),
                            authorUsername = dto.author?.username.orEmpty(),
                            authorPhotoUrl = dto.author?.photoUrl.orNullIfBlank()
                        )
                    }
                },
                nextCursor = page.nextCursor?.takeIf { it.isNotBlank() }
            )
        }
}

/** Staging manda `foto_url: ""` sin foto: se trata como ausente para que salga la inicial. */
private fun String?.orNullIfBlank(): String? = this?.takeIf { it.isNotBlank() }
