package com.wherever.mobile.feature.memories.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.fieldErrors
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.memories.domain.MemoriesRepository
import com.wherever.mobile.feature.memories.domain.POSTCARD_TEXT_MAX
import com.wherever.mobile.feature.memories.domain.PostcardGallery
import com.wherever.mobile.feature.memories.domain.PostcardView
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

private const val TEXT_FIELD = "texto"

data class PostcardDetailUiState(
    val loading: Boolean = true,
    val view: PostcardView? = null,
    /** 404: ajena o ya borrada. No hay Reintentar: no va a volver. */
    val gone: Boolean = false,
    val error: UiText? = null,
    val confirmDelete: Boolean = false,
    val deleting: Boolean = false,
    val saving: Boolean = false,
    val message: UiText? = null,
    /** «Editar texto» abierto con lo que se escribe (nv-83); nulo, cerrado. */
    val editText: String? = null,
    /** Motivo por el que no se guardó el texto (moderación o validación), dentro del diálogo. */
    val editError: UiText? = null,
    val savingText: Boolean = false
)

/** 75_PostalVer y sus variantes `PostalVer · *` (specs/nv-31); editar el texto, specs/nv-83. */
@Suppress("TooManyFunctions") // Un evento por control de la pantalla.
@HiltViewModel
class PostcardDetailViewModel @Inject constructor(
    private val repository: MemoriesRepository,
    private val gallery: PostcardGallery,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val id: String = checkNotNull(savedStateHandle["id"])
    private val mutableState = MutableStateFlow(PostcardDetailUiState())
    val state: StateFlow<PostcardDetailUiState> = mutableState.asStateFlow()
    private val deletedChannel = Channel<Unit>(Channel.BUFFERED)

    /** La postal se borró: la pantalla regresa al álbum. */
    val deleted: Flow<Unit> = deletedChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.postcard(id)) {
                is Result.Success -> mutableState.update { it.copy(loading = false, view = result.data) }
                is Result.Failure -> mutableState.update {
                    if (result.error is AppError.NotFound) {
                        it.copy(loading = false, gone = true)
                    } else {
                        it.copy(loading = false, error = result.error.toUiText())
                    }
                }
            }
        }
    }

    fun askDelete() = mutableState.update { if (it.view == null) it else it.copy(confirmDelete = true) }

    fun cancelDelete() = mutableState.update { it.copy(confirmDelete = false) }

    fun confirmDelete() {
        val postcard = state.value.view?.postcard ?: return
        if (state.value.deleting) return
        mutableState.update { it.copy(confirmDelete = false, deleting = true) }
        viewModelScope.launch {
            when (val result = repository.deletePostcard(postcard)) {
                is Result.Success -> {
                    mutableState.update { it.copy(deleting = false) }
                    deletedChannel.send(Unit)
                }
                is Result.Failure -> mutableState.update {
                    it.copy(deleting = false, message = result.error.toUiText())
                }
            }
        }
    }

    /** Descargar: guarda la imagen publicada en la galería. */
    fun download() {
        val url = state.value.view?.postcard?.imageUrl ?: return
        if (state.value.saving) return
        mutableState.update { it.copy(saving = true) }
        viewModelScope.launch {
            val result = gallery.save(url)
            mutableState.update {
                it.copy(
                    saving = false,
                    message = when {
                        result is Result.Success -> UiText.Res(R.string.memories_downloaded)
                        (result as Result.Failure).error is AppError.Forbidden ->
                            UiText.Res(R.string.memories_download_use_share)
                        else -> result.error.toUiText()
                    }
                )
            }
        }
    }

    fun startEdit() = mutableState.update { state ->
        val card = state.view?.postcard ?: return@update state
        state.copy(editText = card.text, editError = null)
    }

    fun onEditText(value: String) = mutableState.update {
        if (it.editText == null) it else it.copy(editText = value.take(POSTCARD_TEXT_MAX), editError = null)
    }

    fun cancelEdit() = mutableState.update { it.copy(editText = null, editError = null) }

    /** El texto nuevo vuelve a moderarse en el servidor. 409: alguien la cambió; se recarga. */
    fun saveEdit() {
        val current = state.value
        val view = current.view
        val text = current.editText?.trim()
        when {
            view == null || text == null || current.savingText -> Unit
            text == view.postcard.text -> cancelEdit()
            else -> sendEdit(view, text)
        }
    }

    private fun sendEdit(view: PostcardView, text: String) {
        mutableState.update { it.copy(savingText = true) }
        viewModelScope.launch {
            when (val result = repository.updatePostcardText(view.postcard, text)) {
                is Result.Success -> mutableState.update {
                    it.copy(
                        savingText = false,
                        editText = null,
                        view = view.copy(postcard = result.data),
                        message = UiText.Res(R.string.memories_text_saved)
                    )
                }
                is Result.Failure -> {
                    val conflict = result.error is AppError.Conflict
                    val invalid = result.error as? AppError.Validation
                    if (invalid != null) {
                        // 422 (p. ej. moderación): el motivo sale en el diálogo, que se queda abierto.
                        val reason = invalid.fieldErrors()[TEXT_FIELD] ?: invalid.toUiText()
                        mutableState.update { it.copy(savingText = false, editError = reason) }
                        return@launch
                    }
                    mutableState.update {
                        it.copy(
                            savingText = false,
                            editText = if (conflict) null else it.editText,
                            message = if (conflict) {
                                UiText.Res(R.string.memories_postcard_changed)
                            } else {
                                result.error.toUiText()
                            }
                        )
                    }
                    if (conflict) load()
                }
            }
        }
    }

    fun messageShown() = mutableState.update { it.copy(message = null) }
}
