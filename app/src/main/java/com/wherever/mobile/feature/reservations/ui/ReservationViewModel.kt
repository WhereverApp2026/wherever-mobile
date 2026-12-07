package com.wherever.mobile.feature.reservations.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.offline.domain.OfflineRepository
import com.wherever.mobile.feature.places.domain.PlacesRepository
import com.wherever.mobile.feature.reservations.domain.RefundQuote
import com.wherever.mobile.feature.reservations.domain.Reservation
import com.wherever.mobile.feature.reservations.domain.ReservationStatus
import com.wherever.mobile.feature.reservations.domain.ReservationsRepository
import com.wherever.mobile.feature.reservations.domain.TimeSlot
import com.wherever.mobile.feature.reservations.domain.canRegisterArrival
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReservationUiState(
    val reservation: Reservation? = null,
    val placeName: String? = null,
    val loading: Boolean = true,
    val loadError: UiText? = null,
    val working: Boolean = false,
    /** Cuánto se devuelve si cancela ahora; no nulo = diálogo abierto. */
    val cancelQuote: RefundQuote? = null,
    /** Hoja 38_CambiarHora; no nula = abierta. */
    val change: ChangeTimeState? = null,
    val message: UiText? = null,
    val error: UiText? = null,
    /** «Registrar llegada» en 26_DetReserva (specs/nv-71). */
    val canArrive: Boolean = false,
    /** Sin red: hora (HH:mm) del paquete del plan del que sale la reserva (specs/nv-81). */
    val savedAt: String? = null
)

/** 38_CambiarHora: día, turnos libres de ese día (sin la hora actual) y el elegido. */
data class ChangeTimeState(
    val dates: List<LocalDate>,
    val date: LocalDate,
    val slots: List<TimeSlot> = emptyList(),
    val loading: Boolean = true,
    val error: UiText? = null,
    val selected: TimeSlot? = null
)

/** Lo que la hoja 38_CambiarHora le pide al ViewModel. */
internal class ChangeTimeActions(
    val onDay: (LocalDate) -> Unit,
    val onSlot: (TimeSlot) -> Unit,
    val onRetry: () -> Unit,
    val onConfirm: () -> Unit,
    val onDismiss: () -> Unit
)

/** Cada cuánto se vuelve a pedir la reserva mientras se espera que el negocio registre la llegada (specs/nv-101). */
const val ARRIVAL_POLL_MS = 15_000L

