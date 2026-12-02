package com.wherever.mobile.feature.feed.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.R
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.directchat.domain.DirectChatRepository
import com.wherever.mobile.feature.feed.domain.FeedRepository
import com.wherever.mobile.feature.feed.domain.MomentSocialRepository
import com.wherever.mobile.feature.feed.domain.ReactionTab
import com.wherever.mobile.feature.feed.domain.StoryMoment
import com.wherever.mobile.feature.feed.domain.StoryPerson
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StoriesUiState(
    val loading: Boolean = true,
    val people: List<StoryPerson> = emptyList(),
    val error: UiText? = null
)

/** Fila de historias de Inicio (últimas 24 h de amigos, backend nv-84). */
@HiltViewModel
class StoriesViewModel @Inject constructor(private val social: MomentSocialRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(StoriesUiState())
    val state: StateFlow<StoriesUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            val result = social.stories()
            mutableState.update {
                when (result) {
                    is Result.Success -> it.copy(loading = false, people = result.data, error = null)
                    // Sin historias no se muestra la fila: el error no tapa el feed.
                    is Result.Failure -> it.copy(loading = false, error = result.error.toUiText())
                }
            }
        }
    }
}

/** Lo que el visor pide aparte de `GET /momentos/historias`: título, plan y si ya le di me gusta. */
data class StoryDetail(val title: String?, val planId: String?, val liked: Boolean)

data class StoryViewerUiState(
    val loading: Boolean = true,
    val people: List<StoryPerson> = emptyList(),
    val person: Int = 0,
    val moment: Int = 0,
    val finished: Boolean = false,
    val error: UiText? = null,
    val details: Map<String, StoryDetail> = emptyMap(),
    /** Escribiendo la respuesta: la historia no avanza sola. */
    val paused: Boolean = false,
    val reply: String = "",
    val sending: Boolean = false,
    val message: UiText? = null
) {
    val current: StoryPerson? get() = people.getOrNull(person)
    val currentMoment: StoryMoment? get() = current?.moments?.getOrNull(moment)
    val currentDetail: StoryDetail? get() = currentMoment?.let { details[it.id] }
}

/**
 * 16_Historia y `Historia · *`: empieza en la persona elegida y sigue con las demás. Por cada historia trae
 * el momento (título y plan) y si ya tiene mi me gusta; el corazón usa `me-gusta` (nv-83) y responder manda
 * un mensaje directo con el momento adjunto (nv-87).
 */
@HiltViewModel
class StoryViewerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val social: MomentSocialRepository,
    private val feed: FeedRepository,
    private val chats: DirectChatRepository
) : ViewModel() {
    private val authorId: String = savedStateHandle.get<String>("authorId").orEmpty()
    private val mutableState = MutableStateFlow(StoryViewerUiState())
    val state: StateFlow<StoryViewerUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            when (val result = social.stories()) {
                is Result.Success -> {
                    val start = result.data.indexOfFirst { it.authorId == authorId }.coerceAtLeast(0)
                    mutableState.update {
                        it.copy(loading = false, people = result.data, person = start, finished = result.data.isEmpty())
                    }
                    loadDetail()
                }
                is Result.Failure -> mutableState.update { it.copy(loading = false, error = result.error.toUiText()) }
            }
        }
    }

    fun next() {
        mutableState.update { s ->
            val person = s.current ?: return@update s.copy(finished = true)
            when {
                s.moment + 1 < person.moments.size -> s.copy(moment = s.moment + 1, reply = "", paused = false)
                s.person + 1 < s.people.size -> s.copy(person = s.person + 1, moment = 0, reply = "", paused = false)
                else -> s.copy(finished = true)
            }
        }
        loadDetail()
    }

    fun previous() {
        mutableState.update { s ->
            when {
                s.moment > 0 -> s.copy(moment = s.moment - 1, reply = "", paused = false)
                s.person > 0 -> s.copy(
                    person = s.person - 1,
                    moment = (s.people[s.person - 1].moments.size - 1).coerceAtLeast(0),
                    reply = "",
                    paused = false
                )
                else -> s
            }
        }
        loadDetail()
    }

    /** El corazón: cambia al instante y vuelve atrás si la API falla. */
    fun toggleLike() {
        val moment = state.value.currentMoment ?: return
        val detail = state.value.details[moment.id] ?: StoryDetail(null, null, liked = false)
        val liked = !detail.liked
        setDetail(moment.id, detail.copy(liked = liked))
        viewModelScope.launch {
            val result = social.setLiked(moment.id, liked)
            if (result is Result.Failure) {
                setDetail(moment.id, detail)
                mutableState.update { it.copy(message = result.error.toUiText()) }
            }
        }
    }

    private fun canSend(text: String, sending: Boolean) = text.isNotEmpty() && !sending

    fun onReply(text: String) = mutableState.update { it.copy(reply = text.take(MAX_REPLY), paused = true) }

    fun onReplyFocus(focused: Boolean) = mutableState.update { it.copy(paused = focused || it.reply.isNotBlank()) }

    fun sendReply() {
        val current = state.value
        val person = current.current
        val moment = current.currentMoment
        val text = current.reply.trim()
        if (person == null || moment == null || !canSend(text, current.sending)) return
        mutableState.update { it.copy(sending = true) }
        viewModelScope.launch {
            val result = when (val conversation = chats.open(person.authorId)) {
                is Result.Success -> chats.send(
                    conversation.data.id,
                    text,
                    UUID.randomUUID().toString(),
                    momentId = moment.id
                )
                is Result.Failure -> conversation
            }
            mutableState.update {
                when (result) {
                    is Result.Success -> it.copy(
                        sending = false,
                        reply = "",
                        paused = false,
                        message = UiText.Res(R.string.stories_reply_sent)
                    )
                    is Result.Failure -> it.copy(sending = false, message = result.error.toUiText())
                }
            }
        }
    }

    fun messageShown() = mutableState.update { it.copy(message = null) }

    private fun setDetail(momentId: String, detail: StoryDetail) =
        mutableState.update { it.copy(details = it.details + (momentId to detail)) }

    /** Una vez por historia; si falla, el visor sigue con lo que trajo la lista. */
    private fun loadDetail() {
        val moment = state.value.currentMoment ?: return
        if (moment.id in state.value.details) return
        viewModelScope.launch {
            val detail = coroutineScope {
                val momentResult = async { feed.moment(moment.id) }
                val reactions = async { social.reactions(moment.id, ReactionTab.LIKES) }
                val data = (momentResult.await() as? Result.Success)?.data
                val liked = (reactions.await() as? Result.Success)?.data?.likedByMe ?: false
                StoryDetail(data?.text, data?.planId, liked)
            }
            mutableState.update {
                if (moment.id in it.details) it else it.copy(details = it.details + (moment.id to detail))
            }
        }
    }

    private companion object {
        /** Igual que un mensaje directo (nv-87). */
        const val MAX_REPLY = 1000
    }
}
