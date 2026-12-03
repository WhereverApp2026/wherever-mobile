package com.wherever.mobile.feature.business.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.business.domain.BusinessProfileRepository
import com.wherever.mobile.feature.events.domain.EventDetail
import com.wherever.mobile.feature.events.domain.EventsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BusinessEventsUiState(
    val loading: Boolean = true,
    val events: List<EventDetail> = emptyList(),
    val error: UiText? = null
)

/** 116 «Eventos» (specs/nv-86): los publicados que vienen; la API no lista borradores, en revisión ni pasados. */
@HiltViewModel
class BusinessEventsViewModel @Inject constructor(
    private val profiles: BusinessProfileRepository,
    private val events: EventsRepository
) : ViewModel() {
    private val mutableState = MutableStateFlow(BusinessEventsUiState())
    val state: StateFlow<BusinessEventsUiState> = mutableState.asStateFlow()

    /** La pantalla la llama al mostrarse: al volver de 117 cambian los eventos. */
    fun load(businessId: String) {
        mutableState.update { it.copy(loading = it.events.isEmpty(), error = null) }
        viewModelScope.launch {
            val result = when (val profile = profiles.profile(businessId)) {
                is Result.Failure -> profile
                is Result.Success -> profile.data.location?.let { events.upcoming(businessId, it) }
                    ?: Result.Success(emptyList())
            }
            mutableState.update {
                when (result) {
                    is Result.Success -> it.copy(loading = false, events = result.data)
                    is Result.Failure -> it.copy(loading = false, error = result.error.toUiText())
                }
            }
        }
    }
}
