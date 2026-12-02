package com.wherever.mobile.feature.reservations.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.places.domain.PlacesRepository
import com.wherever.mobile.feature.reservations.domain.PaymentState
import com.wherever.mobile.feature.reservations.domain.PaymentStatus
import com.wherever.mobile.feature.reservations.domain.PaymentsConfig
import com.wherever.mobile.feature.reservations.domain.Reservation
import com.wherever.mobile.feature.reservations.domain.ReservationStatus
import com.wherever.mobile.feature.reservations.domain.ReservationsRepository
import com.wherever.mobile.feature.reservations.domain.awaitingDeposit
import com.wherever.mobile.feature.reservations.domain.depositPaid
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Espera entre consultas del estado y tope: ~20 s antes de decir «sigue procesando». */
internal const val PAYMENT_POLL_DELAY_MS = 2_000L
internal const val PAYMENT_POLL_MAX = 10

/** Por qué se llegó a 36_PagoError. Con [EXPIRED] la reserva ya no está apartada: no hay «Reintentar». */
enum class PaymentFailure { REJECTED, CANCELED, EXPIRED }

/** Cómo se cerró la PaymentSheet; la pantalla traduce el resultado de Stripe a esto. */
enum class PaymentSheetOutcome { COMPLETED, CANCELED, FAILED }

sealed interface PaymentStage {
    /** 35_Pasarela con «Pagar». */
    data object Review : PaymentStage

    /** Pidiendo el cobro a la API o con la hoja de Stripe abierta: el botón no se repite. */
    data object Paying : PaymentStage

    /** La hoja se cerró bien: se consulta el estado hasta tener uno final. */
    data object Confirming : PaymentStage

    /** Se llegó al tope sin estado final: el cobro lo confirma el webhook. */
    data object Processing : PaymentStage

    /** 36_PagoError. */
    data class Failed(val reason: PaymentFailure) : PaymentStage
}

data class PaymentUiState(
    val reservation: Reservation? = null,
    val placeName: String? = null,
    val loading: Boolean = true,
    val loadError: UiText? = null,
    val stage: PaymentStage = PaymentStage.Review,
    /** Sin llave publicable en esta build: el botón queda apagado con aviso. */
    val paymentsEnabled: Boolean = true,
    val error: UiText? = null
) {
    val canPay: Boolean
        get() = paymentsEnabled && reservation?.awaitingDeposit == true && stage == PaymentStage.Review
}

/**
 * Lo que necesita la PaymentSheet. Vive solo en el evento que la abre: no entra al estado, a rutas ni a logs,
 * y [toString] no muestra el `client_secret` (specs/nv-68 §5).
 */
class PaymentSheetRequest(val publishableKey: String, val clientSecret: String, val merchantName: String) {
    override fun toString(): String = "PaymentSheetRequest(merchantName=$merchantName)"
}

