package com.wherever.mobile.feature.settings.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.profile.domain.PreferencesPatch
import com.wherever.mobile.feature.profile.domain.PrivacyPatch
import com.wherever.mobile.feature.profile.domain.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Lo que la cuenta tiene encendido; los avisos de reservas no se apagan (la API responde 422). */
data class NotificationChannels(
    val plansAndFriends: Boolean,
    val reminders: Boolean,
    val emailPromotions: Boolean,
    /** La API no devuelve el número (solo guarda su HMAC): se sabe si se deja encontrar por él. */
    val foundByPhone: Boolean
)

data class NotificationChannelsUiState(
    /** `null` hasta leer el perfil con red. */
    val channels: NotificationChannels? = null,
    val loadError: UiText? = null,
    val saving: Boolean = false,
    val error: UiText? = null,
    val confirmRemovePhone: Boolean = false
)

internal data class NotificationChannelsActions(
    val onBack: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onPlansAndFriends: (Boolean) -> Unit = {},
    val onReminders: (Boolean) -> Unit = {},
    val onEmailPromotions: (Boolean) -> Unit = {},
    val onRemovePhone: () -> Unit = {}
)

/** 121 «Avisos por canal y teléfono» (specs/nv-90): preferencias de la cuenta, no de este dispositivo. */
@HiltViewModel
class NotificationChannelsViewModel @Inject constructor(private val repository: ProfileRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(NotificationChannelsUiState())
    val state: StateFlow<NotificationChannelsUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(repository.observeProfile(), repository.observeExtras()) { profile, extras ->
                if (profile == null || extras == null) return@combine null
                NotificationChannels(
                    // Un solo interruptor para `social` y `grupos`: encendido si llega alguno de los dos.
                    plansAndFriends = extras.social || profile.preferences.notifications.groups,
                    reminders = extras.planReminders,
                    emailPromotions = extras.emailPromotions,
                    foundByPhone = profile.privacy.searchableByPhone
                )
            }.collect { channels -> mutableState.update { it.copy(channels = channels) } }
        }
        load()
    }

    fun load() {
        mutableState.update { it.copy(loadError = null) }
        viewModelScope.launch {
            val result = repository.refresh()
            if (result is Result.Failure) mutableState.update { it.copy(loadError = result.error.toUiText()) }
        }
    }

    fun setPlansAndFriends(enabled: Boolean) =
        save { repository.updatePreferences(PreferencesPatch(social = enabled, groups = enabled)) }

    fun setReminders(enabled: Boolean) = save {
        repository.updatePreferences(PreferencesPatch(planReminders = enabled))
    }

    fun setEmailPromotions(enabled: Boolean) =
        save { repository.updatePrivacy(PrivacyPatch(emailPromotions = enabled)) }

    fun askRemovePhone() = mutableState.update { it.copy(confirmRemovePhone = true) }

    fun dismissRemovePhone() = mutableState.update { it.copy(confirmRemovePhone = false) }

    /** La API no borra el teléfono (solo `PUT`): se apaga que me encuentren por él. */
    fun removePhone() {
        mutableState.update { it.copy(confirmRemovePhone = false) }
        save { repository.updatePrivacy(PrivacyPatch(searchableByPhone = false)) }
    }

    /** El interruptor sale del repositorio: si falla, sigue mostrando el valor anterior. */
    private fun save(call: suspend () -> Result<Unit>) {
        mutableState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            val result = call()
            mutableState.update { it.copy(saving = false, error = (result as? Result.Failure)?.error?.toUiText()) }
        }
    }
}
