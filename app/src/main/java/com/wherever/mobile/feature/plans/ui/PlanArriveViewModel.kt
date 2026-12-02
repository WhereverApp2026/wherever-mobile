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
import com.wherever.mobile.feature.plans.domain.Directions
import com.wherever.mobile.feature.plans.domain.DirectionsRepository
import com.wherever.mobile.feature.plans.domain.PlansRepository
import com.wherever.mobile.feature.plans.domain.TravelMode
import com.wherever.mobile.feature.plans.domain.routeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Lo que muestra la hoja de 15_Llegar y 18_Navegando antes de tener ruta. */
enum class RoutePhase { LOADING, NEEDS_PERMISSION, NO_LOCATION, READY, ERROR }

data class PlanArriveUiState(
    val phase: RoutePhase = RoutePhase.LOADING,
    val target: RouteTarget? = null,
    val origin: GeoPoint? = null,
    val selected: TravelMode = TravelMode.WALK,
    /** Una ruta por pestaña; la que falló no está. */
    val routes: Map<TravelMode, Directions> = emptyMap(),
    /** Hora de llegada (ISO, UTC) con la ruta elegida. */
    val arrivesAt: String? = null,
    val error: UiText? = null
) {
    val route: Directions? get() = routes[selected]
}

/**
 * 15_Llegar (specs/nv-30, D-30k): ruta desde la ubicación actual a una parada, con a pie, coche y bus.
 * Lee `id` y `stopId`. La ubicación solo viaja en la consulta de la ruta; no se guarda.
 */
@HiltViewModel
class PlanArriveViewModel @Inject constructor(
    private val plans: PlansRepository,
    private val places: PlacesRepository,
    private val directions: DirectionsRepository,
    private val location: LocationProvider,
    private val clock: Clock,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val planId: String = checkNotNull(savedStateHandle["id"])
    private val stopId: String = checkNotNull(savedStateHandle["stopId"])
    private val mutableState = MutableStateFlow(PlanArriveUiState())
    val state: StateFlow<PlanArriveUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(phase = RoutePhase.LOADING, error = null) }
        viewModelScope.launch {
            val target = state.value.target ?: when (val result = loadRouteTarget(plans, places, planId, stopId)) {
                is Result.Success -> result.data.also { found ->
                    mutableState.update { it.copy(target = found, selected = found.mobility.routeMode()) }
                }
                is Result.Failure -> {
                    mutableState.update { it.copy(phase = RoutePhase.ERROR, error = result.error.toUiText()) }
                    return@launch
                }
            }
            locateAndRoute(target)
        }
    }

    /** Respuesta del diálogo de ubicación: con permiso se traza la ruta; sin él se queda la explicación. */
    fun onPermissionResult() = load()

    fun select(mode: TravelMode) = mutableState.update { it.copy(selected = mode).withArrival() }

    private suspend fun locateAndRoute(target: RouteTarget) {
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
        val results = TravelMode.tabs.map { mode ->
            viewModelScope.async { mode to directions.route(origin, target.point, mode) }
        }.awaitAll()
        val routes = results.mapNotNull { (mode, result) ->
            (result as? Result.Success)?.data?.let { mode to it }
        }.toMap()
        val failure = results.firstNotNullOfOrNull { (_, result) -> (result as? Result.Failure)?.error }
        mutableState.update {
            it.copy(
                phase = if (routes.isEmpty()) RoutePhase.ERROR else RoutePhase.READY,
                origin = origin,
                routes = routes,
                error = if (routes.isEmpty()) failure?.toUiText() else null
            ).withArrival()
        }
    }

    private fun PlanArriveUiState.withArrival() =
        copy(arrivesAt = route?.let { clock.instant().plusSeconds(it.seconds.toLong()).toString() })
}
