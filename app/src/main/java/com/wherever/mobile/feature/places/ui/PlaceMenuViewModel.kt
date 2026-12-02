package com.wherever.mobile.feature.places.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.places.domain.MenuItem
import com.wherever.mobile.feature.places.domain.MenuSection
import com.wherever.mobile.feature.places.domain.PlacesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlaceMenuUiState(
    val placeName: String = "",
    val loading: Boolean = true,
    val sections: List<MenuSection> = emptyList(),
    /** Nombre de la sección elegida; `null` = todas. */
    val section: String? = null,
    /** Abierto en 113 «Detalle de producto». */
    val dish: MenuItem? = null,
    val error: UiText? = null
) {
    val visible: List<MenuSection> get() = sections.filter { section == null || it.name == section }
}

/** 112 «Menú del lugar» y 113 «Detalle de producto» (specs/nv-85). La API no tiene pedido ni carrito. */
@HiltViewModel
class PlaceMenuViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repository: PlacesRepository
) : ViewModel() {
    private val placeId: String = savedState.get<String>("placeId").orEmpty()
    private val mutableState = MutableStateFlow(
        PlaceMenuUiState(placeName = savedState.get<String>("placeName").orEmpty())
    )
    val state: StateFlow<PlaceMenuUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val result = repository.menu(placeId)
            mutableState.update {
                when (result) {
                    is Result.Success -> it.copy(loading = false, sections = result.data)
                    is Result.Failure -> it.copy(loading = false, error = result.error.toUiText())
                }
            }
        }
    }

    fun onSection(name: String?) = mutableState.update { it.copy(section = name) }

    fun open(dish: MenuItem) = mutableState.update { it.copy(dish = dish) }

    fun closeDish() = mutableState.update { it.copy(dish = null) }
}
