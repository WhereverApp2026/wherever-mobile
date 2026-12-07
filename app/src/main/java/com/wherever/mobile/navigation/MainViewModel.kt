package com.wherever.mobile.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.BuildConfig
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.network.SessionEvents
import com.wherever.mobile.core.notifications.DeviceRegistration
import com.wherever.mobile.core.notifications.InAppPush
import com.wherever.mobile.core.notifications.InAppPushes
import com.wherever.mobile.core.notifications.PushDestination
import com.wherever.mobile.feature.auth.domain.AuthRepository
import com.wherever.mobile.feature.plans.domain.sharedPlanCode
import com.wherever.mobile.feature.profile.domain.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.net.URI
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class StartDestination { WELCOME, HOME }

/** `ACCOUNT_DELETED`: el perfil llegó con `eliminar_en` (cuenta en borrado, specs/nv-92 D-92a). */
enum class RootEvent { SESSION_EXPIRED, ACCOUNT_DELETED }

private const val STOP_TIMEOUT_MILLIS = 5_000L

/** Host de los enlaces de plan: el backend arma `{APP_LINK_BASE}/plan#codigo=…` con el host de su API. */
private val appLinkHost: String = URI(BuildConfig.API_BASE_URL).host.orEmpty()

/** Tiempo que el aviso dentro de la app queda visible. */
const val BANNER_MILLIS = 8_000L

/**
 * Decide el primer destino (SessionGate de specs/nv-04 §2.4).
 * Con sesión entra de inmediato con lo que hay en Room y valida detrás: si el servidor rechaza
 * el refresh, [SessionEvents] lleva a Login.
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
    private val sessionEvents: SessionEvents,
    private val deviceRegistration: DeviceRegistration,
    private val inAppPushes: InAppPushes
) : ViewModel() {
    private val mutableStart = MutableStateFlow<StartDestination?>(null)
    val start: StateFlow<StartDestination?> = mutableStart.asStateFlow()

    /** `claro`, `oscuro` o `sistema`. */
    val theme: StateFlow<String> = profileRepository.observeProfile()
        .map { it?.preferences?.theme ?: "sistema" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), "sistema")

    private val eventChannel = Channel<RootEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    private val pushChannel = Channel<PushDestination>(Channel.CONFLATED)

    /** Destinos de los push tocados; la raíz los navega (specs/nv-46). */
    val pushes = pushChannel.receiveAsFlow()

    private val sharedPlanChannel = Channel<String>(Channel.CONFLATED)

    /** Códigos de enlaces de plan abiertos (specs/nv-75); la raíz abre la vista pública. */
    val sharedPlans = sharedPlanChannel.receiveAsFlow()

    private val mutableBanner = MutableStateFlow<InAppPush?>(null)

    /** 88_PushBanner: el push que llegó con la app abierta; se va solo a los [BANNER_MILLIS]. */
    val banner: StateFlow<InAppPush?> = mutableBanner.asStateFlow()

    private var bannerJob: Job? = null

    fun onForeground(visible: Boolean) {
        inAppPushes.foreground = visible
    }

    fun onBannerOpen() {
        val push = mutableBanner.value ?: return
        mutableBanner.value = null
        onPushOpened(push.data)
    }

    fun onBannerLater() {
        mutableBanner.value = null
    }

    init {
        viewModelScope.launch {
            inAppPushes.pushes.collect { push ->
                mutableBanner.value = push
                bannerJob?.cancel()
                bannerJob = launch {
                    delay(BANNER_MILLIS)
                    if (mutableBanner.value === push) mutableBanner.value = null
                }
            }
        }
        viewModelScope.launch {
            sessionEvents.sessionExpired.collect {
                authRepository.clearLocalSession()
                eventChannel.send(RootEvent.SESSION_EXPIRED)
            }
        }
        viewModelScope.launch { decideStart() }
    }

    private suspend fun decideStart() {
        if (!authRepository.hasSession()) {
            mutableStart.value = StartDestination.WELCOME
            return
        }
        // Una cuenta en borrado ya no se puede usar ni cancelar (backend nv-104): se cierra la sesión local.
        if (profileRepository.observeProfile().firstOrNull()?.deleteAt != null) {
            authRepository.clearLocalSession()
            mutableStart.value = StartDestination.WELCOME
            return
        }
        // El token de FCM pudo cambiar con la app cerrada: se vuelve a mandar en cada arranque con sesión.
        deviceRegistration.registerInBackground()
        mutableStart.value = StartDestination.HOME
        val refreshed = profileRepository.refresh()
        if ((refreshed as? Result.Success)?.data?.deleteAt != null) {
            authRepository.clearLocalSession()
            eventChannel.send(RootEvent.ACCOUNT_DELETED)
        }
    }

    /**
     * Push tocado. Sin sesión, o con la cuenta en borrado, no navega: la app abre donde le toca
     * y el aviso sigue en la lista del servidor.
     */
    /**
     * Enlace abierto desde fuera (`https://{host de la API}/plan#codigo=…` o `wherever://plan/…`). Solo con
     * sesión, como los push: unirse pide cuenta. Un enlace ajeno o mal formado se ignora (specs/nv-75 §5).
     */
    fun onLinkOpened(link: String?) {
        val code = sharedPlanCode(link, appLinkHost) ?: return
        viewModelScope.launch {
            if (!authRepository.hasSession()) return@launch
            if (profileRepository.observeProfile().firstOrNull()?.deleteAt != null) return@launch
            sharedPlanChannel.send(code)
        }
    }

    fun onPushOpened(data: Map<String, String?>) {
        val destination = PushDestination.from(data) ?: return
        viewModelScope.launch {
            if (!authRepository.hasSession()) return@launch
            if (profileRepository.observeProfile().firstOrNull()?.deleteAt != null) return@launch
            pushChannel.send(destination)
        }
    }
}
