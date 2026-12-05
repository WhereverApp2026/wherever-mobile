package com.wherever.mobile.feature.plans.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.plans.domain.SharedPlan
import com.wherever.mobile.feature.plans.domain.SharedPlansRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Plan compartido (specs/nv-75). [gone]: el enlace venció, lo revocaron o el plan se borró (la API no
 * distingue). [full]: sin cupo, por la vista o por el 409 al unirse.
 */
data class SharedPlanUiState(
    val loading: Boolean = true,
    val plan: SharedPlan? = null,
    val gone: Boolean = false,
    val loadError: UiText? = null,
    val joining: Boolean = false,
    val full: Boolean = false,
    val message: UiText? = null
) {
    val canJoin: Boolean get() = plan != null && !gone && !full && !joining
}

@HiltViewModel
class SharedPlanViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val shared: SharedPlansRepository
) : ViewModel() {
    // El código solo vive en memoria y en la ruta; nunca en la URL de la API ni en logs (spec §5).
    private val code: String = checkNotNull(savedStateHandle["code"])
    private val mutableState = MutableStateFlow(SharedPlanUiState())
    val state: StateFlow<SharedPlanUiState> = mutableState.asStateFlow()

    private val joinedChannel = Channel<String>(Channel.BUFFERED)

    /** Id del grupo al que se entró: la pantalla abre su chat. Si ya era integrante, la API lo devuelve igual. */
    val joined = joinedChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(loading = true, loadError = null) }
        viewModelScope.launch {
            val result = shared.open(code)
            mutableState.update {
                when (result) {
                    is Result.Success -> it.copy(loading = false, plan = result.data, full = result.data.full)
                    is Result.Failure -> when (result.error) {
                        is AppError.NotFound, is AppError.Gone -> it.copy(loading = false, gone = true)
                        else -> it.copy(loading = false, loadError = result.error.toUiText())
                    }
                }
            }
        }
    }

    fun join() {
        if (!state.value.canJoin) return
        mutableState.update { it.copy(joining = true) }
        viewModelScope.launch {
            val result = shared.join(code)
            when (result) {
                is Result.Success -> {
                    mutableState.update { it.copy(joining = false) }
                    joinedChannel.send(result.data)
                }
                is Result.Failure -> mutableState.update {
                    when (result.error) {
                        is AppError.NotFound, is AppError.Gone -> it.copy(joining = false, gone = true)
                        is AppError.Conflict -> it.copy(joining = false, full = true)
                        else -> it.copy(joining = false, message = result.error.toUiText())
                    }
                }
            }
        }
    }

    fun messageShown() = mutableState.update { it.copy(message = null) }
}
