package com.wherever.mobile.feature.business.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.places.domain.MenuSection
import com.wherever.mobile.feature.places.domain.PlacesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BusinessMenuUiState(
    val loading: Boolean = true,
    val sections: List<MenuSection> = emptyList(),
    /** La API solo enseña el menú de un negocio aprobado (404 si no). */
    val notPublic: Boolean = false,
    val error: UiText? = null
) {
    val dishes: Int get() = sections.sumOf { it.items.size }
}

/** 114 «Mi menú» (specs/nv-85): lo que ve el cliente. */
@HiltViewModel
class BusinessMenuViewModel @Inject constructor(private val places: PlacesRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(BusinessMenuUiState())
    val state: StateFlow<BusinessMenuUiState> = mutableState.asStateFlow()

    /** La pantalla la llama al mostrarse: al volver de 115 ya sale el platillo nuevo. */
    fun load(businessId: String) {
        mutableState.update { it.copy(loading = it.sections.isEmpty(), error = null) }
        viewModelScope.launch {
            val next = when (val result = places.menu(businessId)) {
                is Result.Success -> BusinessMenuUiState(loading = false, sections = result.data)
                is Result.Failure -> if (result.error is AppError.NotFound) {
                    BusinessMenuUiState(loading = false, notPublic = true)
                } else {
                    state.value.copy(loading = false, error = result.error.toUiText())
                }
            }
            mutableState.value = next
        }
    }
}
