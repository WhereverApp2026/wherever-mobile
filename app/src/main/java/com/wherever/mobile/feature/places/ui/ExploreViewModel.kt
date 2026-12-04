package com.wherever.mobile.feature.places.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.core.location.LocationProvider
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.places.domain.Category
import com.wherever.mobile.feature.places.domain.PlaceCard
import com.wherever.mobile.feature.places.domain.PlaceCount
import com.wherever.mobile.feature.places.domain.PlaceFilters
import com.wherever.mobile.feature.places.domain.PlacesRepository
import com.wherever.mobile.feature.places.domain.RecentSearch
import com.wherever.mobile.feature.places.domain.SortOrder
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal const val SEARCH_DEBOUNCE_MILLIS = 400L
internal const val MIN_QUERY_LENGTH = 2
internal const val NEARBY_RADIUS_METERS = 2_000

/** Espera entre cambios de 31_Filtros antes de contar (nv-84). */
internal const val COUNT_DEBOUNCE_MILLIS = 300L

/** Filtros de sí o no de Explorar. */
enum class FilterFlag { OPEN_NOW, SEAL }

/**
 * 31_Filtros abierta (nv-84): los filtros que se están armando y cuántos lugares dejan. `count` nulo con
 * `counting` falso = no se pudo contar; el botón dice «Ver lugares» sin número.
 */
data class FilterSheet(val draft: PlaceFilters, val count: PlaceCount? = null, val counting: Boolean = true)

/** Lo que 31_Filtros le pide a Explorar. */
data class FilterSheetActions(
    val onClose: () -> Unit,
    val onClear: () -> Unit,
    val onNearby: () -> Unit,
    val onCategory: (String) -> Unit,
    val onMaxPrice: (Int) -> Unit,
    val onToggle: (FilterFlag) -> Unit,
    val onApply: () -> Unit
)

data class ExploreUiState(
    val query: String = "",
    val filters: PlaceFilters = PlaceFilters(),
    val categories: List<Category> = emptyList(),
    val results: List<PlaceCard> = emptyList(),
    val nextCursor: String? = null,
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val error: UiText? = null,
    val recentSearches: List<RecentSearch> = emptyList(),
    val recentlyViewed: List<PlaceCard> = emptyList(),
    val hasLocation: Boolean = false,
    val filterSheet: FilterSheet? = null,
    /** Aviso de una acción que falló sin vaciar la lista (p. ej. «Borrar vistos»). */
    val notice: UiText? = null
) {
    val searching: Boolean get() = query.trim().length >= MIN_QUERY_LENGTH

    /** US-187: sin resultados con algo escrito o con filtros puestos. */
    val showEmpty: Boolean get() = !loading && error == null && results.isEmpty()
}

/**
 * Explorar: lista con filtros (US-028), búsqueda (US-027), recientes (US-034) y vacío útil (US-187); 31_Filtros con
 * «Ver N lugares» y «Borrar vistos» (nv-84).
 */
