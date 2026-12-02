package com.wherever.mobile.feature.business.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ConfirmDialog
import com.wherever.mobile.core.designsystem.Danger
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.ListSkeleton
import com.wherever.mobile.core.designsystem.Mint
import com.wherever.mobile.core.designsystem.RouteBlue
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.Sunset
import com.wherever.mobile.core.designsystem.WhereverBottomSheet
import com.wherever.mobile.core.designsystem.WhereverOutlinedButton
import com.wherever.mobile.feature.business.domain.Coupon
import com.wherever.mobile.feature.business.domain.CouponStats

/**
 * Hoja de un cupón en 53_NegCupones (specs/nv-72, D-72b): vistas, guardados y canjes de 30 días, por día, y
 * «Borrar cupón» con confirmación. Figma no la dibuja; usa los componentes de 56_NegStats.
 */
@Composable
internal fun CouponStatsSheet(state: CouponsUiState, actions: CouponsActions) {
    val coupon = state.selected ?: return
    WhereverBottomSheet(onDismissRequest = actions.onCloseDetail, tag = "coupon_stats_sheet") {
        Text(coupon.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            stringResource(R.string.coupon_stats_title),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val stats = state.stats
        val error = state.statsError
        when {
            state.statsLoading -> ListSkeleton(rows = 2)
            error != null -> ErrorState(
                error.asString(),
                { actions.onOpen(coupon) },
                Modifier.heightIn(max = Sizes.HeroImage)
            )
            stats != null -> StatsContent(stats)
        }
        WhereverOutlinedButton(
            text = stringResource(R.string.coupon_delete),
            onClick = actions.onAskDelete,
            enabled = !state.deleting,
            contentColor = Danger,
            borderColor = Danger,
            modifier = Modifier.fillMaxWidth(),
            tag = "coupon_delete"
        )
    }
    if (state.confirmDelete) DeleteDialog(coupon, actions)
}

@Composable
private fun StatsContent(stats: CouponStats) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.fillMaxWidth()) {
        StatTile(stats.views.toString(), R.string.coupon_stats_views, RouteBlue, Modifier.weight(1f))
        StatTile(stats.saves.toString(), R.string.coupon_stats_saves, Sunset, Modifier.weight(1f))
        StatTile(stats.redemptions.toString(), R.string.coupon_stats_redemptions, Mint, Modifier.weight(1f))
    }
    val active = stats.days.filterNot { it.isEmpty }.sortedByDescending { it.day }
    if (active.isEmpty()) {
        Text(
            stringResource(R.string.coupon_stats_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("coupon_stats_empty")
        )
        return
    }
    Text(stringResource(R.string.coupon_stats_by_day), style = MaterialTheme.typography.titleSmall)
    active.forEach { day ->
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(day.day.shortText(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.coupon_stats_day, day.views, day.saves, day.redemptions),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DeleteDialog(coupon: Coupon, actions: CouponsActions) {
    ConfirmDialog(
        title = stringResource(R.string.coupon_delete_confirm_title),
        message = stringResource(R.string.coupon_delete_confirm_text),
        confirmText = stringResource(R.string.coupon_delete_confirm),
        onConfirm = actions.onDelete,
        onDismiss = actions.onCancelDelete,
        modifier = Modifier.testTag("coupon_delete_dialog_${coupon.id}")
    )
}