/** 56_ReservaConfirmada y detalle (US-076, US-077, US-088). */
@Suppress("TooManyFunctions") // Un evento por control de 26, la hoja de cambiar hora y la pantalla visible.
@HiltViewModel
class ReservationViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ReservationsRepository,
    private val places: PlacesRepository,
    private val clock: Clock,
    private val offline: OfflineRepository
) : ViewModel() {
    private val reservationId: String = checkNotNull(savedStateHandle["id"])
    private val mutableState = MutableStateFlow(ReservationUiState())
    val state: StateFlow<ReservationUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    private var shownOnce = false
    private var watchJob: Job? = null

    /**
     * La pantalla se ve (specs/nv-101): al volver se pide de nuevo, y el día de una reserva confirmada se vuelve a
     * pedir cada [ARRIVAL_POLL_MS] para mostrar la llegada que registra el negocio (la API no avisa por push).
     */
    fun onVisible() {
        if (shownOnce) load() else shownOnce = true
        watchJob?.cancel()
        watchJob = viewModelScope.launch {
            while (true) {
                delay(ARRIVAL_POLL_MS)
                if (!state.value.awaitingArrival()) break
                load()
            }
        }
    }

    fun onHidden() {
        watchJob?.cancel()
        watchJob = null
    }

    fun load() {
        mutableState.update { it.copy(loading = it.reservation == null, loadError = null) }
        viewModelScope.launch {
            when (val result = repository.get(reservationId)) {
                is Result.Success -> {
                    mutableState.update { it.withReservation(result.data).copy(loading = false, savedAt = null) }
                    if (state.value.placeName == null) {
                        (places.detail(result.data.placeId) as? Result.Success)?.let { place ->
                            mutableState.update { it.copy(placeName = place.data.name) }
                        }
                    }
                }
                is Result.Failure -> showSavedOr(result.error)
            }
        }
    }

    /** Sin red, la reserva del paquete guardado del plan: solo se consulta (specs/nv-81, D-81b). */
    private suspend fun showSavedOr(error: AppError) {
        val saved = if (error is AppError.Network || error is AppError.Timeout) {
            offline.savedReservation(reservationId)
        } else {
            null
        }
        if (saved == null) {
            mutableState.update { it.copy(loading = false, loadError = error.toUiText()) }
            return
        }
        val time = DateTimeFormatter.ofPattern("HH:mm").withZone(clock.zone).format(saved.savedAt)
        mutableState.update {
            it.copy(
                reservation = saved.reservation,
                placeName = it.placeName ?: saved.placeName,
                loading = false,
                canArrive = false,
                savedAt = time
            )
        }
    }

    /** Antes de cancelar se muestra el reembolso exacto según la política (US-077). */
    fun askCancel() = working {
        when (val quote = repository.refundQuote(reservationId)) {
            is Result.Success -> mutableState.update { it.copy(cancelQuote = quote.data) }
            is Result.Failure -> mutableState.update { it.copy(error = quote.error.toUiText()) }
        }
    }

    fun dismissCancel() = mutableState.update { it.copy(cancelQuote = null) }

    fun confirmCancel(reason: String?) {
        mutableState.update { it.copy(cancelQuote = null) }
        working {
            when (val result = repository.cancel(reservationId, reason)) {
                is Result.Success -> mutableState.update {
                    it.withReservation(result.data).copy(message = UiText.Res(R.string.reservation_cancelled))
                }
                is Result.Failure -> mutableState.update { it.copy(error = result.error.toUiText()) }
            }
        }
    }

    private var slotsJob: Job? = null

    fun openChange() {
        val reservation = state.value.reservation ?: return
        val today = LocalDate.now(clock)
        val day = Instant.parse(reservation.dateTime).atZone(clock.zone).toLocalDate()
        val dates = (0 until RESERVE_DAYS).map { today.plusDays(it.toLong()) }
        mutableState.update { it.copy(change = ChangeTimeState(dates, maxOf(day, today)), error = null) }
        loadChangeSlots()
    }

    fun onChangeDay(date: LocalDate) {
        val change = state.value.change ?: return
        if (date == change.date) return
        mutableState.update { it.copy(change = change.copy(date = date, selected = null)) }
        loadChangeSlots()
    }

    fun onChangeSlot(slot: TimeSlot) {
        if (!slot.available) return
        mutableState.update { it.copy(change = it.change?.copy(selected = slot)) }
    }

    fun confirmChange() {
        state.value.change?.selected?.let(::changeTo)
    }

    fun loadChangeSlots() {
        val reservation = state.value.reservation ?: return
        val date = state.value.change?.date ?: return
        slotsJob?.cancel()
        mutableState.update { it.copy(change = it.change?.copy(loading = true, error = null)) }
        slotsJob = viewModelScope.launch {
            val result = repository.availability(reservation.placeId, date, reservation.people)
            mutableState.update { current ->
                val change = current.change ?: return@update current
                current.copy(
                    change = when (result) {
                        // La hora actual de la reserva no se ofrece.
                        is Result.Success -> change.copy(
                            loading = false,
                            slots = result.data.filter { it.time != reservation.dateTime }
                        )
                        is Result.Failure -> change.copy(
                            loading = false,
                            slots = emptyList(),
                            error = result.error.toUiText()
                        )
                    }
                )
            }
        }
    }

    fun dismissChange() {
        slotsJob?.cancel()
        mutableState.update { it.copy(change = null) }
    }

    fun changeTo(slot: TimeSlot) {
        val reservation = state.value.reservation ?: return
        if (!slot.available) return
        mutableState.update { it.copy(change = null) }
        working {
            when (val result = repository.changeTime(reservation, slot.time)) {
                is Result.Success -> mutableState.update {
                    it.withReservation(result.data).copy(message = UiText.Res(R.string.reservation_changed))
                }
                // Sin cupo o versión vieja: se vuelve a leer la reserva.
                is Result.Failure -> {
                    mutableState.update {
                        it.copy(
                            error = if (result.error is AppError.Conflict) {
                                UiText.Res(R.string.reserve_slot_taken)
                            } else {
                                result.error.toUiText()
                            }
                        )
                    }
                    if (result.error is AppError.Conflict) load()
                }
            }
        }
    }

    fun messageShown() = mutableState.update { it.copy(message = null) }

    private fun ReservationUiState.withReservation(reservation: Reservation) =
        copy(reservation = reservation, canArrive = reservation.canRegisterArrival(clock))

    /** Confirmada para hoy: el negocio puede registrar la llegada en cualquier momento. */
    private fun ReservationUiState.awaitingArrival(): Boolean {
        val current = reservation ?: return false
        val day = Instant.parse(current.dateTime).atZone(clock.zone).toLocalDate()
        return current.status == ReservationStatus.CONFIRMED && day == LocalDate.now(clock)
    }

    private fun working(block: suspend () -> Unit) {
        if (state.value.working) return
        mutableState.update { it.copy(working = true, error = null) }
        viewModelScope.launch {
            block()
            mutableState.update { it.copy(working = false) }
        }
    }
}
