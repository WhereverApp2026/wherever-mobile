package com.wherever.mobile.feature.places.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.places.domain.PlacePostcard
import com.wherever.mobile.feature.places.domain.PlaceSocialRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal const val POSTCARD_PAGE = 20

data class PlacePostcardsUiState(
    val placeName: String = "",
    val loading: Boolean = true,
    val items: List<PlacePostcard> = emptyList(),
    val cursor: String? = null,
    val loadingMore: Boolean = false,
    val error: UiText? = null,
    /** Falló «Ver más»: la lista se queda y se avisa abajo. */
    val moreError: UiText? = null
)

/** Galería de postales públicas del lugar (33_Detalle, specs/nv-78). Lee `placeId` y `placeName`. */
@HiltViewModel
class PlacePostcardsViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repository: PlaceSocialRepository
) : ViewModel() {
    private val placeId: String = savedState.get<String>("placeId").orEmpty()
    private val mutableState = MutableStateFlow(
        PlacePostcardsUiState(placeName = savedState.get<String>("placeName").orEmpty())
    )
    val state: StateFlow<PlacePostcardsUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(loading = true, error = null, moreError = null) }
        viewModelScope.launch {
            val result = repository.postcards(placeId, null, POSTCARD_PAGE)
            mutableState.update {
                when (result) {
                    is Result.Success -> it.copy(
                        loading = false,
                        items = result.data.items,
                        cursor = result.data.nextCursor
                    )
                    is Result.Failure -> it.copy(loading = false, error = result.error.toUiText())
                }
            }
        }
    }

    fun loadMore() {
        val current = state.value
        val cursor = current.cursor ?: return
        if (current.loadingMore) return
        mutableState.update { it.copy(loadingMore = true, moreError = null) }
        viewModelScope.launch {
            val result = repository.postcards(placeId, cursor, POSTCARD_PAGE)
            mutableState.update {
                when (result) {
                    is Result.Success -> it.copy(
                        loadingMore = false,
                        items = (it.items + result.data.items).distinctBy { p -> p.id },
                        cursor = result.data.nextCursor
                    )
                    is Result.Failure -> it.copy(loadingMore = false, moreError = result.error.toUiText())
                }
            }
        }
    }
}
