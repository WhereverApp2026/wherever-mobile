package com.wherever.mobile.feature.feed.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.fieldErrors
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.feed.domain.FeedRepository
import com.wherever.mobile.feature.feed.domain.Moment
import com.wherever.mobile.feature.friends.domain.FriendsRepository
import com.wherever.mobile.feature.friends.domain.Person
import com.wherever.mobile.feature.memories.domain.MOMENT_TEXT_MAX
import com.wherever.mobile.feature.places.domain.PlacesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TEXT_FIELD = "texto"

data class MomentDetailUiState(
    val loading: Boolean = true,
    val item: FeedItem? = null,
    val error: UiText? = null,
    /** Borrado, en moderación o sin permiso: la API responde 404 igual en todos los casos. */
    val gone: Boolean = false,
    /** «Editar texto» abierto con lo que se escribe (nv-83); nulo, cerrado. */
    val editText: String? = null,
    /** Motivo por el que no se guardó el texto (moderación o validación), dentro del diálogo. */
    val editError: UiText? = null,
    val confirmDelete: Boolean = false,
    val busy: Boolean = false,
    val message: UiText? = null
)

/**
 * 17_PostDetalle: un momento con su foto, texto, lugar y plan. La autora edita el texto o lo borra (specs/nv-83).
 */
@Suppress("TooManyFunctions") // Un evento por control de la autora.
@HiltViewModel
class MomentDetailViewModel @Inject constructor(
    private val feed: FeedRepository,
    private val friends: FriendsRepository,
    private val places: PlacesRepository,
    private val clock: Clock,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val momentId: String = checkNotNull(savedStateHandle["id"])
    private val mutableState = MutableStateFlow(MomentDetailUiState())
    val state: StateFlow<MomentDetailUiState> = mutableState.asStateFlow()

    private val deletedChannel = Channel<Unit>(Channel.BUFFERED)

    /** Se borró el momento: la pantalla se cierra. */
    val deleted = deletedChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            when (val result = feed.moment(momentId)) {
                is Result.Success -> {
                    val moment = result.data
                    val person = async { (friends.person(moment.author.id) as? Result.Success)?.data?.person }
                    val place = async {
                        moment.placeId?.let { (places.detail(it) as? Result.Success)?.data?.name }
                    }
                    val item = feedItem(moment, person.await(), place.await())
                    mutableState.update { it.copy(loading = false, item = item) }
                }
                is Result.Failure -> mutableState.update {
                    if (result.error is AppError.NotFound) {
                        it.copy(loading = false, gone = true, error = UiText.Res(R.string.feed_moment_gone))
                    } else {
                        it.copy(loading = false, error = result.error.toUiText())
                    }
                }
            }
        }
    }

    private fun feedItem(moment: Moment, author: Person?, placeName: String?) = FeedItem(
        moment = moment,
        authorName = if (moment.own) null else author?.name,
        authorPhoto = moment.author.photoUrl ?: author?.photoUrl,
        placeName = placeName,
        time = relativeTime(moment.createdAt, clock.instant())
    )

    /** «Editar texto»: empieza con el texto del momento, no con el de la postal. */
    fun startEdit() = mutableState.update { state ->
        val moment = state.item?.moment?.takeIf { it.own } ?: return@update state
        state.copy(editText = moment.momentText.orEmpty(), editError = null, message = null)
    }

    fun onEditText(value: String) = mutableState.update {
        if (it.editText == null) it else it.copy(editText = value.take(MOMENT_TEXT_MAX), editError = null)
    }

    fun cancelEdit() = mutableState.update { it.copy(editText = null, editError = null) }

    fun saveEdit() {
        val current = state.value
        val item = current.item
        val text = current.editText?.trim()
        when {
            item == null || text == null || current.busy -> Unit
            text == item.moment.momentText.orEmpty() -> cancelEdit()
            else -> sendEdit(item, text)
        }
    }

    private fun sendEdit(item: FeedItem, text: String) {
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val result = feed.updateMomentText(item.moment, text)) {
                is Result.Success -> mutableState.update {
                    it.copy(
                        busy = false,
                        editText = null,
                        item = item.copy(moment = result.data),
                        message = UiText.Res(R.string.moment_text_saved)
                    )
                }
                is Result.Failure -> failed(result.error)
            }
        }
    }

    fun askDelete() = mutableState.update {
        if (it.item?.moment?.own == true) it.copy(confirmDelete = true, message = null) else it
    }

    fun cancelDelete() = mutableState.update { it.copy(confirmDelete = false) }

    /** La postal se queda; solo se va el momento. */
    fun delete() {
        val moment = state.value.item?.moment ?: return
        mutableState.update { it.copy(confirmDelete = false, busy = true) }
        viewModelScope.launch {
            when (val result = feed.deleteMoment(moment)) {
                is Result.Success -> {
                    mutableState.update { it.copy(busy = false) }
                    deletedChannel.send(Unit)
                }
                is Result.Failure -> failed(result.error)
            }
        }
    }

    /**
     * 409: alguien lo cambió en otro teléfono; se recarga. 404: ya no existe. 422 al editar (p. ej. moderación): el
     * motivo de `campos[texto]` sale en el diálogo, que se queda abierto. Lo demás, el error de la API.
     */
    private fun failed(error: AppError) {
        if (error is AppError.Validation && state.value.editText != null) {
            val reason = error.fieldErrors()[TEXT_FIELD] ?: error.toUiText()
            mutableState.update { it.copy(busy = false, editError = reason) }
            return
        }
        val message = when (error) {
            is AppError.Conflict -> UiText.Res(R.string.moment_changed)
            is AppError.NotFound -> UiText.Res(R.string.feed_moment_gone)
            else -> error.toUiText()
        }
        mutableState.update { it.copy(busy = false, message = message) }
        if (error is AppError.Conflict) {
            mutableState.update { it.copy(editText = null) }
            load()
        }
    }
}

data class MomentNavigation(
    val onBack: () -> Unit,
    val onPlace: (String) -> Unit,
    val onPlan: (String) -> Unit,
    /** Perfil de quien reaccionó (13_Reacciones). */
    val onPerson: (String) -> Unit = {}
)
