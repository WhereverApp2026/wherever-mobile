package com.wherever.mobile.feature.reservations.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stripe.android.PaymentConfiguration
import com.stripe.android.paymentsheet.PaymentSheet
import com.stripe.android.paymentsheet.PaymentSheetResult
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.BackCircleButton
import com.wherever.mobile.core.designsystem.ErrorBanner
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.FormScreen
import com.wherever.mobile.core.designsystem.InfoBanner
import com.wherever.mobile.core.designsystem.LoadingState
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.SurfaceCard
import com.wherever.mobile.core.designsystem.TopTitleRow
import com.wherever.mobile.core.designsystem.WhereverOutlinedButton
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.ui.formatDate
import com.wherever.mobile.core.ui.formatTime
import com.wherever.mobile.feature.reservations.domain.Reservation
import java.time.ZoneId

/**
 * 35_Pasarela y 36_PagoError (nv-68). La tarjeta solo la ve la PaymentSheet de Stripe: la app nunca toca
 * número ni CVC (PCI SAQ A) y el `client_secret` solo pasa del evento a la hoja.
 */
@Composable
fun PaymentRoute(
    onBack: () -> Unit,
    onOpenReservation: (String) -> Unit,
    viewModel: PaymentViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val onResult by rememberUpdatedState(viewModel::onSheetResult)
    val sheet = PaymentSheet.Builder { result -> onResult(result.toOutcome()) }.build()
    val merchantFallback = stringResource(R.string.payment_merchant_fallback)
    LaunchedEffect(viewModel) { viewModel.confirmed.collect(onOpenReservation) }
    LaunchedEffect(viewModel, sheet) {
        viewModel.sheet.collect { request ->
            PaymentConfiguration.init(context, request.publishableKey)
            val merchant = request.merchantName.ifBlank { merchantFallback }
            sheet.presentWithPaymentIntent(request.clientSecret, PaymentSheet.Configuration.Builder(merchant).build())
        }
    }
    val reservation = state.reservation
    val loadError = state.loadError
    when {
        state.loading -> LoadingState()
        reservation == null && loadError != null -> FormScreen {
            BackCircleButton(onClick = onBack)
            ErrorState(loadError.asString(), viewModel::load)
        }
        reservation != null -> when (val stage = state.stage) {
            is PaymentStage.Failed -> PaymentError(stage.reason, reservation, viewModel::pay, onOpenReservation)
            PaymentStage.Confirming -> Confirming()
            PaymentStage.Processing -> Processing(reservation, onOpenReservation)
            else -> Checkout(reservation, state, viewModel::pay, onBack)
        }
    }
}

private fun PaymentSheetResult.toOutcome(): PaymentSheetOutcome = when (this) {
    is PaymentSheetResult.Completed -> PaymentSheetOutcome.COMPLETED
    is PaymentSheetResult.Canceled -> PaymentSheetOutcome.CANCELED
    is PaymentSheetResult.Failed -> PaymentSheetOutcome.FAILED
}

/** 35_Pasarela: total, negocio, fecha, aviso de seguridad y «Pagar». */
@Composable
private fun Checkout(reservation: Reservation, state: PaymentUiState, onPay: () -> Unit, onBack: () -> Unit) {
    val zone = remember { ZoneId.systemDefault() }
    val amount = formatCents(reservation.depositCents)
    FormScreen(
        footer = {
            WhereverPrimaryButton(
                text = stringResource(R.string.payment_pay, amount),
                onClick = onPay,
                enabled = state.canPay,
                loading = state.stage == PaymentStage.Paying,
                tag = "payment_pay"
            )
        }
    ) {
        TopTitleRow(stringResource(R.string.payment_title), onBack)
        SurfaceCard(modifier = Modifier.testTag("payment_summary")) {
            Column(modifier = Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(
                    state.placeName ?: stringResource(R.string.reservation_place_fallback),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    stringResource(
                        R.string.reservation_when,
                        formatDate(reservation.dateTime, zone),
                        formatTime(reservation.dateTime, zone)
                    )
                )
                Text(pluralStringResource(R.plurals.reserve_people_count, reservation.people, reservation.people))
                Text(stringResource(R.string.payment_total_label), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    amount,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.testTag("payment_total")
                )
            }
        }
        reservation.holdExpiresAt?.let { HeldUntil(it, zone) }
        InfoBanner(
            stringResource(R.string.payment_secure_notice),
            icon = Icons.Outlined.Lock,
            container = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            tag = "payment_secure"
        )
        if (!state.paymentsEnabled) {
            ErrorBanner(stringResource(R.string.payment_not_configured))
        }
        state.error?.let { ErrorBanner(it.asString()) }
    }
}

@Composable
private fun HeldUntil(expiresAt: String, zone: ZoneId) {
    InfoBanner(stringResource(R.string.payment_held_until, formatTime(expiresAt, zone)), icon = Icons.Outlined.Info)
}

@Composable
private fun Confirming() {
    FormScreen {
        Text(stringResource(R.string.payment_confirming), style = MaterialTheme.typography.titleMedium)
        LoadingState(modifier = Modifier.testTag("payment_confirming"))
    }
}

/** Sin estado final tras el tope: el webhook confirma la reserva; la persona la revisa en su detalle. */
@Composable
private fun Processing(reservation: Reservation, onOpenReservation: (String) -> Unit) {
    FormScreen(
        footer = {
            WhereverPrimaryButton(
                text = stringResource(R.string.payment_view_reservation),
                onClick = { onOpenReservation(reservation.id) },
                tag = "payment_view_reservation"
            )
        }
    ) {
        Text(stringResource(R.string.payment_processing_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.payment_processing_body), modifier = Modifier.testTag("payment_processing"))
    }
}

/** 36_PagoError: no hubo cargo; con el apartado vigente se puede reintentar con otra llave. */
@Composable
private fun PaymentError(
    reason: PaymentFailure,
    reservation: Reservation,
    onRetry: () -> Unit,
    onOpenReservation: (String) -> Unit
) {
    val zone = remember { ZoneId.systemDefault() }
    FormScreen(
        footer = {
            if (reason != PaymentFailure.EXPIRED) {
                WhereverPrimaryButton(
                    text = stringResource(R.string.payment_retry),
                    onClick = onRetry,
                    tag = "payment_retry"
                )
            }
            WhereverOutlinedButton(
                text = stringResource(R.string.payment_back_to_reservation),
                onClick = { onOpenReservation(reservation.id) },
                tag = "payment_back"
            )
        }
    ) {
        Text(
            stringResource(
                if (reason == PaymentFailure.EXPIRED) R.string.payment_expired_title else R.string.payment_error_title
            ),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.testTag("payment_error")
        )
        Text(
            stringResource(
                when (reason) {
                    PaymentFailure.REJECTED -> R.string.payment_error_rejected
                    PaymentFailure.CANCELED -> R.string.payment_error_canceled
                    PaymentFailure.EXPIRED -> R.string.payment_error_expired
                }
            )
        )
        if (reason != PaymentFailure.EXPIRED) {
            reservation.holdExpiresAt?.let { HeldUntil(it, zone) }
        }
    }
}
