package com.wherever.mobile.feature.business.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.business.domain.BUSINESS_ZONE
import com.wherever.mobile.feature.business.domain.BusinessOpsRepository
import com.wherever.mobile.feature.business.domain.Charge
import com.wherever.mobile.feature.business.domain.ChargeFilter
import com.wherever.mobile.feature.business.domain.ChargeStatus
import com.wherever.mobile.feature.business.domain.ChargeTotals
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Periodos de la lista de cobros; las fechas salen del día de hoy en la Ciudad de México. */
enum class ChargePeriod { ALL, LAST_7_DAYS, THIS_MONTH, LAST_MONTH }

/** Estados que se pueden filtrar (los demás salen en «Todos»). */
internal val CHARGE_STATUS_FILTERS = listOf(
    ChargeStatus.PAID,
    ChargeStatus.PENDING,
    ChargeStatus.DECLINED,
    ChargeStatus.PARTLY_REFUNDED,
    ChargeStatus.REFUNDED
)

private const val LAST_DAYS = 6L

/** Eventos de la lista de cobros. */
internal data class ChargesActions(
    val onBack: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onPeriod: (ChargePeriod) -> Unit = {},
    val onStatus: (ChargeStatus?) -> Unit = {},
    val onMore: () -> Unit = {},
    val onMessageShown: () -> Unit = {}
)

data class ChargesUiState(
    val loading: Boolean = true,
    val error: UiText? = null,
    val period: ChargePeriod = ChargePeriod.ALL,
    val status: ChargeStatus? = null,
    val items: List<Charge> = emptyList(),
    val totals: ChargeTotals? = null,
    val nextCursor: String? = null,
    val loadingMore: Boolean = false,
    val message: UiText? = null
) {
    val empty: Boolean get() = !loading && error == null && items.isEmpty()
}

/**
 * Cobros de reservas de 57_NegCobros (specs/nv-73): anticipo, reembolsos, comisión y neto de cada pago, con totales
 * del rango y filtros de periodo y estado (`GET /negocios/{id}/cobros`, paginado). Los montos no se registran.
 */
@HiltViewModel
class ChargesViewModel @Inject constructor(private val repository: BusinessOpsRepository, private val clock: Clock) :
    ViewModel() {
    private val mutableState = MutableStateFlow(ChargesUiState())
    val state: StateFlow<ChargesUiState> = mutableState.asStateFlow()

    private var businessId: String? = null
    private var loadJob: Job? = null

    fun start(id: String) {
        if (businessId == id) return
        businessId = id
        load()
    }

    fun onPeriod(period: ChargePeriod) {
        if (period == state.value.period) return
        mutableState.update { it.copy(period = period) }
        load()
    }

    /** Tocar el estado elegido lo quita. */
    fun onStatus(status: ChargeStatus?) {
        mutableState.update { it.copy(status = status.takeIf { s -> s != it.status }) }
        load()
    }

    fun load() {
        val id = businessId ?: return
        val filter = filter()
        loadJob?.cancel()
        mutableState.update { it.copy(loading = true, error = null, nextCursor = null) }
        loadJob = viewModelScope.launch {
            when (val result = repository.charges(id, filter, cursor = null)) {
                is Result.Success -> mutableState.update {
                    it.copy(
                        loading = false,
                        items = result.data.items,
                        totals = result.data.totals,
                        nextCursor = result.data.nextCursor
                    )
                }
                is Result.Failure -> mutableState.update {
                    it.copy(loading = false, items = emptyList(), totals = null, error = result.error.toUiText())
                }
            }
        }
    }

    fun loadMore() {
        val id = businessId ?: return
        val current = state.value
        val cursor = current.nextCursor ?: return
        if (current.loadingMore || current.loading) return
        mutableState.update { it.copy(loadingMore = true) }
        viewModelScope.launch {
            when (val result = repository.charges(id, filter(), cursor)) {
                is Result.Success -> mutableState.update {
                    it.copy(
                        loadingMore = false,
                        items = it.items + result.data.items,
                        nextCursor = result.data.nextCursor
                    )
                }
                is Result.Failure -> mutableState.update {
                    it.copy(loadingMore = false, message = result.error.toUiText())
                }
            }
        }
    }

    fun messageShown() = mutableState.update { it.copy(message = null) }

    private fun filter(): ChargeFilter {
        val today = LocalDate.now(clock.withZone(BUSINESS_ZONE))
        val (from, to) = when (state.value.period) {
            ChargePeriod.ALL -> null to null
            ChargePeriod.LAST_7_DAYS -> today.minusDays(LAST_DAYS) to today
            ChargePeriod.THIS_MONTH -> today.withDayOfMonth(1) to today
            ChargePeriod.LAST_MONTH -> today.minusMonths(1).withDayOfMonth(1).let {
                it to it.plusMonths(1).minusDays(1)
            }
        }
        return ChargeFilter(from, to, state.value.status)
    }
}
