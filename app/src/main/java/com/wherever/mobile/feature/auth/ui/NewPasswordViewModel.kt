package com.wherever.mobile.feature.auth.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.common.isValidPassword
import com.wherever.mobile.core.common.maskEmail
import com.wherever.mobile.core.ui.DEFAULT_RETRY_SECONDS
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.fieldErrors
import com.wherever.mobile.core.ui.launchCountdown
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.auth.domain.AuthRepository
import com.wherever.mobile.feature.auth.domain.PostAuthDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val FIELD_NEW = "password_nuevo"

data class NewPasswordUiState(
    val maskedEmail: String = "",
    val code: String = "",
    val password: String = "",
    val confirm: String = "",
    val codeError: UiText? = null,
    val passwordError: UiText? = null,
    val confirmError: UiText? = null,
    val error: UiText? = null,
    /** 423: se agotaron los intentos de este código; solo sirve pedir otro. */
    val locked: Boolean = false,
    val submitting: Boolean = false,
    val sending: Boolean = false,
    val resent: Boolean = false,
    val secondsLeft: Long = 0
) {
    val canSubmit: Boolean
        get() = isCompleteCode(code) && isValidPassword(password) && confirm == password && !submitting && !locked

    val canResend: Boolean
        get() = secondsLeft == 0L && !sending
}

/**
 * NuevaContrasena (specs/nv-58): el código que llegó al correo, la contraseña nueva y su confirmación;
 * `POST /auth/restablecer` y entra con la sesión nueva. El código y la contraseña solo viven en memoria.
 */
@HiltViewModel
class NewPasswordViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: AuthRepository
) : ViewModel() {
    private val email: String = savedStateHandle["email"] ?: ""
    private val mutableState = MutableStateFlow(NewPasswordUiState(maskedEmail = maskEmail(email)))
    val state: StateFlow<NewPasswordUiState> = mutableState.asStateFlow()

    private val doneChannel = Channel<PostAuthDestination>(Channel.BUFFERED)
    val done = doneChannel.receiveAsFlow()

    private var timer: Job? = null

    init {
        // 03_Recuperar acaba de mandar el código: la API no manda otro antes de 60 s.
        startTimer(CODE_RESEND_SECONDS)
    }

    fun onCodeChange(value: String) = mutableState.update {
        it.copy(code = sanitizeCode(value), codeError = null, error = null)
    }

    fun onPasswordChange(value: String) = mutableState.update {
        it.copy(password = value, passwordError = null, confirmError = null, error = null)
    }

    fun onConfirmChange(value: String) = mutableState.update {
        it.copy(confirm = value, confirmError = null, error = null)
    }

    fun onPasswordBlur() = mutableState.update {
        val invalid = it.password.isNotEmpty() && !isValidPassword(it.password)
        it.copy(passwordError = if (invalid) UiText.Res(R.string.validation_password) else null)
    }

    fun onConfirmBlur() = mutableState.update {
        val mismatch = it.confirm.isNotEmpty() && it.confirm != it.password
        it.copy(confirmError = if (mismatch) UiText.Res(R.string.account_password_mismatch) else null)
    }

    fun submit() {
        val current = state.value
        if (!current.canSubmit) return
        mutableState.update { it.copy(submitting = true, error = null, resent = false) }
        viewModelScope.launch {
            when (val result = repository.resetPassword(email, current.code, current.password)) {
                is Result.Success -> {
                    mutableState.update { it.copy(submitting = false) }
                    doneChannel.send(result.data)
                }
                is Result.Failure -> onSubmitFailure(result.error)
            }
        }
    }

    /** «Reenviar código»: `POST /auth/recuperar` otra vez; el código anterior deja de servir. */
    fun resend() {
        if (!state.value.canResend) return
        mutableState.update { it.copy(sending = true, resent = false, error = null) }
        viewModelScope.launch {
            when (val result = repository.recoverPassword(email)) {
                is Result.Success -> {
                    mutableState.update {
                        it.copy(sending = false, resent = true, locked = false, code = "", codeError = null)
                    }
                    startTimer(CODE_RESEND_SECONDS)
                }
                is Result.Failure -> {
                    mutableState.update { it.copy(sending = false, error = result.error.toUiText()) }
                    if (result.error is AppError.RateLimited) {
                        startTimer(result.error.retryAfterSeconds ?: DEFAULT_RETRY_SECONDS)
                    }
                }
            }
        }
    }

    private fun onSubmitFailure(error: AppError) {
        val passwordError = error.fieldErrors()[FIELD_NEW]
        val problem = error.codeProblem()
        mutableState.update {
            when {
                passwordError != null -> it.copy(submitting = false, passwordError = passwordError)
                // El código se limpia para escribir el nuevo; la contraseña se conserva.
                problem != null -> it.copy(
                    submitting = false,
                    code = "",
                    codeError = problem.message(),
                    locked = problem == CodeProblem.LOCKED
                )
                else -> it.copy(submitting = false, error = error.toUiText())
            }
        }
    }

    private fun startTimer(seconds: Long) {
        timer?.cancel()
        timer = viewModelScope.launchCountdown(seconds) { left ->
            mutableState.update { it.copy(secondsLeft = left) }
        }
    }
}
