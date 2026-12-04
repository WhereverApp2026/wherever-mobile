package com.wherever.mobile.feature.feed.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.R
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.fieldErrors
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.feed.domain.Comment
import com.wherever.mobile.feature.feed.domain.CommentState
import com.wherever.mobile.feature.feed.domain.MomentSocialRepository
import com.wherever.mobile.feature.feed.domain.ReactionPerson
import com.wherever.mobile.feature.feed.domain.ReactionTab
import com.wherever.mobile.feature.feed.domain.Reactions
import com.wherever.mobile.feature.feed.domain.SocialTarget
import com.wherever.mobile.feature.friends.domain.FriendsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Límite de la API para un comentario (backend nv-83). */
const val MAX_COMMENT = 300
private const val TEXT_FIELD = "texto"

/** La hoja 13_Reacciones abierta en una pestaña. */
data class ReactionsSheet(
    val tab: ReactionTab,
    val loading: Boolean = true,
    val data: Reactions? = null,
    val error: UiText? = null,
    /** Personas a las que se les está mandando solicitud (el segundo toque se ignora). */
    val requesting: Set<String> = emptySet()
)

data class MomentSocialUiState(
    val liked: Boolean = false,
    /** Conteo de me gusta; arranca con el del momento y se ajusta al tocar el corazón. */
    val likes: Int? = null,
    val liking: Boolean = false,
    val comments: List<Comment> = emptyList(),
    val commentsLoading: Boolean = true,
    val commentsCursor: String? = null,
    val commentsError: UiText? = null,
    /** Lo que cambió el conteo de comentarios del momento desde que se abrió (agregados − borrados). */
    val commentsDelta: Int = 0,
    val draft: String = "",
    val replyTo: Comment? = null,
    val sending: Boolean = false,
    val error: UiText? = null,
    val message: UiText? = null,
    val sheet: ReactionsSheet? = null
) {
    val canSend: Boolean
        get() = draft.isNotBlank() && draft.trim().length <= MAX_COMMENT && !sending
}

/** Me gusta, comentarios y 13_Reacciones de 17_PostDetalle (backend nv-83). */
@HiltViewModel
class MomentSocialViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    social: MomentSocialRepository,
    friends: FriendsRepository
) : SocialViewModel(SocialTarget.MOMENT, checkNotNull(savedStateHandle["id"]), social, friends, ReactionTab.LIKES)

/**
 * Lo social de un momento o de un plan (specs/nv-74): las rutas son las mismas bajo `momentos/{id}` o
 * `planes/{id}`. `firstTab` es la pestaña con la que se sabe si yo di me gusta: en los planes «Todos», porque
 * también dice si voy.
 */