@Suppress("TooManyFunctions")
@HiltViewModel
class ExploreViewModel @Inject constructor(
    private val repository: PlacesRepository,
    private val location: LocationProvider,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val mutableState = MutableStateFlow(
        ExploreUiState(
            query = savedStateHandle.get<String>("query").orEmpty(),
            filters = PlaceFilters(
                category = savedStateHandle.get<String>("category")?.takeIf { it.isNotBlank() },
                seal = savedStateHandle.get<Boolean>("seal") == true
            )
        )
    )
    val state: StateFlow<ExploreUiState> = mutableState.asStateFlow()

    private var near: GeoPoint? = null
    private var loadJob: Job? = null
    private var countJob: Job? = null

    init {
        viewModelScope.launch {
            near = location.current()
            mutableState.update { it.copy(hasLocation = near != null) }
            reload(debounce = false)
        }
        viewModelScope.launch {
            (repository.categories() as? Result.Success)?.let { r ->
                mutableState.update { it.copy(categories = r.data) }
            }
        }
        loadRecents()
    }

    fun onQueryChange(query: String) {
        mutableState.update { it.copy(query = query) }
        reload(debounce = true)
    }

    fun onRecentSearch(text: String) {
        mutableState.update { it.copy(query = text) }
        reload(debounce = false)
    }

    fun onCategory(id: String?) = updateFilters { it.copy(category = id.takeIf { c -> c != it.category }) }

    fun onMaxPrice(level: Int?) = updateFilters { it.copy(maxPriceLevel = level.takeIf { l -> l != it.maxPriceLevel }) }

    /** «Abierto ahora» y «Con Sello»: se prenden y apagan igual. */
    fun onToggle(flag: FilterFlag) = updateFilters {
        when (flag) {
            FilterFlag.OPEN_NOW -> it.copy(openNow = !it.openNow)
            FilterFlag.SEAL -> it.copy(seal = !it.seal)
        }
    }

    fun onNearby() = updateFilters {
        it.copy(radiusMeters = NEARBY_RADIUS_METERS.takeIf { _ -> it.radiusMeters == null })
    }

    fun onOrder(order: SortOrder?) = updateFilters { it.copy(order = order.takeIf { o -> o != it.order }) }

    fun clearFilters() {
        mutableState.update { it.copy(query = "", filters = PlaceFilters()) }
        reload(debounce = false)
    }

    fun clearRecentSearches() {
        mutableState.update { it.copy(recentSearches = emptyList()) }
        viewModelScope.launch { repository.clearRecentSearches() }
    }

    /** «Borrar vistos» (nv-84): se quita de inmediato y vuelve si la API falla. */
    fun clearRecentlyViewed() {
        val before = state.value.recentlyViewed
        mutableState.update { it.copy(recentlyViewed = emptyList(), notice = null) }
        viewModelScope.launch {
            val result = repository.clearRecentlyViewed()
            if (result is Result.Failure) {
                mutableState.update { it.copy(recentlyViewed = before, notice = result.error.toUiText()) }
            }
        }
    }

    fun openFilters() {
        mutableState.update { it.copy(filterSheet = FilterSheet(draft = it.filters)) }
        recount(debounce = false)
    }

    fun closeFilters() {
        countJob?.cancel()
        mutableState.update { it.copy(filterSheet = null) }
    }

    fun draftCategory(id: String) = updateDraft { it.copy(category = id.takeIf { c -> c != it.category }) }

    fun draftMaxPrice(level: Int) = updateDraft { it.copy(maxPriceLevel = level.takeIf { l -> l != it.maxPriceLevel }) }

    fun draftToggle(flag: FilterFlag) = updateDraft {
        when (flag) {
            FilterFlag.OPEN_NOW -> it.copy(openNow = !it.openNow)
            FilterFlag.SEAL -> it.copy(seal = !it.seal)
        }
    }

    fun draftNearby() = updateDraft {
        it.copy(radiusMeters = NEARBY_RADIUS_METERS.takeIf { _ -> it.radiusMeters == null })
    }

    /** «Limpiar» de 31_Filtros: deja el orden, que no es un filtro. */
    fun clearDraft() = updateDraft { PlaceFilters(order = it.order) }

    /** «Ver N lugares»: aplica lo armado y cierra la hoja. */
    fun applyFilters() {
        val draft = state.value.filterSheet?.draft ?: return
        countJob?.cancel()
        mutableState.update { it.copy(filters = draft, filterSheet = null) }
        reload(debounce = false)
    }

    fun retry() = reload(debounce = false)

    fun loadMore() {
        val current = state.value
        val cursor = current.nextCursor ?: return
        if (current.loadingMore || current.searching) return
        mutableState.update { it.copy(loadingMore = true) }
        viewModelScope.launch {
            when (val result = repository.list(current.filters, near, cursor)) {
                is Result.Success -> mutableState.update {
                    it.copy(
                        loadingMore = false,
                        results = it.results + result.data.items,
                        nextCursor = result.data.nextCursor
                    )
                }
                is Result.Failure -> mutableState.update {
                    it.copy(loadingMore = false, error = result.error.toUiText())
                }
            }
        }
    }

    private fun updateFilters(change: (PlaceFilters) -> PlaceFilters) {
        mutableState.update { it.copy(filters = change(it.filters)) }
        reload(debounce = false)
    }

    private fun updateDraft(change: (PlaceFilters) -> PlaceFilters) {
        mutableState.update { s -> s.copy(filterSheet = s.filterSheet?.let { it.copy(draft = change(it.draft)) }) }
        recount(debounce = true)
    }

    /**
     * `GET /lugares/conteo` con lo armado, la misma ubicación y el mismo radio que la lista. Con texto escrito la
     * lista viene de `GET /lugares/buscar` y el conteo no coincidiría: no se cuenta.
     */
    private fun recount(debounce: Boolean) {
        countJob?.cancel()
        val sheet = state.value.filterSheet ?: return
        if (state.value.searching) {
            mutableState.update { it.copy(filterSheet = sheet.copy(count = null, counting = false)) }
            return
        }
        mutableState.update { it.copy(filterSheet = sheet.copy(counting = true)) }
        countJob = viewModelScope.launch {
            if (debounce) delay(COUNT_DEBOUNCE_MILLIS)
            val result = repository.count(sheet.draft, near)
            mutableState.update { s ->
                s.copy(
                    filterSheet = s.filterSheet?.copy(count = (result as? Result.Success)?.data, counting = false)
                )
            }
        }
    }

    private fun loadRecents() {
        viewModelScope.launch {
            (repository.recentSearches() as? Result.Success)?.let { r ->
                mutableState.update { it.copy(recentSearches = r.data) }
            }
        }
        viewModelScope.launch {
            (repository.recentlyViewed() as? Result.Success)?.let { r ->
                mutableState.update { it.copy(recentlyViewed = r.data) }
            }
        }
    }

    private fun reload(debounce: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (debounce) delay(SEARCH_DEBOUNCE_MILLIS)
            mutableState.update { it.copy(loading = true, error = null) }
            val current = state.value
            if (current.searching) {
                when (val result = repository.search(current.query)) {
                    is Result.Success -> {
                        val filtered = result.data.filter { current.filters.matches(it) }
                        mutableState.update { it.copy(loading = false, results = filtered, nextCursor = null) }
                    }
                    is Result.Failure -> fail(result)
                }
            } else {
                when (val result = repository.list(current.filters, near, cursor = null)) {
                    is Result.Success -> mutableState.update {
                        it.copy(loading = false, results = result.data.items, nextCursor = result.data.nextCursor)
                    }
                    is Result.Failure -> fail(result)
                }
            }
        }
    }

    private fun fail(result: Result.Failure) {
        mutableState.update { it.copy(loading = false, results = emptyList(), error = result.error.toUiText()) }
    }
}

/** `GET /lugares/buscar` no recibe filtros: se aplican sobre la página que llega. */
internal fun PlaceFilters.matches(place: PlaceCard): Boolean = (category == null || place.category == category) &&
    (maxPriceLevel == null || place.priceLevel <= maxPriceLevel) &&
    (!openNow || place.openNow) &&
    (!seal || place.seal)
