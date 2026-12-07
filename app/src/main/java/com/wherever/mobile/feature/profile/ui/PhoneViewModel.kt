package com.wherever.mobile.feature.profile.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.fieldErrors
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.account.domain.AccountRepository
import com.wherever.mobile.feature.account.domain.DialCode
import com.wherever.mobile.feature.account.domain.toE164
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Teléfono de 84_DatosPers (specs/nv-80). `registered` es `null` mientras no se sabe (p. ej. sin red):
 * la API nunca devuelve el número, solo si hay uno.
 */
data class PhoneUiState(
    val registered: Boolean? = null,
    val open: Boolean = false,
    val dialCode: DialCode = DialCode.MX,
    val number: String = "",
    val saving: Boolean = false,
    val error: UiText? = null,
    val justSaved: Boolean = false
) {
    val canSave: Boolean
        get() = !saving && number.isNotBlank()
}

/** Acciones de la fila y la hoja de teléfono; la pantalla solo las envía. */
data class PhoneActions(
    val onOpen: () -> Unit = {},
    val onDismiss: () -> Unit = {},
    val onDialCode: (DialCode) -> Unit = {},
    val onNumber: (String) -> Unit = {},
    val onSave: () -> Unit = {}
)

@HiltViewModel
class PhoneViewModel @Inject constructor(private val repository: AccountRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(PhoneUiState())
    val state: StateFlow<PhoneUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            (repository.phoneRegistered() as? Result.Success)?.let { result ->
                mutableState.update { it.copy(registered = result.data) }
            }
        }
    }

    /** La hoja siempre abre vacía: el número guardado no se puede mostrar. */
    fun open() = mutableState.update {
        it.copy(open = true, number = "", error = null, justSaved = false)
    }

    fun dismiss() = mutableState.update { if (it.saving) it else it.copy(open = false, error = null) }

    fun onDialCode(code: DialCode) = mutableState.update { it.copy(dialCode = code, error = null) }

    fun onNumber(value: String) = mutableState.update { it.copy(number = value, error = null) }

    fun save() {
        val current = state.value
        if (!current.canSave) return
        val e164 = toE164(current.dialCode, current.number)
        if (e164 == null) {
            mutableState.update { it.copy(error = INVALID) }
            return
        }
        mutableState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.changePhone(e164)) {
                is Result.Success -> mutableState.update {
                    it.copy(saving = false, open = false, number = "", registered = true, justSaved = true)
                }
                is Result.Failure -> mutableState.update { it.copy(saving = false, error = messageFor(result.error)) }
            }
        }
    }

    /** 409 y 422 traen su texto de la API; si el 422 no dice el campo, se usa el propio. */
    private fun messageFor(error: AppError): UiText = when (error) {
        is AppError.Conflict -> if (error.apiMessage.isNullOrBlank()) TAKEN else error.toUiText()
        is AppError.Validation -> error.fieldErrors()[FIELD] ?: INVALID
        else -> error.toUiText()
    }

    private companion object {
        const val FIELD = "telefono"
        val INVALID = UiText.Res(R.string.phone_invalid)
        val TAKEN = UiText.Res(R.string.phone_taken)
    }
}
