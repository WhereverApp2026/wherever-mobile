package com.wherever.mobile.testing

import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.places.domain.PlaceFriend
import com.wherever.mobile.feature.places.domain.PlaceFriends
import com.wherever.mobile.feature.places.domain.PlacePostcard
import com.wherever.mobile.feature.places.domain.PlacePostcardPage
import com.wherever.mobile.feature.places.domain.PlaceSocialRepository

fun samplePlacePostcard(id: String = "c1") = PlacePostcard(
    id = id,
    imageUrl = "https://img.example/$id.jpg",
    text = "Qué rico café",
    authorUsername = "ana",
    authorPhotoUrl = null
)

/** specs/nv-78: amigos y postales del lugar. Por omisión, sin amigos y sin postales. */
class FakePlaceSocialRepository : PlaceSocialRepository {
    var friendsResult: Result<PlaceFriends> = Result.Success(PlaceFriends(0, emptyList(), degraded = false))

    /** Páginas por cursor (`null` = la primera). */
    val pages = mutableMapOf<String?, Result<PlacePostcardPage>>(
        null to Result.Success(PlacePostcardPage(emptyList(), null))
    )
    val postcardCalls = mutableListOf<Triple<String, String?, Int>>()

    override suspend fun friends(placeId: String): Result<PlaceFriends> = friendsResult

    override suspend fun postcards(placeId: String, cursor: String?, limit: Int): Result<PlacePostcardPage> {
        postcardCalls += Triple(placeId, cursor, limit)
        return pages[cursor] ?: NETWORK_FAILURE
    }

    companion object {
        fun friends(total: Int) = PlaceFriends(
            total = total,
            shown = List(minOf(total, 3)) { PlaceFriend("u$it", "Amiga $it", "amiga$it", null) },
            degraded = false
        )
    }
}
