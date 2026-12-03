package com.wherever.mobile.feature.plans.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.R
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.core.location.LocationProvider
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.places.domain.PlacesRepository
import com.wherever.mobile.feature.plans.domain.DirectionsRepository
import com.wherever.mobile.feature.plans.domain.PlanTrip
import com.wherever.mobile.feature.plans.domain.PlansRepository
import com.wherever.mobile.feature.plans.domain.TravelMode
import com.wherever.mobile.feature.plans.domain.routeMode
import com.wherever.mobile.feature.plans.domain.trip
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlanTripUiState(
    val phase: RoutePhase = RoutePhase.LOADING,
    val stops: List<RouteTarget> = emptyList(),
    val origin: GeoPoint? = null,
    val selected: TravelMode = TravelMode.WALK,
    /** Recorrido por modo ya pedido; al cambiar de pestaña solo se piden los tramos que faltan. */
    val trips: Map<TravelMode, PlanTrip> = emptyMap(),
    val error: UiText? = null
) {
    val trip: PlanTrip? get() = trips[selected]
}

/**
 * «Tu recorrido» (specs/nv-94): todas las paradas encadenadas desde la ubicación actual. Lee `id`.
 * Pide solo el modo elegido (D-94a: como mucho 4 tramos por modo); la ubicación no se guarda.
 */
@HiltViewModel
class PlanTripViewModel @Inject constructor(
    private val plans: PlansRepository,
    private val places: PlacesRepository,
    private val directions: DirectionsRepository,
    private val location: LocationProvider,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val planId: String = checkNotNull(savedStateHandle["id"])
    private val mutableState = MutableStateFlow(PlanTripUiState())
    val state: StateFlow<PlanTripUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(phase = RoutePhase.LOADING, error = null) }
        viewModelScope.launch {
            if (state.value.stops.isEmpty()) {
                when (val result = loadRouteTargets(plans, places, planId)) {
                    is Result.Success -> mutableState.update {
                        it.copy(
                            stops = result.data,
                            selected = result.data.firstOrNull()?.mobility?.routeMode() ?: it.selected
                        )
                    }
                    is Result.Failure -> {
                        fail(result.error.toUiText())
                        return@launch
                    }
                }
            }
            locateAndRoute()
        }
    }

    /** Respuesta del diálogo de ubicación: con permiso se traza el recorrido; sin él se queda la explicación. */
    fun onPermissionResult() = load()

    fun select(mode: TravelMode) {
        mutableState.update {
            it.copy(selected = mode, phase = if (it.trips[mode] != null) RoutePhase.READY else it.phase)
        }
        if (state.value.trips[mode] == null && state.value.origin != null) {
            mutableState.update { it.copy(phase = RoutePhase.LOADING, error = null) }
            viewModelScope.launch { route(mode) }
        }
    }

    private suspend fun locateAndRoute() {
        if (state.value.stops.isEmpty()) {
            fail(UiText.Res(R.string.plan_empty_stops))
            return
        }
        if (!location.hasPermission()) {
            mutableState.update { it.copy(phase = RoutePhase.NEEDS_PERMISSION) }
            return
        }
        val origin = location.current()
        if (origin == null) {
            mutableState.update {
                it.copy(phase = RoutePhase.NO_LOCATION, error = UiText.Res(R.string.route_no_location))
            }
            return
        }
        mutableState.update { it.copy(origin = origin, trips = emptyMap()) }
        route(state.value.selected)
    }

    private suspend fun route(mode: TravelMode) {
        val origin = state.value.origin ?: return
        val points = listOf(origin) + state.value.stops.map { it.point }
        when (val result = directions.trip(points, mode)) {
            is Result.Success -> mutableState.update {
                it.copy(phase = RoutePhase.READY, trips = it.trips + (mode to result.data), error = null)
            }
            is Result.Failure -> fail(result.error.toUiText())
        }
    }

    private fun fail(error: UiText) = mutableState.update { it.copy(phase = RoutePhase.ERROR, error = error) }
}
