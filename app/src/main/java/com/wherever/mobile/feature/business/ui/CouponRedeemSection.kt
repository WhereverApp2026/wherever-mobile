package com.wherever.mobile.feature.business.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ErrorBanner
import com.wherever.mobile.core.designsystem.Ink
import com.wherever.mobile.core.designsystem.MintTint
import com.wherever.mobile.core.designsystem.StatusPill
import com.wherever.mobile.core.designsystem.WhereverOutlinedButton
import com.wherever.mobile.feature.business.domain.CouponRedemption
import com.wherever.mobile.feature.business.domain.RedemptionRejection

/**
 * Canje de cupón en 50_NegCheckin (specs/nv-72, D-72a): solo aparece cuando el código no es de una reserva de hoy.
 * El botón canjea en el acto; el resultado queda en pantalla hasta cambiar el código.
 */
@Composable
internal fun CouponRedeemSection(state: CheckinUiState, onRedeem: () -> Unit) {
    when (val redemption = state.redemption) {
        null -> if (state.canRedeemCoupon || state.redeeming) {
            WhereverOutlinedButton(
                text = stringResource(
                    if (state.redeeming) R.string.business_redeem_coupon_working else R.string.business_redeem_coupon
                ),
                onClick = onRedeem,
                enabled = state.canRedeemCoupon,
                modifier = Modifier.fillMaxWidth(),
                tag = "checkin_redeem_coupon"
            )
        }
        is CouponRedemption.Accepted -> RedeemedCoupon(redemption)
        is CouponRedemption.Rejected -> ErrorBanner(
            stringResource(redemption.reason.message()),
            modifier = Modifier.testTag("checkin_coupon_rejected")
        )
    }
}

@Composable
private fun RedeemedCoupon(redemption: CouponRedemption.Accepted) {
    val coupon = redemption.coupon
    val note = stringResource(
        if (redemption.repeated) R.string.business_redeem_repeated else R.string.business_redeem_done
    )
    if (coupon == null) {
        // Un escaneo repetido puede llegar sin el cupón: basta con el aviso.
        Text(note, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("checkin_coupon_ok"))
        return
    }
    CouponTicket(
        badge = couponBadge(coupon.type, coupon.value),
        color = ticketColor(0),
        title = coupon.title,
        subtitle = note,
        modifier = Modifier.testTag("checkin_coupon_ok"),
        trailing = {
            StatusPill(stringResource(R.string.business_redeem_badge), container = MintTint, contentColor = Ink)
        }
    )
}

/** Texto propio para cada `motivo` del rojo de `validar`. */
internal fun RedemptionRejection.message(): Int = when (this) {
    RedemptionRejection.NOT_FOUND -> R.string.business_redeem_not_found
    RedemptionRejection.USED -> R.string.business_redeem_used
    RedemptionRejection.OTHER_BUSINESS -> R.string.business_redeem_other_business
    RedemptionRejection.EXPIRED -> R.string.business_redeem_expired
    RedemptionRejection.OUT_OF_HOURS -> R.string.business_redeem_out_of_hours
    RedemptionRejection.EXHAUSTED -> R.string.business_redeem_exhausted
    RedemptionRejection.OTHER -> R.string.business_redeem_other
}
