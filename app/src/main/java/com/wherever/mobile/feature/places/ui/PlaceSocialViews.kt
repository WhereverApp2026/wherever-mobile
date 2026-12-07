package com.wherever.mobile.feature.places.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.Radius
import com.wherever.mobile.core.designsystem.ScreenPadding
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.SurfaceCard
import com.wherever.mobile.core.designsystem.WhereverTextLink
import com.wherever.mobile.feature.places.domain.PlaceDetail
import com.wherever.mobile.feature.places.domain.PlaceFriends
import com.wherever.mobile.feature.places.domain.PlacePostcard
import com.wherever.mobile.feature.profile.ui.ProfileAvatar

/** specs/nv-78: sin amigos, degradado o con error el bloque no aparece. */
internal fun LazyListScope.friendsItem(state: PlaceDetailUiState) {
    val friends = state.friends?.takeIf { it.visible } ?: return
    item { FriendsWent(friends) }
}

/** specs/nv-78: sin postales públicas la tira no aparece. */
internal fun LazyListScope.postcardsItem(
    place: PlaceDetail,
    postcards: List<PlacePostcard>,
    onPostcards: (String, String) -> Unit
) {
    if (postcards.isEmpty()) return
    item { PostcardStrip(postcards) { onPostcards(place.id, place.name) } }
}

private const val AVATAR_OVERLAP = 0.7f
private const val TEXT_LINES = 2

/** 33_Detalle: avatares encimados y cuántos amigos tienen el lugar en un plan (specs/nv-78). */
@Composable
internal fun FriendsWent(friends: PlaceFriends, modifier: Modifier = Modifier) {
    val label = pluralStringResource(R.plurals.place_friends_count, friends.total, friends.total)
    SurfaceCard(
        modifier = modifier
            .padding(horizontal = ScreenPadding)
            .clearAndSetSemantics { contentDescription = label }
            .testTag("place_friends")
    ) {
        // SurfaceCard solo trae margen vertical: sin este, el primer avatar quedaba pegado al borde.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.M),
            modifier = Modifier.padding(horizontal = Spacing.L, vertical = Spacing.S)
        ) {
            val size = Sizes.IconXXL
            val shown = friends.shown.take(MAX_AVATARS)
            Box(modifier = Modifier.size(width = size + size * (shown.size - 1) * AVATAR_OVERLAP, height = size)) {
                shown.forEachIndexed { index, friend ->
                    ProfileAvatar(
                        name = friend.name.ifBlank { friend.username },
                        photoUrl = friend.photoUrl,
                        size = size,
                        modifier = Modifier.offset(x = size * index * AVATAR_OVERLAP)
                    )
                }
            }
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

private const val MAX_AVATARS = 3

/** Tira de postales públicas de la ficha; «Ver todas» abre la galería paginada (specs/nv-78). */
@Composable
internal fun PostcardStrip(postcards: List<PlacePostcard>, onSeeAll: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.testTag("place_postcards")) {
        Text(
            stringResource(R.string.place_postcards),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = ScreenPadding)
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.S),
            contentPadding = PaddingValues(horizontal = ScreenPadding)
        ) {
            items(postcards, key = { it.id }) { postcard ->
                PostcardImage(postcard, Modifier.size(Sizes.CardImage))
            }
        }
        WhereverTextLink(
            stringResource(R.string.place_postcards_see_all),
            onSeeAll,
            modifier = Modifier.padding(horizontal = ScreenPadding).testTag("place_postcards_all")
        )
    }
}

@Composable
private fun PostcardImage(postcard: PlacePostcard, modifier: Modifier = Modifier) {
    AsyncImage(
        model = postcard.imageUrl,
        contentDescription = stringResource(
            R.string.place_postcard_a11y,
            stringResource(R.string.friends_username_at, postcard.authorUsername)
        ),
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(RoundedCornerShape(Radius.M))
    )
}

/** Tarjeta de la galería: la postal, quién la hizo y su texto. */
@Composable
internal fun PostcardTile(postcard: PlacePostcard, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS), modifier = modifier.testTag("postcard_tile")) {
        PostcardImage(postcard, Modifier.fillMaxWidth().aspectRatio(1f))
        if (postcard.authorUsername.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.XS)
            ) {
                ProfileAvatar(postcard.authorUsername, postcard.authorPhotoUrl, Sizes.IconL)
                Text(
                    stringResource(R.string.friends_username_at, postcard.authorUsername),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (postcard.text.isNotBlank()) {
            Text(
                postcard.text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = TEXT_LINES,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
