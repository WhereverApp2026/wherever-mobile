package com.wherever.mobile.feature.business.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.BackCircleButton
import com.wherever.mobile.core.designsystem.ChipGroup
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.FormScreen
import com.wherever.mobile.core.designsystem.ListSkeleton
import com.wherever.mobile.core.designsystem.SelectChip
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.SurfaceCard
import com.wherever.mobile.core.designsystem.WhereverSnackbarHost
import com.wherever.mobile.core.designsystem.WhereverTextLink
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.feature.business.domain.BUSINESS_ZONE
import com.wherever.mobile.feature.business.domain.Charge
import com.wherever.mobile.feature.business.domain.ChargeStatus
import com.wherever.mobile.feature.business.domain.ChargeTotals
import java.time.Instant
import java.util.Locale

/** Cobros de reservas, desde 57_NegCobros (specs/nv-73). */
@Composable
internal fun ChargesRoute(businessId: String, onBack: () -> Unit, viewModel: ChargesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(businessId) { viewModel.start(businessId) }
    ChargesContent(
        state,
        ChargesActions(
            onBack = onBack,
            onRetry = viewModel::load,
            onPeriod = viewModel::onPeriod,
            onStatus = viewModel::onStatus,
            onMore = viewModel::loadMore,
            onMessageShown = viewModel::messageShown
        )
    )
}

@Composable
internal fun ChargesContent(state: ChargesUiState, actions: ChargesActions) {
    val snackbar = remember { SnackbarHostState() }
    val message = state.message?.asString()
    LaunchedEffect(message) {
        if (message != null) {
            snackbar.showSnackbar(message)
            actions.onMessageShown()
        }
    }
    val error = state.error
    FormScreen(footer = { WhereverSnackbarHost(snackbar) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackCircleButton(onClick = actions.onBack)
            Spacer(Modifier.width(Spacing.M))
            Text(stringResource(R.string.charges_title), style = MaterialTheme.typography.headlineMedium)
        }
        Filters(state, actions)
        when {
            state.loading -> ListSkeleton(rows = 4)
            error != null -> ErrorState(error.asString(), actions.onRetry, Modifier.heightIn(max = Sizes.HeroImage))
            else -> {
                state.totals?.let { Totals(it) }
                ChargeList(state, actions)
            }
        }
    }
}

@Composable
private fun Filters(state: ChargesUiState, actions: ChargesActions) {
    ChipGroup {
        ChargePeriod.entries.forEach { period ->
            SelectChip(
                stringResource(period.label()),
                state.period == period,
                { actions.onPeriod(period) },
                tag = "charges_period_${period.name.lowercase(Locale.ROOT)}"
            )
        }
    }
    ChipGroup {
        SelectChip(
            stringResource(R.string.charges_status_all),
            state.status == null,
            { actions.onStatus(null) },
            tag = "charges_status_all"
        )
        CHARGE_STATUS_FILTERS.forEach { status ->
            SelectChip(
                stringResource(status.label()),
                state.status == status,
                { actions.onStatus(status) },
                tag = "charges_status_${status.apiValue}"
            )
        }
    }
}

