package com.wherever.mobile.feature.coupons.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.R
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.di.ApplicationScope
import com.wherever.mobile.core.location.LocationProvider
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.coupons.domain.CouponRepository
import com.wherever.mobile.feature.coupons.domain.CouponsTab
import com.wherever.mobile.feature.coupons.domain.Expiry
import com.wherever.mobile.feature.coupons.domain.NearbyCoupon
import com.wherever.mobile.feature.coupons.domain.SaveOutcome
import com.wherever.mobile.feature.coupons.domain.WalletCoupon
import com.wherever.mobile.feature.coupons.domain.expiryOf
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Tiempo para «Deshacer» antes del `DELETE` (specs/nv-79, D-79b: la API no restaura). */
const val REMOVE_UNDO_MS = 5_000L

/** Un cupón con su vigencia ya calculada con el reloj inyectado. */
data class CouponCard(val coupon: WalletCoupon, val expiry: Expiry)

/** Lo leído de una pestaña: null mientras no se ha pedido. */
data class CouponsPage(val items: List<CouponCard>, val cursor: String?)

/** Un cupón de «Cerca de ti» con su vigencia y su distancia (specs/nv-79). */
data class NearbyCard(val coupon: WalletCoupon, val expiry: Expiry, val distanceM: Int?)

/** «Cerca de ti»: [Hidden] sin ubicación (D-79c); [Loaded] puede venir vacía. */
sealed interface NearbySection {
    data object Hidden : NearbySection

    data object Loading : NearbySection

    data class Loaded(val items: List<NearbyCard>) : NearbySection

    data object Failed : NearbySection
}

/** Cupón quitado de la lista que aún se puede recuperar con «Deshacer», con su lugar en la lista. */
data class RemovedCoupon(val card: CouponCard, val index: Int)

data class CouponsUiState(
    val tab: CouponsTab = CouponsTab.AVAILABLE,
    val loading: Boolean = true,
    val pages: Map<CouponsTab, CouponsPage> = emptyMap(),
    val loadingMore: Boolean = false,
    val error: UiText? = null,
    val message: UiText? = null,
    val nearby: NearbySection = NearbySection.Hidden,
    /** Ids de cupones públicos que se están guardando. */
    val saving: Set<String> = emptySet(),
    val undoable: RemovedCoupon? = null
) {
    val current: List<CouponCard> get() = pages[tab]?.items.orEmpty()
    val cursor: String? get() = pages[tab]?.cursor

    /** "Disponibles (N)": solo se cuenta cuando ya se leyó la pestaña. */
    val availableCount: Int? get() = pages[CouponsTab.AVAILABLE]?.items?.size

    /** «Cerca de ti» sin los cupones que ya están en la cartera. */
    val nearbyItems: List<NearbyCard>
        get() {
            val saved = pages[CouponsTab.AVAILABLE]?.items.orEmpty().map { it.coupon.couponId }.toSet()
            return (nearby as? NearbySection.Loaded)?.items.orEmpty().filterNot { it.coupon.couponId in saved }
        }
}

/**
 * 29_Cupones: Disponibles y Usados de `GET /mis-cupones` (specs/nv-29), «Cerca de ti», «Guardar» y «Quitar» con
 * «Deshacer» (specs/nv-79). Quitar espera [REMOVE_UNDO_MS] en el alcance de la app: al salir, se borra igual.
 */
