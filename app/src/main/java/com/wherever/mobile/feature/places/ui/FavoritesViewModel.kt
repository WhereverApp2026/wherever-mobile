package com.wherever.mobile.feature.places.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.places.domain.FavoritePlace
import com.wherever.mobile.feature.places.domain.FavoritesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Espera entre teclas antes de buscar en favoritos (nv-84). */
internal const val FAVORITES_SEARCH_DEBOUNCE_MILLIS = 300L

data class FavoritesUiState(
    val loading: Boolean = true,
    val items: List<FavoritePlace> = emptyList(),
    val error: UiText? = null,
    val query: String = "",
    /** Lo que devolvió `GET /favoritos/buscar`; `null` mientras no hay 2 letras (se ve la lista completa). */
    val results: List<FavoritePlace>? = null,
    val searching: Boolean = false
) {
    val searchActive: Boolean get() = query.trim().length >= MIN_QUERY_LENGTH

    /** La lista que se ve: la búsqueda si hay, si no todos. */
    val shown: List<FavoritePlace> get() = if (searchActive) results.orEmpty() else items

    /** Ningún favorito empieza con lo escrito. */
    val noMatches: Boolean get() = searchActive && !searching && results?.isEmpty() == true
}

/** US-029: lugares guardados; buscador con `GET /favoritos/buscar` (nv-84). */
@HiltViewModel
class FavoritesViewModel @Inject constructor(private val repository: FavoritesRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(FavoritesUiState())
    val state: StateFlow<FavoritesUiState> = mutableState.asStateFlow()

    private var searchJob: Job? = null

    fun load() {
        mutableState.update { it.copy(loading = it.items.isEmpty(), error = null) }
        viewModelScope.launch {
            when (val result = repository.favorites()) {
                is Result.Success -> mutableState.update { it.copy(loading = false, items = result.data) }
                is Result.Failure -> mutableState.update { it.copy(loading = false, error = result.error.toUiText()) }
            }
        }
    }

    fun onQueryChange(value: String) {
        searchJob?.cancel()
        mutableState.update { it.copy(query = value, error = null) }
        if (!state.value.searchActive) {
            mutableState.update { it.copy(results = null, searching = false) }
            return
        }
        mutableState.update { it.copy(searching = true) }
        searchJob = viewModelScope.launch {
            delay(FAVORITES_SEARCH_DEBOUNCE_MILLIS)
            when (val result = repository.searchFavorites(value.trim())) {
                is Result.Success -> mutableState.update { it.copy(searching = false, results = result.data) }
                is Result.Failure -> mutableState.update {
                    it.copy(searching = false, results = emptyList(), error = result.error.toUiText())
                }
            }
        }
    }

    fun remove(id: String) {
        val before = state.value
        mutableState.update {
            it.copy(items = it.items.filterNot { f -> f.id == id }, results = it.results?.filterNot { f -> f.id == id })
        }
        viewModelScope.launch {
            val result = repository.setFavorite(id, false)
            if (result is Result.Failure) {
                mutableState.update {
                    it.copy(items = before.items, results = before.results, error = result.error.toUiText())
                }
            }
        }
    }
}
