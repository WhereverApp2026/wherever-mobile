package com.wherever.mobile.feature.settings.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.auth.domain.AuthRepository
import com.wherever.mobile.feature.profile.domain.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val DELETE_CONFIRMATION = "ELIMINAR"

/** `mensaje` del 409 cuando un negocio propio tiene reservaciones por delante (backend nv-104). */
internal const val FUTURE_BOOKINGS = "reservas_futuras"

data class DeleteAccountUiState(
    val confirmation: String = "",
    val deleting: Boolean = false,
    val error: UiText? = null,
    /** 409 `reservas_futuras`: se explica y se ofrece ir al negocio (specs/nv-92 D-92c). */
    val futureBookings: Boolean = false
) {
    val canDelete: Boolean
        get() = confirmation == DELETE_CONFIRMATION && !deleting
}

/** Acciones de EliminarCuenta además de escribir la confirmación. */
internal data class DeleteAccountActions(val onDelete: () -> Unit, val onBack: () -> Unit, val onBusiness: () -> Unit)

@HiltViewModel
class DeleteAccountViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val authRepository: AuthRepository
) : ViewModel() {
    private val mutableState = MutableStateFlow(DeleteAccountUiState())
    val state: StateFlow<DeleteAccountUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<Unit>(Channel.BUFFERED)
    val deleted = eventChannel.receiveAsFlow()

    fun onConfirmationChange(value: String) = mutableState.update {
        it.copy(confirmation = value, error = null, futureBookings = false)
    }

    /** 204: la cuenta ya no existe; se borran tokens y datos locales (specs/nv-92). */
    fun delete() {
        val current = state.value
        if (!current.canDelete) return
        mutableState.update { it.copy(deleting = true, error = null, futureBookings = false) }
        viewModelScope.launch {
            when (val result = profileRepository.deleteAccount(current.confirmation)) {
                is Result.Success -> {
                    authRepository.clearLocalSession()
                    eventChannel.send(Unit)
                }
                is Result.Failure -> mutableState.update {
                    val future = result.error.isFutureBookings()
                    it.copy(
                        deleting = false,
                        futureBookings = future,
                        error = if (future) {
                            UiText.Res(
                                R.string.delete_account_future_bookings
                            )
                        } else {
                            result.error.toUiText()
                        }
                    )
                }
            }
        }
    }

    private fun AppError.isFutureBookings() = this is AppError.Conflict && apiMessage == FUTURE_BOOKINGS
}
