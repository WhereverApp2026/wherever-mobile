package com.wherever.mobile.feature.business.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.business.domain.BusinessMenuRepository
import com.wherever.mobile.feature.business.domain.DISH_DESCRIPTION_MAX
import com.wherever.mobile.feature.business.domain.DISH_NAME_MAX
import com.wherever.mobile.feature.business.domain.DISH_PRICE_MAX
import com.wherever.mobile.feature.business.domain.DISH_SECTION_MAX
import com.wherever.mobile.feature.business.domain.NewDish
import com.wherever.mobile.feature.photos.domain.ImageState
import com.wherever.mobile.feature.photos.domain.PhotoRepository
import com.wherever.mobile.feature.photos.domain.UploadedImage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val MENU_LIMIT = "limite_menu"
private val PRICE = Regex("""^\d{0,6}(\.\d{0,2})?$""")

data class DishFormUiState(
    val name: String = "",
    val description: String = "",
    val price: String = "",
    val section: String = "",
    val tags: Set<String> = emptySet(),
    val photo: UploadedImage? = null,
    val uploading: Boolean = false,
    val saving: Boolean = false,
    val error: UiText? = null
) {
    val canSave: Boolean
        get() = !saving &&
            !uploading &&
            name.isNotBlank() &&
            section.isNotBlank() &&
            price.toDoubleOrNull()?.let { it <= DISH_PRICE_MAX } == true
}

/** 115 «Nuevo producto» (specs/nv-85): solo alta; la API no deja al dueño leer lo que ya guardó para editarlo. */
@HiltViewModel
class DishFormViewModel @Inject constructor(
    private val menu: BusinessMenuRepository,
    private val uploads: PhotoRepository
) : ViewModel() {
    private val mutableState = MutableStateFlow(DishFormUiState())
    val state: StateFlow<DishFormUiState> = mutableState.asStateFlow()

    private val savedChannel = Channel<Unit>(Channel.BUFFERED)
    val saved = savedChannel.receiveAsFlow()

    fun onName(text: String) = mutableState.update { it.copy(name = text.take(DISH_NAME_MAX)) }

    fun onDescription(text: String) = mutableState.update { it.copy(description = text.take(DISH_DESCRIPTION_MAX)) }

    /** Pesos con hasta dos decimales; la coma del teclado cuenta como punto. */
    fun onPrice(text: String) {
        val value = text.replace(',', '.')
        if (PRICE.matches(value)) mutableState.update { it.copy(price = value) }
    }

    fun onSection(text: String) = mutableState.update { it.copy(section = text.take(DISH_SECTION_MAX)) }

    fun toggleTag(tag: String) = mutableState.update {
        it.copy(tags = if (tag in it.tags) it.tags - tag else it.tags + tag)
    }

    /** La API solo acepta fotos ya publicadas: una en revisión o rechazada no se adjunta. */
    fun onPhoto(source: String?) {
        if (source == null || state.value.uploading) return
        mutableState.update { it.copy(uploading = true, error = null) }
        viewModelScope.launch {
            val result = uploads.upload(source)
            mutableState.update {
                when (result) {
                    is Result.Failure -> it.copy(uploading = false, error = result.error.toUiText())
                    is Result.Success -> when (result.data.state) {
                        ImageState.PUBLISHED -> it.copy(uploading = false, photo = result.data)
                        ImageState.REJECTED -> it.copy(uploading = false, error = UiText.Res(R.string.photo_rejected))
                        ImageState.IN_REVIEW -> it.copy(
                            uploading = false,
                            error = UiText.Res(R.string.biz_photo_in_review)
                        )
                    }
                }
            }
        }
    }

    fun save(businessId: String) {
        val current = state.value
        val price = current.price.toDoubleOrNull()
        if (!current.canSave || price == null) return
        mutableState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            val dish = NewDish(
                section = current.section,
                name = current.name,
                description = current.description,
                price = price,
                tags = current.tags.toList(),
                imageId = current.photo?.id
            )
            when (val result = menu.create(businessId, dish)) {
                is Result.Success -> {
                    mutableState.update { it.copy(saving = false) }
                    savedChannel.send(Unit)
                }
                // Lo escrito no se pierde.
                is Result.Failure -> mutableState.update { it.copy(saving = false, error = saveError(result.error)) }
            }
        }
    }

    private fun saveError(error: AppError): UiText =
        if (error is AppError.Conflict && error.apiMessage?.startsWith(MENU_LIMIT) == true) {
            UiText.Res(R.string.biz_menu_limit)
        } else {
            error.toUiText()
        }
}
