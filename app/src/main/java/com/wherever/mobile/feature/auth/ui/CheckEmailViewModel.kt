package com.wherever.mobile.feature.auth.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.common.maskEmail
import com.wherever.mobile.core.ui.DEFAULT_RETRY_SECONDS
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.launchCountdown
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.auth.domain.AuthRepository
import com.wherever.mobile.feature.profile.domain.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CheckEmailUiState(
    val maskedEmail: String,
    val code: String = "",
    val codeError: UiText? = null,
    /** 423: se agotaron los intentos de este código; solo sirve pedir otro. */
    val locked: Boolean = false,
    val verifying: Boolean = false,
    val verified: Boolean = false,
    val secondsLeft: Long = 0,
    val sending: Boolean = false,
    val resent: Boolean = false,
    val error: UiText? = null,
    /** Recién registrado (specs/nv-96): «Hacerlo después» sigue a Gustos sin verificar. */
    val onboarding: Boolean = false
) {
    val canVerify: Boolean
        get() = isCompleteCode(code) && !verifying && !locked && !verified

    val canResend: Boolean
        get() = secondsLeft == 0L && !sending && !verified
}

/**
 * 04_RevisaCorreo (specs/nv-58): verificar el correo con el código de 6 dígitos (`POST /auth/verificar-correo`).
 * Se abre al terminar el registro con correo (specs/nv-96), desde el aviso de Perfil, desde Datos personales y
 * desde Reservar con 403 `correo_no_verificado`. El registro y el cambio de correo ya mandaron el código, así que
 * al abrir no se manda otro. Sin correo en la ruta (Reservar) se toma el del perfil guardado.
 */
@HiltViewModel
class CheckEmailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: AuthRepository,
    private val profiles: ProfileRepository
) : ViewModel() {
    private val email: String = savedStateHandle["email"] ?: ""

    private val mutableState = MutableStateFlow(
        CheckEmailUiState(maskEmail(email), onboarding = savedStateHandle["onboarding"] ?: false)
    )
    val state: StateFlow<CheckEmailUiState> = mutableState.asStateFlow()

    private val verifiedChannel = Channel<Unit>(Channel.BUFFERED)

    /** Correo verificado: la pantalla vuelve a Perfil, que ya refrescó el perfil sin el aviso. */
    val verified = verifiedChannel.receiveAsFlow()

    private var timer: Job? = null

    init {
        if (email.isBlank()) {
            viewModelScope.launch {
                val saved = profiles.observeProfile().first()?.email.orEmpty()
                mutableState.update { it.copy(maskedEmail = maskEmail(saved)) }
            }
        }
    }

    fun onCodeChange(value: String) = mutableState.update {
        it.copy(code = sanitizeCode(value), codeError = null, error = null)
    }

    fun verify() {
        val current = state.value
        if (!current.canVerify) return
        mutableState.update { it.copy(verifying = true, error = null, resent = false) }
        viewModelScope.launch {
            when (val result = repository.verifyEmail(current.code)) {
                is Result.Success -> {
                    mutableState.update { it.copy(verifying = false, verified = true) }
                    // Perfil, Datos personales y Reservar leen `correo_verificado` del perfil guardado.
                    profiles.refresh()
                    verifiedChannel.send(Unit)
                }
                is Result.Failure -> onVerifyFailure(result.error)
            }
        }
    }

    /** «Reenviar código» (`POST /auth/reenviar-verificacion`): el código anterior deja de servir. */
    fun resend() {
        if (!state.value.canResend) return
        mutableState.update { it.copy(sending = true, resent = false, error = null) }
        viewModelScope.launch {
            when (val result = repository.resendVerification()) {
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

    private fun onVerifyFailure(error: AppError) {
        val problem = error.codeProblem()
        mutableState.update {
            if (problem != null) {
                it.copy(
                    verifying = false,
                    code = "",
                    codeError = problem.message(),
                    locked = problem == CodeProblem.LOCKED
                )
            } else {
                it.copy(verifying = false, error = error.toUiText())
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
