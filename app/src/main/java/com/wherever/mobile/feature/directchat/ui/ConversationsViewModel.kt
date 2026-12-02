package com.wherever.mobile.feature.directchat.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.directchat.domain.ConversationSummary
import com.wherever.mobile.feature.directchat.domain.DirectChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ConversationsUiState(
    val loading: Boolean = true,
    val conversations: List<ConversationSummary> = emptyList(),
    val error: UiText? = null
)

/** «Mensajes» de 44_MisGrupos (specs/nv-87): mis conversaciones directas y lo que falta leer. */
@HiltViewModel
class ConversationsViewModel @Inject constructor(private val chats: DirectChatRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(ConversationsUiState())
    val state: StateFlow<ConversationsUiState> = mutableState.asStateFlow()

    /** La pantalla la llama al mostrarse: al volver de un chat cambian los no leídos. */
    fun load() {
        mutableState.update { it.copy(loading = it.conversations.isEmpty(), error = null) }
        viewModelScope.launch {
            val result = chats.conversations()
            mutableState.update {
                when (result) {
                    is Result.Success -> it.copy(loading = false, conversations = result.data)
                    is Result.Failure -> it.copy(loading = false, error = result.error.toUiText())
                }
            }
        }
    }
}