@Suppress("TooManyFunctions") // Un evento por control de la parte social.
abstract class SocialViewModel(
    private val target: SocialTarget,
    private val objectId: String,
    private val social: MomentSocialRepository,
    private val friends: FriendsRepository,
    firstTab: ReactionTab
) : ViewModel() {
    private val mutableState = MutableStateFlow(MomentSocialUiState())
    val state: StateFlow<MomentSocialUiState> = mutableState.asStateFlow()

    init {
        loadComments()
        // La API no dice en el objeto si yo di me gusta: se lee de las reacciones (me marca con `yo`).
        viewModelScope.launch {
            (social.reactions(objectId, firstTab, target) as? Result.Success)?.data?.let { reactions ->
                mutableState.update { it.copy(liked = reactions.likedByMe, likes = reactions.likes) }
            }
        }
    }

    /** El conteo del momento mientras llegan las reacciones. */
    fun seedLikes(count: Int) = mutableState.update { if (it.likes == null) it.copy(likes = count) else it }

    /** Optimista: cambia el corazón y el conteo al instante; si la API falla, lo regresa. */
    fun toggleLike() {
        val current = state.value
        if (current.liking) return
        val liked = !current.liked
        val delta = if (liked) 1 else -1
        mutableState.update {
            it.copy(liked = liked, likes = ((it.likes ?: 0) + delta).coerceAtLeast(0), liking = true)
        }
        viewModelScope.launch {
            val result = social.setLiked(objectId, liked, target)
            mutableState.update {
                when (result) {
                    is Result.Success -> it.copy(liking = false)
                    is Result.Failure -> it.copy(
                        liking = false,
                        liked = !liked,
                        likes = ((it.likes ?: 0) - delta).coerceAtLeast(0),
                        error = result.error.toUiText()
                    )
                }
            }
        }
    }

    fun loadComments() {
        mutableState.update { it.copy(commentsLoading = it.comments.isEmpty(), commentsError = null) }
        viewModelScope.launch {
            val result = social.comments(objectId, target = target)
            mutableState.update {
                when (result) {
                    is Result.Success -> it.copy(
                        commentsLoading = false,
                        comments = result.data.items,
                        commentsCursor = result.data.nextCursor
                    )
                    is Result.Failure -> it.copy(commentsLoading = false, commentsError = result.error.toUiText())
                }
            }
        }
    }

    fun loadMoreComments() {
        val cursor = state.value.commentsCursor ?: return
        viewModelScope.launch {
            (social.comments(objectId, cursor, target) as? Result.Success)?.data?.let { page ->
                mutableState.update {
                    it.copy(
                        comments = (it.comments + page.items).distinctBy(Comment::id),
                        commentsCursor = page.nextCursor
                    )
                }
            }
        }
    }

    fun onDraft(value: String) = mutableState.update { it.copy(draft = value.take(MAX_COMMENT), error = null) }

    fun replyTo(comment: Comment) = mutableState.update { it.copy(replyTo = comment) }

    fun cancelReply() = mutableState.update { it.copy(replyTo = null) }

    fun send() {
        val current = state.value
        if (!current.canSend) return
        mutableState.update { it.copy(sending = true, error = null) }
        viewModelScope.launch {
            val result = social.addComment(objectId, current.draft, current.replyTo?.id, target)
            mutableState.update {
                when (result) {
                    is Result.Success -> it.copy(
                        sending = false,
                        draft = "",
                        replyTo = null,
                        comments = it.comments.withComment(result.data),
                        commentsDelta = it.commentsDelta + 1,
                        message = if (result.data.state == CommentState.IN_MODERATION) {
                            UiText.Res(R.string.comment_in_review)
                        } else {
                            null
                        }
                    )
                    // La API explica en `campos[texto]` por qué no aceptó el texto (p. ej. normas de la comunidad).
                    is Result.Failure -> it.copy(
                        sending = false,
                        error = result.error.fieldErrors()[TEXT_FIELD] ?: result.error.toUiText()
                    )
                }
            }
        }
    }

    fun delete(comment: Comment) {
        if (!comment.canDelete) return
        viewModelScope.launch {
            when (val result = social.deleteComment(comment.id)) {
                is Result.Success -> mutableState.update {
                    it.copy(
                        comments = it.comments.without(comment.id),
                        commentsDelta = it.commentsDelta - 1,
                        message = UiText.Res(R.string.comment_deleted)
                    )
                }
                is Result.Failure -> mutableState.update { it.copy(error = result.error.toUiText()) }
            }
        }
    }

    fun openReactions(tab: ReactionTab = ReactionTab.ALL) {
        mutableState.update { it.copy(sheet = ReactionsSheet(tab)) }
        viewModelScope.launch {
            val result = social.reactions(objectId, tab, target)
            mutableState.update {
                if (it.sheet?.tab != tab) return@update it
                when (result) {
                    is Result.Success -> it.copy(sheet = ReactionsSheet(tab, loading = false, data = result.data))
                    is Result.Failure -> it.copy(
                        sheet = ReactionsSheet(tab, loading = false, error = result.error.toUiText())
                    )
                }
            }
        }
    }

    fun closeReactions() = mutableState.update { it.copy(sheet = null) }

    /** «Agregar» en 13_Reacciones: manda la solicitud y la fila pasa a «Pendiente». */
    fun requestFriend(personId: String) {
        val sheet = state.value.sheet ?: return
        val person = sheet.data?.people?.firstOrNull { it.id == personId } ?: return
        if (!person.canAdd || personId in sheet.requesting) return
        mutableState.update { it.copy(sheet = it.sheet?.copy(requesting = it.sheet.requesting + personId)) }
        viewModelScope.launch {
            val result = friends.request(personId)
            mutableState.update { state ->
                when (result) {
                    is Result.Success -> state.copy(
                        sheet = state.sheet?.withRelation(personId, ReactionPerson.RELATION_SENT)?.done(personId)
                    )
                    is Result.Failure -> state.copy(
                        sheet = state.sheet?.done(personId),
                        error = result.error.toUiText()
                    )
                }
            }
        }
    }

    fun messageShown() = mutableState.update { it.copy(message = null) }
}

private fun ReactionsSheet.done(personId: String): ReactionsSheet = copy(requesting = requesting - personId)

private fun ReactionsSheet.withRelation(personId: String, relation: String): ReactionsSheet = copy(
    data = data?.copy(people = data.people.map { if (it.id == personId) it.copy(relation = relation) else it })
)

/** Un comentario nuevo va al final; una respuesta, dentro de su comentario. */
internal fun List<Comment>.withComment(comment: Comment): List<Comment> {
    val parent = comment.parentId ?: return this + comment
    return map { if (it.id == parent) it.copy(replies = it.replies + comment) else it }
}

/** Quita un comentario o una respuesta. */
internal fun List<Comment>.without(id: String): List<Comment> =
    filterNot { it.id == id }.map { c -> c.copy(replies = c.replies.filterNot { it.id == id }) }

/** Los eventos de la parte social conectados a su ViewModel; `onPerson` abre un perfil. */
internal fun SocialViewModel.actions(onPerson: (String) -> Unit) = MomentSocialActions(
    onLike = ::toggleLike,
    onReactions = ::openReactions,
    onCloseReactions = ::closeReactions,
    onReply = ::replyTo,
    onCancelReply = ::cancelReply,
    onDelete = ::delete,
    onMoreComments = ::loadMoreComments,
    onRetryComments = ::loadComments,
    onPerson = onPerson,
    onAddFriend = ::requestFriend
)

/** Lo que hace la parte social de 17_PostDetalle, 29_PlanAmigo y 39_Plan. */
data class MomentSocialActions(
    val onLike: () -> Unit = {},
    val onReactions: (ReactionTab) -> Unit = {},
    val onCloseReactions: () -> Unit = {},
    val onReply: (Comment) -> Unit = {},
    val onCancelReply: () -> Unit = {},
    val onDelete: (Comment) -> Unit = {},
    val onMoreComments: () -> Unit = {},
    val onRetryComments: () -> Unit = {},
    val onPerson: (String) -> Unit = {},
    val onAddFriend: (String) -> Unit = {}
)
