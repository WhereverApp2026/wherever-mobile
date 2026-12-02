package com.wherever.mobile.feature.plans.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.plans.domain.Plan
import com.wherever.mobile.feature.plans.domain.PlanBooking
import com.wherever.mobile.feature.plans.domain.PlanBookingRepository
import com.wherever.mobile.feature.plans.domain.PlanStop
import com.wherever.mobile.feature.plans.domain.PlansRepository
import com.wherever.mobile.feature.plans.domain.StopBooking
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Una parada del plan con lo que pasó al reservarla; sin [booking] = «Sin reservar». */
data class BookingRow(val stop: PlanStop, val booking: StopBooking?)

data class PlanBookingUiState(
    val loading: Boolean = true,
    val plan: Plan? = null,
    val booking: PlanBooking? = null,
    val sending: Boolean = false,
    /** Falló el último intento de reservar (sin red, 403, 422, 429…): se ofrece «Reintentar». */
    val error: UiText? = null,
    val loadError: UiText? = null
) {
    val rows: List<BookingRow>
        get() = plan?.stops.orEmpty().sortedBy { it.arrives }.map { stop ->
            BookingRow(stop, booking?.stops?.firstOrNull { it.stopId == stop.id })
        }

    val bookedCount: Int get() = rows.count { it.booking?.status?.booked == true }

    val allBooked: Boolean get() = rows.isNotEmpty() && bookedCount == rows.size

    /** Solo el dueño reserva el plan (la API da 403 a los demás); con todo reservado no hay nada que mandar. */
    val canBook: Boolean get() = plan?.isOwner == true && rows.isNotEmpty() && !allBooked && !sending
}

/** Reservar todo un plan y su resumen por parada (specs/nv-69): 39_Plan y la tarjeta de 45_GrupoChat. */
@HiltViewModel
class PlanBookingViewModel @Inject constructor(
    private val plans: PlansRepository,
    private val bookings: PlanBookingRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val planId: String = checkNotNull(savedStateHandle["id"])
    private val bookOnOpen: Boolean = savedStateHandle["book"] ?: false
    private val mutableState = MutableStateFlow(PlanBookingUiState())
    val state: StateFlow<PlanBookingUiState> = mutableState.asStateFlow()

    init {
        load(book = bookOnOpen)
    }

    fun load() = load(book = false)

    /** Desde 39_Plan ([book]) se reserva al abrir, salvo que ya haya un resumen: entonces se muestra ese. */
    private fun load(book: Boolean) {
        mutableState.update { it.copy(loading = it.plan == null, loadError = null) }
        viewModelScope.launch {
            when (val result = plans.get(planId)) {
                is Result.Failure -> mutableState.update {
                    it.copy(loading = false, loadError = result.error.toUiText())
                }
                is Result.Success -> {
                    val summary = (bookings.summary(planId) as? Result.Success)?.data
                    mutableState.update { it.copy(loading = false, plan = result.data, booking = summary) }
                    if (book && summary == null) book()
                }
            }
        }
    }

    /** Al volver de la pasarela (nv-68) o de otra pantalla: el estado de cada reserva al día. */
    fun refresh() {
        if (state.value.plan == null || state.value.sending) return
        viewModelScope.launch {
            val summary = bookings.summary(planId)
            if (summary is Result.Success && !state.value.sending) {
                mutableState.update { it.copy(booking = summary.data) }
            }
        }
    }

    /** «Reservar el plan», «Reintentar» y «Reservar lo que falta»: cada intento lleva un `Idempotency-Key` nuevo. */
    fun book() {
        val current = state.value
        if (current.plan?.isOwner != true || current.sending) return
        mutableState.update { it.copy(sending = true, error = null) }
        viewModelScope.launch {
            when (val result = bookings.book(planId, UUID.randomUUID().toString())) {
                is Result.Success -> mutableState.update { it.copy(sending = false, booking = result.data) }
                is Result.Failure -> mutableState.update { it.copy(sending = false, error = result.error.toUiText()) }
            }
        }
    }
}
