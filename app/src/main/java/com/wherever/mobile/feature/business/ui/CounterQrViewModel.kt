package com.wherever.mobile.feature.business.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.business.domain.BusinessProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CounterQrUiState(val loading: Boolean = true, val content: String? = null, val error: UiText? = null)

/**
 * QR del mostrador (specs/nv-64): `GET /negocios/{id}/qr`. El cliente lo escanea desde su plan («Ya llegué»)
 * para registrar la visita (`POST /checkins` con `qr_negocio`) y así poder reseñar.
 */
@HiltViewModel
class CounterQrViewModel @Inject constructor(private val repository: BusinessProfileRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(CounterQrUiState())
    val state: StateFlow<CounterQrUiState> = mutableState.asStateFlow()

    private var businessId: String? = null

    fun start(id: String) {
        if (businessId == id) return
        businessId = id
        load()
    }

    fun load() {
        val id = businessId ?: return
        mutableState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            mutableState.value = when (val result = repository.counterQr(id)) {
                is Result.Success -> CounterQrUiState(loading = false, content = result.data)
                is Result.Failure -> CounterQrUiState(loading = false, error = result.error.toUiText())
            }
        }
    }
}
