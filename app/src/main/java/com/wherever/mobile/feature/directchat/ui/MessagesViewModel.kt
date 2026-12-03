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
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MessagesUiState(
    val items: List<ConversationSummary> = emptyList(),
    val loading: Boolean = true,
    val loadError: UiText? = null
) {
    val empty: Boolean
        get() = !loading && loadError == null && items.isEmpty()
}

/** Chat a abrir: ChatAmigo se abre por persona. */
data class OpenChat(val personId: String, val personName: String)

/** «Mensajes» (specs/nv-93): conversaciones con amigos y sus no leídos. */
@HiltViewModel
class MessagesViewModel @Inject constructor(private val chats: DirectChatRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(MessagesUiState())
    val state: StateFlow<MessagesUiState> = mutableState.asStateFlow()
    private val openChannel = Channel<OpenChat>(Channel.BUFFERED)
    val open: Flow<OpenChat> = openChannel.receiveAsFlow()

    /** Al volver de un chat se pide de nuevo: cambian la vista previa y los no leídos. */
    fun load() {
        val hasItems = state.value.items.isNotEmpty()
        mutableState.update { it.copy(loading = !hasItems, loadError = null) }
        viewModelScope.launch {
            when (val result = chats.conversations()) {
                is Result.Success -> mutableState.update { it.copy(items = result.data, loading = false) }
                is Result.Failure -> mutableState.update {
                    if (hasItems) {
                        it.copy(
                            loading = false
                        )
                    } else {
                        it.copy(loading = false, loadError = result.error.toUiText())
                    }
                }
            }
        }
    }

    /** Una cuenta que ya no está activa no abre nada. */
    fun open(conversation: ConversationSummary) {
        val personId = conversation.otherId ?: return
        openChannel.trySend(OpenChat(personId, conversation.otherName.orEmpty()))
    }
}
