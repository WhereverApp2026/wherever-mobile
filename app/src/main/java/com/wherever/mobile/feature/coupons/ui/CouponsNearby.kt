package com.wherever.mobile.feature.coupons.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ListSkeleton
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.WhereverTextLink
import java.util.Locale

private const val METERS_PER_KM = 1_000
private val ES_MX: Locale = Locale.forLanguageTag("es-MX")

/** «Cerca de ti» en la pestaña Disponibles de 29_Cupones (specs/nv-79). Oculta sin ubicación (D-79c). */
@Composable
internal fun NearbyCoupons(state: CouponsUiState, actions: CouponsActions) {
    val section = state.nearby
    if (section == NearbySection.Hidden) return
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M), modifier = Modifier.testTag("coupons_nearby")) {
        Text(stringResource(R.string.coupons_nearby_title), style = MaterialTheme.typography.titleMedium)
        when (section) {
            NearbySection.Hidden -> Unit
            NearbySection.Loading -> ListSkeleton(rows = 2)
            NearbySection.Failed -> {
                Text(
                    stringResource(R.string.coupons_nearby_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                WhereverTextLink(stringResource(R.string.common_retry), actions.onRetryNearby)
            }
            is NearbySection.Loaded -> {
                val items = state.nearbyItems
                if (items.isEmpty()) {
                    Text(
                        stringResource(R.string.coupons_nearby_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("coupons_nearby_empty")
                    )
                }
                items.forEach { card -> NearbyTicket(card, card.coupon.couponId in state.saving, actions.onSave) }
            }
        }
    }
}

@Composable
private fun NearbyTicket(card: NearbyCard, saving: Boolean, onSave: (NearbyCard) -> Unit) {
    val id = card.coupon.couponId
    CouponTicket(
        coupon = card.coupon,
        expiry = card.expiry,
        detail = distanceText(card.coupon.placeName, card.distanceM),
        modifier = Modifier.testTag("coupon_nearby_$id"),
        action = {
            WhereverTextLink(
                stringResource(if (saving) R.string.coupons_saving else R.string.coupons_save),
                { onSave(card) },
                enabled = !saving,
                modifier = Modifier.testTag("coupon_save_$id")
            )
        }
    )
}

/** «Café Raíz · a 350 m» o «Café Raíz · a 1.2 km»; sin distancia, solo el negocio. */
@Composable
private fun distanceText(place: String, meters: Int?): String = when {
    meters == null -> place
    meters < METERS_PER_KM -> stringResource(R.string.coupons_distance_m, place, meters)
    else -> stringResource(
        R.string.coupons_distance_km,
        place,
        String.format(ES_MX, "%.1f", meters.toDouble() / METERS_PER_KM)
    )
}
