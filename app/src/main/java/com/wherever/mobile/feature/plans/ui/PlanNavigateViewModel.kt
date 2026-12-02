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
import com.wherever.mobile.feature.plans.domain.NavigationProgress
import com.wherever.mobile.feature.plans.domain.PlansRepository
import com.wherever.mobile.feature.plans.domain.TravelMode
import com.wherever.mobile.feature.plans.domain.progress
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Entre dos rutas recalculadas pasa al menos esto (la API deja 60 por hora por persona). */
private const val RECALC_SECONDS = 30L
private val RECALC_GAP: Duration = Duration.ofSeconds(RECALC_SECONDS)

data class PlanNavigateUiState(
    val phase: RoutePhase = RoutePhase.LOADING,
    val target: RouteTarget? = null,
    val mode: TravelMode = TravelMode.WALK,
    val route: Directions? = null,
    val position: GeoPoint? = null,
    val progress: NavigationProgress? = null,
    /** Hora de llegada (ISO, UTC) con lo que falta. */
    val arrivesAt: String? = null,
    /** El mapa sigue a la persona; al moverlo con el dedo deja de seguirla hasta «Recentrar». */
    val following: Boolean = true,
    /** Sube cada vez que se pide ver toda la ruta. */
    val overview: Int = 0,
    val recalculating: Boolean = false,
    val precise: Boolean = false,
    val error: UiText? = null
)

/**
 * 18_Navegando (specs/nv-30, D-30k): sigue la ubicación, calcula el paso siguiente y pide otra ruta al salirse
 * del trazo. Lee `id`, `stopId` y `mode`. La ubicación no se guarda ni se registra.
 */
@HiltViewModel
class PlanNavigateViewModel @Inject constructor(
    private val plans: PlansRepository,
    private val places: PlacesRepository,
    private val directions: DirectionsRepository,
    private val location: LocationProvider,
    private val clock: Clock,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val planId: String = checkNotNull(savedStateHandle["id"])
    private val stopId: String = checkNotNull(savedStateHandle["stopId"])
    private val mutableState = MutableStateFlow(
        PlanNavigateUiState(mode = TravelMode.from(savedStateHandle.get<String>("mode")))
    )
    val state: StateFlow<PlanNavigateUiState> = mutableState.asStateFlow()
    private var lastRequest: Instant? = null
    private var tracking: Job? = null

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(phase = RoutePhase.LOADING, error = null) }
        viewModelScope.launch {
            when (val result = loadRouteTarget(plans, places, planId, stopId)) {
                is Result.Success -> {
                    mutableState.update { it.copy(target = result.data, precise = location.hasPrecisePermission()) }
                    track()
                }
                is Result.Failure ->
                    mutableState.update { it.copy(phase = RoutePhase.ERROR, error = result.error.toUiText()) }
            }
        }
    }

    fun recenter() = mutableState.update { it.copy(following = true) }

    fun showOverview() = mutableState.update { it.copy(following = false, overview = it.overview + 1) }

    /** La persona movió el mapa con el dedo. */
    fun onMapMoved() = mutableState.update { it.copy(following = false) }

    private suspend fun track() {
        if (!location.hasPermission()) {
            mutableState.update { it.copy(phase = RoutePhase.NEEDS_PERMISSION) }
            return
        }
        // Sin señal todavía: la última posición conocida sirve para trazar la primera ruta.
        location.current()?.let { onPosition(it) }
        tracking?.cancel()
        tracking = viewModelScope.launch { location.updates().collect { onPosition(it) } }
        if (state.value.position == null) {
            mutableState.update {
                it.copy(phase = RoutePhase.NO_LOCATION, error = UiText.Res(R.string.route_no_location))
            }
        }
    }

    private suspend fun onPosition(point: GeoPoint) {
        mutableState.update { it.copy(position = point) }
        val route = state.value.route
        val progress = route?.progress(point)
        when {
            route == null -> request(point)
            progress?.offRoute == true && canRecalculate() -> {
                mutableState.update { it.copy(progress = progress).withArrival() }
                request(point)
            }
            else -> mutableState.update { it.copy(progress = progress).withArrival() }
        }
    }

    private fun canRecalculate(): Boolean {
        val last = lastRequest ?: return true
        return Duration.between(last, clock.instant()) >= RECALC_GAP
    }

    private suspend fun request(from: GeoPoint) {
        val target = state.value.target ?: return
        if (state.value.recalculating) return
        lastRequest = clock.instant()
        mutableState.update { it.copy(recalculating = it.route != null) }
        when (val result = directions.route(from, target.point, state.value.mode)) {
            is Result.Success -> mutableState.update {
                it.copy(
                    phase = RoutePhase.READY,
                    route = result.data,
                    progress = result.data.progress(it.position ?: from),
                    recalculating = false,
                    error = null
                ).withArrival()
            }
            is Result.Failure -> mutableState.update {
                // Con una ruta en pantalla se sigue con ella; sin ruta no hay nada que mostrar.
                if (it.route != null) {
                    it.copy(recalculating = false)
                } else {
                    it.copy(phase = RoutePhase.ERROR, recalculating = false, error = result.error.toUiText())
                }
            }
        }
    }

    private fun PlanNavigateUiState.withArrival() =
        copy(arrivesAt = progress?.let { clock.instant().plusSeconds(it.remainingSeconds.toLong()).toString() })
}
