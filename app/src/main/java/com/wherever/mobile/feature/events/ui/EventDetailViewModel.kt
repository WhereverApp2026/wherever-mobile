package com.wherever.mobile.feature.events.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.events.domain.EventDetail
import com.wherever.mobile.feature.events.domain.EventsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class EventDetailUiState(val loading: Boolean = true, val event: EventDetail? = null, val error: UiText? = null)

/** Detalle de un evento de Inicio (specs/nv-86). */
@HiltViewModel
class EventDetailViewModel @Inject constructor(savedState: SavedStateHandle, private val events: EventsRepository) :
    ViewModel() {
    private val eventId: String = savedState.get<String>("id").orEmpty()
    private val mutableState = MutableStateFlow(EventDetailUiState())
    val state: StateFlow<EventDetailUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.value = EventDetailUiState()
        viewModelScope.launch {
            mutableState.value = when (val result = events.detail(eventId)) {
                is Result.Success -> EventDetailUiState(loading = false, event = result.data)
                is Result.Failure -> EventDetailUiState(
                    loading = false,
                    error = if (result.error is AppError.NotFound) {
                        UiText.Res(R.string.event_gone)
                    } else {
                        result.error.toUiText()
                    }
                )
            }
        }
    }
}
