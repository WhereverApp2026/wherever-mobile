package com.wherever.mobile.feature.plans.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ErrorBanner
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.FormScreen
import com.wherever.mobile.core.designsystem.InfoBanner
import com.wherever.mobile.core.designsystem.LoadingState
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.StatusPill
import com.wherever.mobile.core.designsystem.SurfaceCard
import com.wherever.mobile.core.designsystem.TopTitleRow
import com.wherever.mobile.core.designsystem.WhereverOutlinedButton
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverTextLink
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.core.ui.formatTime
import com.wherever.mobile.feature.plans.domain.PlanBooking
import com.wherever.mobile.feature.plans.domain.StopBooking
import com.wherever.mobile.feature.plans.domain.StopBookingStatus
import com.wherever.mobile.feature.plans.domain.StopReservation
import com.wherever.mobile.feature.reservations.ui.formatCents
import java.time.ZoneId

/** Lo que la pantalla de resumen puede abrir: la pasarela de nv-68 y el detalle de una reserva. */
data class PlanBookingNavigation(
    val onBack: () -> Unit = {},
    val onPay: (String) -> Unit = {},
    val onReservation: (String) -> Unit = {}
)

/** «Reservar el plan» y su resumen por parada (specs/nv-69). */
@Composable
fun PlanBookingRoute(navigation: PlanBookingNavigation, viewModel: PlanBookingViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    PlanBookingContent(state, navigation, onBook = viewModel::book, onRetryLoad = viewModel::load)
}

@Composable
internal fun PlanBookingContent(
    state: PlanBookingUiState,
    navigation: PlanBookingNavigation,
    onBook: () -> Unit = {},
    onRetryLoad: () -> Unit = {},
    zone: ZoneId = ZoneId.systemDefault()
) {
    val plan = state.plan
    val loadError = state.loadError
    when {
        plan == null && state.loading -> LoadingState()
        plan == null -> FormScreen {
            TopTitleRow(stringResource(R.string.plan_book_title), navigation.onBack)
            ErrorState(loadError?.asString().orEmpty(), onRetryLoad)
        }
        else -> FormScreen(footer = { BookingFooter(state, onBook) }) {
            TopTitleRow(stringResource(R.string.plan_book_title), navigation.onBack)
            Text(plan.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.testTag("booking_plan"))
            BookingHeader(state)
            state.error?.let { ErrorBanner(it.asString(), Modifier.testTag("booking_error")) }
            state.rows.forEach { row -> BookingRowCard(row, navigation, zone) }
        }
    }
}

@Composable
private fun BookingHeader(state: PlanBookingUiState) {
    val plan = state.plan ?: return
    val booking = state.booking
    when {
        state.sending -> InfoBanner(stringResource(R.string.plan_book_sending), tag = "booking_sending")
        booking == null && plan.isOwner -> Text(
            pluralStringResource(R.plurals.plan_book_intro, plan.people, plan.people),
            modifier = Modifier.testTag("booking_intro")
        )
        booking == null -> InfoBanner(stringResource(R.string.plan_book_owner_only), tag = "booking_owner_only")
        state.allBooked -> InfoBanner(stringResource(R.string.plan_book_all_done), tag = "booking_all_done")
        else -> Text(
            pluralStringResource(R.plurals.plan_book_count, state.rows.size, state.bookedCount, state.rows.size),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.testTag("booking_count")
        )
    }
    if (booking != null && booking.toPay > 0) {
        Text(
            pluralStringResource(R.plurals.plan_book_deposits, booking.toPay, formatCents(booking.depositTotalCents)),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("booking_deposits")
        )
    }
}

/** Un solo botón naranja: reservar, reintentar o reservar lo que falta (solo el dueño). */
@Composable
private fun BookingFooter(state: PlanBookingUiState, onBook: () -> Unit) {
    if (state.plan?.isOwner != true || state.allBooked) return
    val text = when {
        state.error != null -> R.string.common_retry
        state.booking != null -> R.string.plan_book_missing
        else -> R.string.plan_book
    }
    WhereverPrimaryButton(
        text = stringResource(text),
        onClick = onBook,
        enabled = state.canBook,
        loading = state.sending,
        tag = "booking_book"
    )
}

@Composable
private fun BookingRowCard(row: BookingRow, navigation: PlanBookingNavigation, zone: ZoneId) {
    val booking = row.booking
    SurfaceCard(modifier = Modifier.testTag("booking_stop_${row.stop.id}")) {
        Column(modifier = Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(
                row.stop.name.ifBlank { stringResource(R.string.reservation_place_fallback) },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                formatTime(row.stop.arrives, zone),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            BookingStatus(booking)
            val reservation = booking?.reservation
            when {
                booking != null && booking.needsDeposit && reservation != null -> WhereverOutlinedButton(
                    text = stringResource(R.string.plan_book_pay, formatCents(reservation.depositCents)),
                    onClick = { navigation.onPay(reservation.id) },
                    tag = "booking_pay_${row.stop.id}"
                )
                reservation != null -> WhereverTextLink(
                    stringResource(R.string.plan_book_view),
                    { navigation.onReservation(reservation.id) },
                    Modifier.testTag("booking_view_${row.stop.id}")
                )
            }
        }
    }
}

@Composable
private fun BookingStatus(booking: StopBooking?) {
    val status = booking?.status
    val failed = status != null && !status.booked
    StatusPill(
        text = stringResource(statusText(status)),
        container = if (failed) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.tertiaryContainer
        },
        contentColor = if (failed) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onTertiaryContainer
        },
        modifier = Modifier.testTag("booking_status")
    )
}

internal fun statusText(status: StopBookingStatus?): Int = when (status) {
    null -> R.string.plan_book_status_none
    StopBookingStatus.BOOKED -> R.string.plan_book_status_booked
    StopBookingStatus.AWAITING_DEPOSIT -> R.string.plan_book_status_awaiting
    StopBookingStatus.ALREADY_BOOKED -> R.string.plan_book_status_already
    StopBookingStatus.NOT_ACCEPTED -> R.string.plan_book_status_not_accepted
    StopBookingStatus.FULL -> R.string.plan_book_status_full
    StopBookingStatus.OUT_OF_HOURS -> R.string.plan_book_status_out_of_hours
    StopBookingStatus.FAILED -> R.string.plan_book_status_failed
}

@Preview(name = "Reservar el plan · resultado mixto")
@Preview(name = "Reservar el plan · resultado mixto (oscuro)", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun PlanBookingMixedPreview() {
    val plan = sampleFamilyPlan()
    val stops = plan.stops
    WhereverTheme {
        PlanBookingContent(
            PlanBookingUiState(
                loading = false,
                plan = plan,
                booking = PlanBooking(
                    listOf(
                        StopBooking(
                            stops[0].id,
                            stops[0].placeId,
                            StopBookingStatus.BOOKED,
                            StopReservation("r1", "W6N8PG", stops[0].arrives, 0)
                        ),
                        StopBooking(
                            stops[1].id,
                            stops[1].placeId,
                            StopBookingStatus.AWAITING_DEPOSIT,
                            StopReservation("r2", "K2M4QX", stops[1].arrives, PREVIEW_DEPOSIT)
                        ),
                        StopBooking(stops[2].id, stops[2].placeId, StopBookingStatus.NOT_ACCEPTED)
                    ),
                    depositTotalCents = PREVIEW_DEPOSIT,
                    toPay = 1
                )
            ),
            PlanBookingNavigation(),
            zone = PREVIEW_ZONE
        )
    }
}

private const val PREVIEW_DEPOSIT = 15_000L
