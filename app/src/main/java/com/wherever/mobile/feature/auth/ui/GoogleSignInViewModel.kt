package com.wherever.mobile.feature.auth.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.fieldErrors
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.auth.domain.AuthRepository
import com.wherever.mobile.feature.auth.domain.BirthDateIssue
import com.wherever.mobile.feature.auth.domain.GoogleSignInConfig
import com.wherever.mobile.feature.auth.domain.GoogleSignInResult
import com.wherever.mobile.feature.auth.domain.GoogleSignup
import com.wherever.mobile.feature.auth.domain.PostAuthDestination
import com.wherever.mobile.feature.auth.domain.validateBirthDate
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Lo que pide la API a una cuenta nueva de Google antes de crearla (specs/nv-70): 18+ y términos. */
data class GoogleSignupForm(
    val birthDate: LocalDate? = null,
    val birthDateError: UiText? = null,
    val acceptsTerms: Boolean = false,
    val submitting: Boolean = false,
    val error: UiText? = null
) {
    val canSubmit: Boolean
        get() = birthDate != null && birthDateError == null && acceptsTerms && !submitting
}

/** «Continuar con Google» de 03_Login y 05_Registro. [signup] no nulo = hoja «Completa tu registro» abierta. */
data class GoogleSignInUiState(
    val available: Boolean = false,
    val submitting: Boolean = false,
    val error: UiText? = null,
    val signup: GoogleSignupForm? = null,
    /** "Hoy" según el reloj inyectado; acota el calendario (nv-42). */
    val today: LocalDate = LocalDate.ofEpochDay(0)
)

sealed interface GoogleSignInEvent {
    /** La pantalla abre el selector de Credential Manager con el ID de cliente web. */
    data class OpenPicker(val serverClientId: String) : GoogleSignInEvent

    data class SignedIn(val destination: PostAuthDestination) : GoogleSignInEvent
}

/**
 * Entrar con Google (specs/nv-70): el selector da un `id_token`, se manda a `POST /auth/google` y, si la API dice que
 * la cuenta es nueva (422 `registro_incompleto`), se pide fecha de nacimiento y términos y se reenvía.
 * El `id_token` vive solo en memoria mientras se completa el registro: nunca va al estado, a Room ni a los logs.
 */
@HiltViewModel
class GoogleSignInViewModel @Inject constructor(
    private val repository: AuthRepository,
    private val config: GoogleSignInConfig,
    private val clock: Clock
) : ViewModel() {
    private val mutableState = MutableStateFlow(
        GoogleSignInUiState(available = config.isAvailable, today = LocalDate.now(clock))
    )
    val state: StateFlow<GoogleSignInUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<GoogleSignInEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    private var idToken: String? = null

    fun onGoogleClick() {
        val current = state.value
        if (current.submitting || current.signup != null) return
        if (!config.isAvailable) {
            mutableState.update { it.copy(error = UNAVAILABLE) }
            return
        }
        mutableState.update { it.copy(submitting = true, error = null) }
        viewModelScope.launch { eventChannel.send(GoogleSignInEvent.OpenPicker(config.webClientId)) }
    }

    fun onPickerResult(result: GooglePickerResult) {
        when (result) {
            is GooglePickerResult.Token -> {
                idToken = result.idToken
                signIn(signup = null)
            }
            // Cerrar el selector deja la pantalla como estaba, sin error.
            GooglePickerResult.Cancelled -> mutableState.update { it.copy(submitting = false) }
            GooglePickerResult.NoAccount -> mutableState.update { it.copy(submitting = false, error = NO_ACCOUNT) }
            GooglePickerResult.Failed -> mutableState.update { it.copy(submitting = false, error = GOOGLE_FAILED) }
        }
    }

    fun onSignupBirthDate(value: LocalDate) = updateSignup {
        copy(birthDate = value, birthDateError = validateBirthDate(value, clock)?.toUiText(), error = null)
    }

    fun onSignupTerms(value: Boolean) = updateSignup { copy(acceptsTerms = value, error = null) }

    fun submitSignup() {
        val form = state.value.signup ?: return
        val birthDate = form.birthDate
        if (!form.canSubmit || birthDate == null) return
        updateSignup { copy(submitting = true, error = null) }
        signIn(GoogleSignup(birthDate = birthDate.toString(), acceptsTerms = true))
    }

    /** Cerrar la hoja sin crear la cuenta: se olvida el token y la pantalla queda como estaba. */
    fun dismissSignup() {
        idToken = null
        mutableState.update { it.copy(signup = null, submitting = false) }
    }

    private fun signIn(signup: GoogleSignup?) {
        val token = idToken ?: return
        viewModelScope.launch {
            when (val result = repository.signInWithGoogle(token, signup)) {
                is Result.Success -> when (val outcome = result.data) {
                    is GoogleSignInResult.SignedIn -> {
                        idToken = null
                        mutableState.update { it.copy(submitting = false, signup = null, error = null) }
                        eventChannel.send(GoogleSignInEvent.SignedIn(outcome.destination))
                    }
                    GoogleSignInResult.NeedsSignup -> mutableState.update {
                        it.copy(signup = it.signup?.copy(submitting = false) ?: GoogleSignupForm())
                    }
                }
                is Result.Failure -> onFailure(result.error)
            }
        }
    }

    private fun onFailure(error: AppError) {
        val fields = error.fieldErrors()
        val signup = state.value.signup
        if (signup != null && error is AppError.Validation && fields.isNotEmpty()) {
            // 18+ o términos rechazados por la API: se corrige en la hoja con el mismo token.
            updateSignup {
                copy(
                    submitting = false,
                    birthDateError = fields["fecha_nacimiento"] ?: birthDateError,
                    error = fields["acepta_terminos"]
                )
            }
            return
        }
        val message = when (error) {
            is AppError.Conflict -> LINKED
            is AppError.Unauthorized -> REJECTED
            else -> error.toUiText()
        }
        if (signup != null && error.isRetryable()) {
            updateSignup { copy(submitting = false, error = message) }
            return
        }
        // Token rechazado, cuenta ya ligada u otra falla definitiva: se cierra la hoja y se olvida el token.
        idToken = null
        mutableState.update { it.copy(submitting = false, signup = null, error = message) }
    }

    /** Sin red, timeout, 429 o 5xx: el mismo token sirve para reintentar desde la hoja. */
    private fun AppError.isRetryable() = this is AppError.Network ||
        this is AppError.Timeout ||
        this is AppError.RateLimited ||
        this is AppError.Server

    private fun updateSignup(transform: GoogleSignupForm.() -> GoogleSignupForm) = mutableState.update {
        it.copy(signup = it.signup?.transform())
    }

    private fun BirthDateIssue.toUiText(): UiText = when (this) {
        BirthDateIssue.FUTURE -> UiText.Res(R.string.validation_birth_date_future)
        BirthDateIssue.TOO_OLD -> UiText.Res(R.string.validation_birth_date_too_old)
        BirthDateIssue.UNDERAGE -> UiText.Res(R.string.validation_adult)
    }

    private companion object {
        val UNAVAILABLE = UiText.Res(R.string.auth_google_unavailable)
        val NO_ACCOUNT = UiText.Res(R.string.auth_google_error_no_account)
        val GOOGLE_FAILED = UiText.Res(R.string.auth_google_error_failed)
        val REJECTED = UiText.Res(R.string.auth_google_error_rejected)
        val LINKED = UiText.Res(R.string.auth_google_error_linked)
    }
}
