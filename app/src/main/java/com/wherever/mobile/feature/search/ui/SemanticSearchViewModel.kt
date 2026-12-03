package com.wherever.mobile.feature.search.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.LocationProvider
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.places.domain.SEMANTIC_MAX_CHARS
import com.wherever.mobile.feature.places.domain.SemanticPlace
import com.wherever.mobile.feature.places.domain.SemanticSearchRepository
import com.wherever.mobile.feature.places.domain.SemanticSource
import com.wherever.mobile.feature.places.domain.metersTo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** La API pide `q` de 2 caracteres o más. */
private const val MIN_SEMANTIC_QUERY = 2

data class SemanticSearchUiState(
    val query: String = "",
    val loading: Boolean = false,
    /** Ya hay una respuesta para la última búsqueda (para distinguir «sin resultados» del estado inicial). */
    val searched: Boolean = false,
    val source: SemanticSource = SemanticSource.MEANING,
    /** `aviso` de la API cuando responde con el motor de reglas (fuente degradada). */
    val notice: String? = null,
    val places: List<SemanticPlace> = emptyList(),
    val error: UiText? = null
) {
    val canSearch: Boolean get() = query.trim().length >= MIN_SEMANTIC_QUERY && !loading
    val emptyResults: Boolean get() = searched && !loading && error == null && places.isEmpty()
}

/**
 * 120 «Buscar por significado» (specs/nv-89): `GET /lugares/semantica` con la frase libre. Busca al confirmar
 * (teclado o chip), no con cada tecla: la API cobra cupo de IA por frase nueva. La distancia se calcula con la
 * ubicación del momento porque la tarjeta no trae `distancia_m`; sin permiso no se pide ni se muestra.
 */
@HiltViewModel
class SemanticSearchViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: SemanticSearchRepository,
    private val location: LocationProvider
) : ViewModel() {
    private val mutableState = MutableStateFlow(SemanticSearchUiState(query = savedStateHandle["query"] ?: ""))
    val state: StateFlow<SemanticSearchUiState> = mutableState.asStateFlow()

    private var job: Job? = null

    init {
        if (state.value.canSearch) search()
    }

    /** El campo es de varias líneas: un Enter (teclado físico) no agrega un salto, busca. */
    fun onQueryChange(value: String) {
        val enter = '\n' in value
        mutableState.update { it.copy(query = value.replace('\n', ' ').take(SEMANTIC_MAX_CHARS), error = null) }
        if (enter) search()
    }

    fun search() {
        val query = state.value.query.trim()
        if (query.length < MIN_SEMANTIC_QUERY) return
        job?.cancel()
        mutableState.update { it.copy(loading = true, error = null, notice = null) }
        job = viewModelScope.launch {
            when (val result = repository.search(query)) {
                is Result.Success -> {
                    val here = if (location.hasPermission()) location.current() else null
                    val places = result.data.places.map { item ->
                        val target = item.place.location
                        if (here == null || target == null) {
                            item
                        } else {
                            item.copy(place = item.place.copy(distanceMeters = here.metersTo(target)))
                        }
                    }
                    mutableState.update {
                        it.copy(
                            loading = false,
                            searched = true,
                            source = result.data.source,
                            notice = result.data.notice,
                            places = places
                        )
                    }
                }
                is Result.Failure -> mutableState.update {
                    it.copy(loading = false, searched = true, error = result.error.toUiText())
                }
            }
        }
    }
}