/** Totales del rango: solo los pagos cobrados. */
@Composable
private fun Totals(totals: ChargeTotals) {
    SurfaceCard(modifier = Modifier.testTag("charges_totals")) {
        Column(modifier = Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Text(
                pluralStringResource(R.plurals.charges_paid_count, totals.payments, totals.payments),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            AmountRow(R.string.charges_deposit, totals.deposit)
            AmountRow(R.string.charges_refunds, -totals.refunds)
            AmountRow(R.string.charges_fee, -totals.fee)
            AmountRow(R.string.charges_net, totals.net, bold = true)
        }
    }
}

@Composable
private fun ChargeList(state: ChargesUiState, actions: ChargesActions) {
    SurfaceCard(modifier = Modifier.testTag("charges_list")) {
        Column(modifier = Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (state.empty) {
                Text(
                    stringResource(R.string.charges_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("charges_empty")
                )
            }
            state.items.forEachIndexed { index, charge ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ChargeRow(charge)
            }
            if (state.nextCursor != null) {
                WhereverTextLink(
                    stringResource(R.string.charges_more),
                    onClick = actions.onMore,
                    enabled = !state.loadingMore,
                    modifier = Modifier.testTag("charges_more")
                )
            }
        }
    }
}

@Composable
private fun ChargeRow(charge: Charge) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.XS),
        modifier = Modifier.fillMaxWidth().testTag("charge_${charge.id}")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                charge.chargedAt?.dayText().orEmpty(),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                charge.status?.let { stringResource(it.label()) }.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val details = listOfNotNull(
            charge.reservationAt?.let { stringResource(R.string.charges_reservation, it.dayText(), it.hourText()) },
            charge.cardLast4?.let { stringResource(R.string.charges_card, charge.cardBrand.orEmpty().brand(), it) }
        )
        if (details.isNotEmpty()) {
            Text(
                details.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        AmountRow(R.string.charges_deposit, charge.deposit)
        if (charge.refunds > 0) AmountRow(R.string.charges_refunds, -charge.refunds)
        AmountRow(R.string.charges_fee, -charge.fee)
        AmountRow(R.string.charges_net, charge.net, bold = true)
    }
}

@Composable
private fun AmountRow(label: Int, cents: Long, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(label), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            if (cents < 0) "−${(-cents).asMoney()}" else cents.asMoney(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
    }
}

private fun Instant.dayText(): String = atZone(BUSINESS_ZONE).toLocalDate().shortText()

private fun Instant.hourText(): String = atZone(BUSINESS_ZONE).toLocalDateTime().hourText()

/** «visa» → «Visa». */
private fun String.brand(): String = replaceFirstChar { it.titlecase(MexicanSpanish) }

private fun ChargePeriod.label(): Int = when (this) {
    ChargePeriod.ALL -> R.string.charges_period_all
    ChargePeriod.LAST_7_DAYS -> R.string.charges_period_week
    ChargePeriod.THIS_MONTH -> R.string.charges_period_month
    ChargePeriod.LAST_MONTH -> R.string.charges_period_last_month
}

internal fun ChargeStatus.label(): Int = when (this) {
    ChargeStatus.PENDING -> R.string.charges_status_pending
    ChargeStatus.PROCESSING -> R.string.charges_status_processing
    ChargeStatus.PAID -> R.string.charges_status_paid
    ChargeStatus.DECLINED -> R.string.charges_status_declined
    ChargeStatus.PARTLY_REFUNDED -> R.string.charges_status_partly_refunded
    ChargeStatus.REFUNDED -> R.string.charges_status_refunded
}

@Preview(name = "57_NegCobros · cobros claro")
@Preview(name = "57_NegCobros · cobros oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun ChargesPreview() {
    WhereverTheme { ChargesContent(sampleCharges(), ChargesActions()) }
}

@Preview(name = "57_NegCobros · sin cobros")
@Composable
internal fun ChargesEmptyPreview() {
    WhereverTheme {
        ChargesContent(
            ChargesUiState(loading = false, period = ChargePeriod.LAST_MONTH, totals = ChargeTotals(0, 0, 0, 0, 0)),
            ChargesActions()
        )
    }
}

internal fun sampleCharges() = ChargesUiState(
    loading = false,
    items = listOf(
        Charge(
            id = "pay1",
            reservationAt = Instant.parse("2026-12-03T21:00:00Z"),
            chargedAt = Instant.parse("2026-12-03T20:23:59Z"),
            deposit = 6_000,
            refunds = 0,
            fee = 600,
            net = 5_400,
            status = ChargeStatus.PAID,
            cardBrand = "visa",
            cardLast4 = "4242"
        ),
        Charge(
            id = "pay2",
            reservationAt = Instant.parse("2026-12-02T16:00:00Z"),
            chargedAt = Instant.parse("2026-12-02T15:13:44Z"),
            deposit = 6_000,
            refunds = 3_000,
            fee = 600,
            net = 2_400,
            status = ChargeStatus.PARTLY_REFUNDED
        )
    ),
    totals = ChargeTotals(payments = 2, deposit = 12_000, refunds = 3_000, fee = 1_200, net = 7_800),
    nextCursor = "c2"
)
