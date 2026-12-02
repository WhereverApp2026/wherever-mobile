package com.wherever.mobile.feature.reservations.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ErrorBanner
import com.wherever.mobile.core.designsystem.InfoBanner
import com.wherever.mobile.core.designsystem.LoadingState
import com.wherever.mobile.core.designsystem.ScreenPadding
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.WhereverBottomSheet
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverTextButton
import com.wherever.mobile.core.designsystem.WhereverTextLink
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.core.ui.formatDate
import com.wherever.mobile.core.ui.formatTime
import com.wherever.mobile.feature.reservations.domain.CancellationPolicy
import com.wherever.mobile.feature.reservations.domain.Reservation
import com.wherever.mobile.feature.reservations.domain.ReservationStatus
import com.wherever.mobile.feature.reservations.domain.TimeSlot
import java.time.LocalDate
import java.time.ZoneId

/** 38_CambiarHora: día, hora disponible, política y «Confirmar cambio». */
@Composable
internal fun ChangeTimeSheet(
    reservation: Reservation,
    change: ChangeTimeState,
    working: Boolean,
    zone: ZoneId,
    actions: ChangeTimeActions
) {
    WhereverBottomSheet(onDismissRequest = actions.onDismiss, tag = "change_time_sheet") {
        ChangeTimeContent(reservation, change, working, zone, actions)
    }
}

@Composable
private fun ColumnScope.ChangeTimeContent(
    reservation: Reservation,
    change: ChangeTimeState,
    working: Boolean,
    zone: ZoneId,
    actions: ChangeTimeActions
) {
    Text(stringResource(R.string.reservation_change), style = MaterialTheme.typography.titleLarge)
    Text(
        stringResource(
            R.string.reservation_change_now,
            formatDate(reservation.dateTime, zone),
            formatTime(reservation.dateTime, zone),
            pluralStringResource(R.plurals.reserve_people_count, reservation.people, reservation.people)
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("change_time_now")
    )
    Label(R.string.reserve_day)
    Days(change.dates, change.date, actions.onDay)
    Label(R.string.reserve_time)
    Slots(change, zone, actions)
    InfoBanner(
        stringResource(
            R.string.reservation_change_policy,
            reservation.policy.percentBefore,
            reservation.policy.hoursLimit,
            reservation.policy.percentAfter
        ),
        tag = "change_time_policy"
    )
    WhereverPrimaryButton(
        text = stringResource(R.string.reservation_change_confirm),
        onClick = actions.onConfirm,
        enabled = change.selected != null && !working,
        loading = working,
        tag = "change_time_confirm"
    )
    WhereverTextButton(onClick = actions.onDismiss, modifier = Modifier.testTag("change_time_dismiss")) {
        Text(stringResource(R.string.common_cancel))
    }
}

@Composable
private fun Slots(change: ChangeTimeState, zone: ZoneId, actions: ChangeTimeActions) {
    val error = change.error
    when {
        change.loading -> LoadingState()
        error != null -> {
            ErrorBanner(error.asString())
            WhereverTextLink(stringResource(R.string.common_retry), actions.onRetry)
        }
        change.slots.none { it.available } -> Text(
            stringResource(R.string.reserve_no_slots),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("change_time_no_slots")
        )
        else -> SlotGrid(change.slots, change.selected?.time, zone, actions.onSlot)
    }
}

private val PREVIEW_SLOTS = listOf(
    TimeSlot("2026-12-02T19:00:00Z", available = true, freeSeats = 4),
    TimeSlot("2026-12-02T20:00:00Z", available = true, freeSeats = 2),
    TimeSlot("2026-12-02T21:00:00Z", available = false, freeSeats = 0),
    TimeSlot("2026-12-02T22:00:00Z", available = true, freeSeats = 6)
)

/** 38_CambiarHora con un turno elegido (sin la hoja modal: Roborazzi no captura otra ventana). */
@Composable
internal fun ChangeTimeSheetPreview() {
    val reservation = Reservation(
        id = "r1",
        code = "HRPX7M",
        placeId = "p1",
        dateTime = "2026-12-02T18:00:00Z",
        people = 2,
        note = null,
        status = ReservationStatus.CONFIRMED,
        holdExpiresAt = null,
        depositCents = 0,
        policy = CancellationPolicy("flexible", hoursLimit = 24, percentBefore = 100, percentAfter = 50),
        refundCents = 0,
        canChange = true,
        canCancel = true,
        version = 1
    )
    val today = LocalDate.parse("2026-12-02")
    val change = ChangeTimeState(
        dates = (0 until RESERVE_DAYS).map { today.plusDays(it.toLong()) },
        date = today,
        slots = PREVIEW_SLOTS,
        loading = false,
        selected = PREVIEW_SLOTS[1]
    )
    WhereverTheme {
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.L),
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = ScreenPadding, vertical = Spacing.L)
        ) {
            ChangeTimeContent(
                reservation,
                change,
                working = false,
                zone = ZoneId.of("America/Mexico_City"),
                actions = ChangeTimeActions({}, {}, {}, {}, {})
            )
        }
    }
}