/** 35_Pasarela y 36_PagoError (nv-68): cobra el anticipo con la PaymentSheet de Stripe y confirma el estado. */
@HiltViewModel
class PaymentViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ReservationsRepository,
    private val places: PlacesRepository,
    private val config: PaymentsConfig
) : ViewModel() {
    private val reservationId: String = checkNotNull(savedStateHandle["reservationId"])
    private val mutableState = MutableStateFlow(PaymentUiState(paymentsEnabled = config.enabled))
    val state: StateFlow<PaymentUiState> = mutableState.asStateFlow()

    private val sheetChannel = Channel<PaymentSheetRequest>(Channel.BUFFERED)

    /** Abre la PaymentSheet con el `client_secret` del intento. */
    val sheet = sheetChannel.receiveAsFlow()

    private val confirmedChannel = Channel<String>(Channel.BUFFERED)

    /** Id de la reserva confirmada: la pantalla abre 23_Confirmacion. */
    val confirmed = confirmedChannel.receiveAsFlow()

    /** Pago del intento en curso; cada intento nuevo pide otro con otra llave. */
    private var paymentId: String? = null

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(loading = true, loadError = null) }
        viewModelScope.launch {
            when (val result = repository.get(reservationId)) {
                is Result.Success -> onReservation(result.data)
                is Result.Failure -> mutableState.update {
                    it.copy(loading = false, loadError = result.error.toUiText())
                }
            }
        }
    }

    private suspend fun onReservation(reservation: Reservation) {
        mutableState.update { it.copy(loading = false, reservation = reservation) }
        when {
            reservation.depositPaid -> confirmedChannel.send(reservation.id)
            !reservation.awaitingDeposit -> fail(PaymentFailure.EXPIRED)
        }
        if (state.value.placeName == null) {
            (places.detail(reservation.placeId) as? Result.Success)?.let { place ->
                mutableState.update { it.copy(placeName = place.data.name) }
            }
        }
    }

    /** «Pagar» y «Reintentar»: cada intento lleva un `Idempotency-Key` nuevo. */
    fun pay() {
        val current = state.value
        val failure = (current.stage as? PaymentStage.Failed)?.reason
        val ready = current.stage == PaymentStage.Review || (failure != null && failure != PaymentFailure.EXPIRED)
        if (!ready || !config.enabled || current.reservation?.awaitingDeposit != true) return
        mutableState.update { it.copy(stage = PaymentStage.Paying, error = null) }
        viewModelScope.launch {
            when (val result = repository.startPayment(reservationId, UUID.randomUUID().toString())) {
                is Result.Success -> {
                    paymentId = result.data.paymentId
                    sheetChannel.send(
                        PaymentSheetRequest(
                            config.publishableKey,
                            result.data.clientSecret,
                            state.value.placeName.orEmpty()
                        )
                    )
                }
                is Result.Failure -> onStartFailure(result.error)
            }
        }
    }

    private suspend fun onStartFailure(error: AppError) {
        when (error) {
            // 410 `apartado_vencido`.
            is AppError.Gone -> fail(PaymentFailure.EXPIRED)
            // 409 `ya_pagada` o `estado_no_permite`: la reserva dice cuál.
            is AppError.Conflict -> when (val fresh = repository.get(reservationId)) {
                is Result.Success -> {
                    mutableState.update { it.copy(reservation = fresh.data) }
                    if (fresh.data.depositPaid) confirmedChannel.send(reservationId) else fail(PaymentFailure.EXPIRED)
                }
                is Result.Failure -> backToReview(error)
            }
            else -> backToReview(error)
        }
    }

    private fun backToReview(error: AppError) =
        mutableState.update { it.copy(stage = PaymentStage.Review, error = error.toUiText()) }

    fun onSheetResult(outcome: PaymentSheetOutcome) {
        if (state.value.stage != PaymentStage.Paying) return
        when (outcome) {
            PaymentSheetOutcome.COMPLETED -> confirm()
            PaymentSheetOutcome.CANCELED -> fail(PaymentFailure.CANCELED)
            // Tarjeta rechazada o 3D Secure fallido: la reserva sigue apartada hasta su vencimiento.
            PaymentSheetOutcome.FAILED -> fail(PaymentFailure.REJECTED)
        }
    }

    /** Consulta `GET /pagos/{id}/estado` con espera corta y tope; el webhook es quien confirma. */
    private fun confirm() {
        val id = paymentId ?: return
        mutableState.update { it.copy(stage = PaymentStage.Confirming) }
        viewModelScope.launch {
            repeat(PAYMENT_POLL_MAX) { attempt ->
                if (attempt > 0) delay(PAYMENT_POLL_DELAY_MS)
                val status = (repository.paymentStatus(id) as? Result.Success)?.data
                if (status != null && settle(status)) return@launch
            }
            mutableState.update { it.copy(stage = PaymentStage.Processing) }
        }
    }

    /** `true` si el estado ya es final. */
    private suspend fun settle(status: PaymentStatus): Boolean = when {
        status.state == PaymentState.APPROVED || status.reservationStatus == ReservationStatus.CONFIRMED -> {
            confirmedChannel.send(reservationId)
            true
        }
        status.state == PaymentState.REJECTED -> {
            fail(PaymentFailure.REJECTED)
            true
        }
        // Pago tardío sin cupo (la API reembolsa) o apartado vencido.
        status.reservationStatus == ReservationStatus.CANCELLED ||
            status.reservationStatus == ReservationStatus.EXPIRED -> {
            fail(PaymentFailure.EXPIRED)
            true
        }
        else -> false
    }

    private fun fail(reason: PaymentFailure) {
        paymentId = null
        mutableState.update { it.copy(stage = PaymentStage.Failed(reason)) }
    }
}
