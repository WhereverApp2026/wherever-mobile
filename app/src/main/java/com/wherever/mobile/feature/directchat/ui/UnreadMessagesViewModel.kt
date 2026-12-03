package com.wherever.mobile.feature.directchat.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.directchat.domain.DirectChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Número del botón de mensajes de Inicio: suma de `no_leidos` (specs/nv-93). Sin red se queda el último. */
@HiltViewModel
class UnreadMessagesViewModel @Inject constructor(private val chats: DirectChatRepository) : ViewModel() {
    private val mutableCount = MutableStateFlow(0)
    val count: StateFlow<Int> = mutableCount.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            (chats.conversations() as? Result.Success)?.let { result ->
                mutableCount.value = result.data.sumOf { it.unread }
            }
        }
    }
}