@Suppress("TooManyFunctions") // Un evento por control de 29_Cupones.
@HiltViewModel
class CouponsViewModel @Inject constructor(
    private val repository: CouponRepository,
    private val clock: Clock,
    private val location: LocationProvider,
    @ApplicationScope private val appScope: CoroutineScope
) : ViewModel() {
    private val mutableState = MutableStateFlow(CouponsUiState())
    val state: StateFlow<CouponsUiState> = mutableState.asStateFlow()
    private var job: Job? = null
    private var pendingRemove: Job? = null

    init {
        load()
        loadNearby()
    }

    fun load() {
        val tab = state.value.tab
        job?.cancel()
        mutableState.update { it.copy(loading = it.pages[tab] == null, error = null) }
        job = viewModelScope.launch {
            when (val page = repository.wallet(tab)) {
                is Result.Success -> mutableState.update { state ->
                    // Un cupón esperando «Deshacer» no vuelve a aparecer al recargar.
                    val items = page.data.items.toCards().filterNot { it.coupon.id == state.undoable?.card?.coupon?.id }
                    state.copy(loading = false, pages = state.pages + (tab to CouponsPage(items, page.data.nextCursor)))
                }
                is Result.Failure -> mutableState.update { state ->
                    // Si ya había datos de la pestaña se conservan y el error va en un aviso.
                    if (state.pages[tab] != null) {
                        state.copy(loading = false, message = page.error.toUiText())
                    } else {
                        state.copy(loading = false, error = page.error.toUiText())
                    }
                }
            }
        }
    }

    /** D-79c: solo con el permiso ya dado; 29_Cupones no lo pide. */
    fun loadNearby() {
        if (!location.hasPermission()) {
            mutableState.update { it.copy(nearby = NearbySection.Hidden) }
            return
        }
        mutableState.update { it.copy(nearby = NearbySection.Loading) }
        viewModelScope.launch {
            val point = location.current()
            if (point == null) {
                mutableState.update { it.copy(nearby = NearbySection.Hidden) }
                return@launch
            }
            val section = when (val result = repository.nearby(point.lat, point.lng)) {
                is Result.Success -> NearbySection.Loaded(result.data.map { it.toCard() })
                is Result.Failure -> NearbySection.Failed
            }
            mutableState.update { it.copy(nearby = section) }
        }
    }

    fun onTab(tab: CouponsTab) {
        if (tab == state.value.tab) return
        mutableState.update { it.copy(tab = tab, error = null) }
        load()
    }

    fun loadMore() {
        val tab = state.value.tab
        val cursor = state.value.cursor ?: return
        if (state.value.loadingMore) return
        mutableState.update { it.copy(loadingMore = true) }
        viewModelScope.launch {
            when (val page = repository.wallet(tab, cursor)) {
                is Result.Success -> mutableState.update {
                    val previous = it.pages[tab]?.items.orEmpty()
                    it.copy(
                        loadingMore = false,
                        pages =
                        it.pages + (tab to CouponsPage(previous + page.data.items.toCards(), page.data.nextCursor))
                    )
                }
                is Result.Failure -> mutableState.update {
                    it.copy(loadingMore = false, message = page.error.toUiText())
                }
            }
        }
    }

    /** «Guardar» de «Cerca de ti»: el cupón pasa a la cartera y sale de la lista (D-79a). */
    fun save(card: NearbyCard) {
        val id = card.coupon.couponId
        if (id in state.value.saving) return
        mutableState.update { it.copy(saving = it.saving + id) }
        viewModelScope.launch {
            val result = repository.save(id)
            mutableState.update { state ->
                val done = state.copy(saving = state.saving - id)
                when (result) {
                    is Result.Success -> when (val outcome = result.data) {
                        is SaveOutcome.Saved -> done.withSaved(outcome.coupon).copy(
                            message = UiText.Res(R.string.coupons_saved)
                        )
                        // Se oculta de «Cerca de ti» al recargar la cartera, que ya lo trae.
                        SaveOutcome.AlreadySaved -> done.copy(message = UiText.Res(R.string.coupons_already_saved))
                        SaveOutcome.Unavailable -> done.withoutNearby(id).copy(
                            message = UiText.Res(R.string.coupons_unavailable)
                        )
                    }
                    is Result.Failure -> done.copy(message = result.error.toUiText())
                }
            }
            // Ya estaba guardado: la cartera se vuelve a pedir para mostrarlo.
            if ((result as? Result.Success)?.data == SaveOutcome.AlreadySaved) load()
        }
    }

    /** «Quitar»: sale de la lista al momento y el `DELETE` espera a que venza «Deshacer» (D-79b). */
    fun remove(card: CouponCard) {
        pendingRemove?.let { job ->
            // Solo hay un «Deshacer» a la vez: el anterior se confirma ya.
            job.cancel()
            state.value.undoable?.let { previous -> appScope.launch { sendRemove(previous) } }
        }
        val page = state.value.pages[CouponsTab.AVAILABLE] ?: return
        val index = page.items.indexOfFirst { it.coupon.id == card.coupon.id }
        if (index < 0) return
        val removed = RemovedCoupon(card, index)
        mutableState.update {
            it.copy(
                undoable = removed,
                pages = it.pages + (CouponsTab.AVAILABLE to page.copy(items = page.items - card))
            )
        }
        pendingRemove = appScope.launch {
            delay(REMOVE_UNDO_MS)
            sendRemove(removed)
        }
    }

    fun undo() {
        val removed = state.value.undoable ?: return
        pendingRemove?.cancel()
        pendingRemove = null
        mutableState.update { it.copy(undoable = null).restored(removed) }
    }

    fun messageShown() = mutableState.update { it.copy(message = null) }

    private suspend fun sendRemove(removed: RemovedCoupon) {
        val result = repository.remove(removed.card.coupon.id)
        mutableState.update { state ->
            val cleared = if (state.undoable?.card?.coupon?.id == removed.card.coupon.id) {
                state.copy(undoable = null)
            } else {
                state
            }
            if (result is Result.Failure) {
                // No se pudo quitar: el cupón vuelve a la lista y se explica por qué.
                cleared.restored(removed).copy(message = result.error.toUiText())
            } else {
                cleared
            }
        }
    }

    private fun CouponsUiState.restored(removed: RemovedCoupon): CouponsUiState {
        val page = pages[CouponsTab.AVAILABLE] ?: return this
        if (page.items.any { it.coupon.id == removed.card.coupon.id }) return this
        val items = page.items.toMutableList().apply { add(removed.index.coerceAtMost(size), removed.card) }
        return copy(pages = pages + (CouponsTab.AVAILABLE to page.copy(items = items)))
    }

    /**
     * El cupón guardado va arriba en la cartera. Sigue en la lista de «Cerca de ti», que lo oculta mientras esté en la
     * cartera ([CouponsUiState.nearbyItems]): si se quita, vuelve a aparecer ahí.
     */
    private fun CouponsUiState.withSaved(coupon: WalletCoupon): CouponsUiState {
        val page = pages[CouponsTab.AVAILABLE] ?: CouponsPage(emptyList(), null)
        val card = CouponCard(coupon, expiryOf(coupon.expiresAt, clock))
        return copy(pages = pages + (CouponsTab.AVAILABLE to page.copy(items = listOf(card) + page.items)))
    }

    private fun CouponsUiState.withoutNearby(couponId: String): CouponsUiState {
        val loaded = nearby as? NearbySection.Loaded ?: return this
        return copy(nearby = loaded.copy(items = loaded.items.filterNot { it.coupon.couponId == couponId }))
    }

    private fun List<WalletCoupon>.toCards() = map { CouponCard(it, expiryOf(it.expiresAt, clock)) }

    private fun NearbyCoupon.toCard() = NearbyCard(coupon, expiryOf(coupon.expiresAt, clock), distanceM)
}
