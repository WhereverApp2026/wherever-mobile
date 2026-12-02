package com.wherever.mobile.feature.business.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.business.domain.BusinessCouponsRepository
import com.wherever.mobile.feature.business.domain.Coupon
import com.wherever.mobile.feature.business.domain.CouponGroup
import com.wherever.mobile.feature.business.domain.CouponStats
import com.wherever.mobile.feature.business.domain.CouponStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CouponsUiState(
    val loading: Boolean = true,
    val error: UiText? = null,
    val coupons: List<Coupon> = emptyList(),
    val tab: CouponGroup = CouponGroup.ACTIVE,
    val toggling: Set<String> = emptySet(),
    val message: UiText? = null,
    /** Hoja con las estadísticas y «Borrar cupón» del cupón tocado (specs/nv-72, D-72b). */
    val selected: Coupon? = null,
    val stats: CouponStats? = null,
    val statsLoading: Boolean = false,
    val statsError: UiText? = null,
    val confirmDelete: Boolean = false,
    val deleting: Boolean = false
) {
    val visible: List<Coupon> get() = coupons.filter { it.status.group == tab }

    fun count(group: CouponGroup): Int = coupons.count { it.status.group == group }
}

/** 53_NegCupones (specs/nv-37): Activos, Programados y Terminados con interruptor activo/pausado. */
@HiltViewModel
class CouponsViewModel @Inject constructor(private val repository: BusinessCouponsRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(CouponsUiState())
    val state: StateFlow<CouponsUiState> = mutableState.asStateFlow()

    private var businessId: String? = null

    /** Se pide al abrir y al volver de 54_NegCrear. */
    fun start(id: String) {
        businessId = id
        load()
    }

    fun load() {
        val id = businessId ?: return
        mutableState.update { it.copy(loading = it.coupons.isEmpty(), error = null) }
        viewModelScope.launch {
            when (val result = repository.coupons(id)) {
                is Result.Success -> mutableState.update { it.copy(loading = false, coupons = result.data) }
                is Result.Failure -> mutableState.update { it.copy(loading = false, error = result.error.toUiText()) }
            }
        }
    }

    fun selectTab(tab: CouponGroup) = mutableState.update { it.copy(tab = tab) }

    /** Interruptor: activo ↔ pausado con `If-Match`. 409 (otra versión) recarga y avisa. */
    fun toggle(coupon: Coupon) {
        val id = businessId ?: return
        if (coupon.id in state.value.toggling || coupon.status.group != CouponGroup.ACTIVE) return
        val activate = coupon.status == CouponStatus.PAUSED
        mutableState.update { it.copy(toggling = it.toggling + coupon.id) }
        viewModelScope.launch {
            when (val result = repository.setActive(id, coupon, activate)) {
                is Result.Success -> mutableState.update { current ->
                    current.copy(
                        toggling = current.toggling - coupon.id,
                        coupons = current.coupons.map { if (it.id == coupon.id) result.data else it }
                    )
                }
                is Result.Failure -> {
                    val conflict = result.error is AppError.Conflict
                    mutableState.update {
                        it.copy(
                            toggling = it.toggling - coupon.id,
                            message = if (conflict) UiText.Res(R.string.coupons_changed) else result.error.toUiText()
                        )
                    }
                    if (conflict) load()
                }
            }
        }
    }

    fun messageShown() = mutableState.update { it.copy(message = null) }

    /** Tocar un cupón abre su hoja y pide sus estadísticas de 30 días. */
    fun open(coupon: Coupon) {
        val id = businessId ?: return
        mutableState.update {
            it.copy(selected = coupon, stats = null, statsLoading = true, statsError = null, confirmDelete = false)
        }
        viewModelScope.launch {
            val result = repository.stats(id, coupon.id)
            mutableState.update { current ->
                if (current.selected?.id != coupon.id) {
                    current
                } else {
                    when (result) {
                        is Result.Success -> current.copy(statsLoading = false, stats = result.data)
                        is Result.Failure -> current.copy(statsLoading = false, statsError = result.error.toUiText())
                    }
                }
            }
        }
    }

    fun closeDetail() = mutableState.update { it.copy(selected = null, stats = null, confirmDelete = false) }

    fun askDelete() = mutableState.update { it.copy(confirmDelete = it.selected != null) }

    fun cancelDelete() = mutableState.update { it.copy(confirmDelete = false) }

    /** `DELETE` con `If-Match`. Con canjes la API lo niega (409 `con_canjes`): se sugiere pausarlo. */
    fun delete() {
        val id = businessId ?: return
        val coupon = state.value.selected ?: return
        if (state.value.deleting) return
        mutableState.update { it.copy(deleting = true, confirmDelete = false) }
        viewModelScope.launch {
            when (val result = repository.delete(id, coupon)) {
                is Result.Success -> mutableState.update { current ->
                    current.copy(
                        deleting = false,
                        selected = null,
                        stats = null,
                        coupons = current.coupons.filterNot { it.id == coupon.id },
                        message = UiText.Res(R.string.coupon_deleted)
                    )
                }
                is Result.Failure -> {
                    val error = result.error
                    val hasRedemptions = error is AppError.Conflict &&
                        error.apiMessage.orEmpty().contains(WITH_REDEMPTIONS)
                    // Otra versión: la hoja se cierra para no reintentar con el `If-Match` viejo.
                    val stale = error is AppError.Conflict && !hasRedemptions
                    mutableState.update {
                        it.copy(
                            deleting = false,
                            selected = if (stale) null else it.selected,
                            stats = if (stale) null else it.stats,
                            message = when {
                                hasRedemptions -> UiText.Res(R.string.coupon_delete_has_redemptions)
                                error is AppError.Conflict -> UiText.Res(R.string.coupons_changed)
                                else -> error.toUiText()
                            }
                        )
                    }
                    if (stale) load()
                }
            }
        }
    }
}

/** El 409 de borrar un cupón con canjes empieza con `con_canjes` en el mensaje. */
private const val WITH_REDEMPTIONS = "con_canjes"
