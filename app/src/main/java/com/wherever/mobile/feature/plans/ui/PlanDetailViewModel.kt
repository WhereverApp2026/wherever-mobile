package com.wherever.mobile.feature.plans.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.shiftIso
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.memories.domain.MemoriesRepository
import com.wherever.mobile.feature.offline.domain.OfflineAction
import com.wherever.mobile.feature.offline.domain.OfflineActionStatus
import com.wherever.mobile.feature.offline.domain.OfflineRepository
import com.wherever.mobile.feature.offline.domain.inPackageWindow
import com.wherever.mobile.feature.places.domain.PlaceCard
import com.wherever.mobile.feature.places.domain.PlacesRepository
import com.wherever.mobile.feature.plans.domain.Alternative
import com.wherever.mobile.feature.plans.domain.Plan
import com.wherever.mobile.feature.plans.domain.PlanStop
import com.wherever.mobile.feature.plans.domain.PlansRepository
import com.wherever.mobile.feature.plans.domain.ShareLink
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal const val MOVE_STEP_MINUTES = 15L
internal const val NEW_STOP_MINUTES = 60
private const val GAP_MINUTES = 15L
private const val MIN_QUERY = 2
private const val MAX_QUERY = 60

data class RemovedStop(val stop: PlanStop)

/** Máximo de paradas al editar (spec nv-24: 2 a 4, como 17_AjustaPlan y 41_AgregarParada). */
internal const val PLAN_MAX_STOPS = 4

/** 40_Cambiar: alternativas de una parada, la elegida y la búsqueda «Buscar otro lugar». */
data class AlternativesSheet(
    val stopId: String,
    val loading: Boolean = true,
    val items: List<Alternative> = emptyList(),
    val selected: String? = null,
    val searchOpen: Boolean = false,
    val query: String = ""
)

enum class AddStopTab { SUGGESTED, SEARCH }

/** 41_AgregarParada: sugeridas cerca de la última parada y búsqueda por nombre. */
data class AddStopSheet(
    val tab: AddStopTab = AddStopTab.SUGGESTED,
    val suggestions: List<Alternative> = emptyList(),
    val loadingSuggestions: Boolean = true,
    val query: String = "",
    val results: List<PlaceCard> = emptyList(),
    val searching: Boolean = false
)

/**
 * 42_Compartir (specs/nv-75): el enlace vigente de esta visita. La API no dice si el plan ya tiene uno,
 * así que se crea al abrir la hoja la primera vez y se reusa mientras la pantalla siga abierta.
 */
data class ShareSheet(
    val link: ShareLink? = null,
    val loading: Boolean = true,
    val confirmStop: Boolean = false,
    val stopping: Boolean = false
)

data class PlanDetailUiState(
    val loading: Boolean = true,
    val plan: Plan? = null,
    val busy: Boolean = false,
    val error: UiText? = null,
    val message: UiText? = null,
    val removed: RemovedStop? = null,
    val alternatives: AlternativesSheet? = null,
    val addStop: AddStopSheet? = null,
    val confirmDelete: Boolean = false,
    val renaming: String? = null,
    /** Ya terminó (última parada más su estancia): ofrece «Crear recuerdo» (specs/nv-83). */
    val past: Boolean = false,
    /** Ya tiene recuerdo: el botón dice «Actualizar recuerdo» y lo regenera. */
    val hasMemory: Boolean = false,
    val creatingMemory: Boolean = false,
    val share: ShareSheet? = null,
    /** Último enlace creado en esta visita: reabrir la hoja no crea otro (crear otro revoca el anterior). */
    val sharedLink: ShareLink? = null,
    /** Sin red: hora (HH:mm) del paquete guardado que se está mostrando (specs/nv-81). */
    val savedAt: String? = null,
    /** Acciones hechas sin red: por enviar, o devueltas con conflicto o rechazo. */
    val offlineActions: List<OfflineAction> = emptyList()
) {
    val offline: Boolean get() = savedAt != null
    val pendingCount: Int get() = offlineActions.count { it.status == OfflineActionStatus.PENDING }
    val offlineIssues: List<OfflineAction> get() = offlineActions.filter { it.status != OfflineActionStatus.PENDING }

    /** «Reservar el plan» (specs/nv-69): solo el dueño y con paradas; la API da 403 a los integrantes con `ver`. */
    val canBookPlan: Boolean get() = plan?.let { it.isOwner && it.stops.isNotEmpty() } == true
}

sealed interface PlanEvent {
    data class Share(val link: String) : PlanEvent

    data class Open(val planId: String) : PlanEvent

    data object Deleted : PlanEvent

    /** Recuerdo listo: 74_RecPlan (specs/nv-83). */
    data object MemoryReady : PlanEvent
}

/** 39_Plan, 40_Cambiar y 41_AgregarParada (specs/nv-24; US-055 a US-058, US-061, US-063 a US-066). */
@HiltViewModel
@Suppress("TooManyFunctions")
class PlanDetailViewModel @Inject constructor(
    private val plans: PlansRepository,
    private val places: PlacesRepository,
    private val clock: Clock,
    savedStateHandle: SavedStateHandle,
    private val memories: MemoriesRepository,
    private val offline: OfflineRepository
) : ViewModel() {
    private val planId: String = checkNotNull(savedStateHandle["id"])
    private val mutableState = MutableStateFlow(PlanDetailUiState())
    val state: StateFlow<PlanDetailUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<PlanEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    init {
        load()
        viewModelScope.launch {
            offline.observeActions(planId).collect { actions ->
                val before = state.value.pendingCount
                mutableState.update { it.copy(offlineActions = actions) }
                // La cola bajó: ya hubo red y se sincronizó; se recarga para ver lo que dejó el servidor.
                if (state.value.offline && state.value.pendingCount < before) load()
            }
        }
    }

    fun load() {
        mutableState.update { it.copy(loading = it.plan == null, error = null) }
        viewModelScope.launch {
            when (val result = plans.get(planId)) {
                is Result.Success -> {
                    val past = result.data.isPast(clock.instant())
                    mutableState.update { it.copy(loading = false, plan = result.data, past = past, savedAt = null) }
                    if (state.value.pendingCount > 0) offline.scheduleSync()
                    // El plan de hoy o mañana se guarda para verlo sin señal (specs/nv-81, D-81a).
                    if (inPackageWindow(result.data.date, clock)) launch { offline.savePackage(planId) }
                    if (past) loadMemory()
                }
                is Result.Failure -> showSavedOr(result.error)
            }
        }
    }

    /** Sin red, el paquete guardado; al volver la red, la sincronización actualiza lo guardado (D-81b). */
    private suspend fun showSavedOr(error: AppError) {
        val saved = if (error is AppError.Network || error is AppError.Timeout) offline.savedPlan(planId) else null
        if (saved == null) {
            mutableState.update { it.copy(loading = false, error = error.toUiText()) }
            return
        }
        val time = DateTimeFormatter.ofPattern("HH:mm").withZone(clock.zone).format(saved.savedAt)
        mutableState.update { it.copy(loading = false, plan = saved.plan, savedAt = time) }
        offline.scheduleSync()
    }

    /** «Entendido» en el aviso de un cambio sin red que no se aplicó. */
    fun dismissOfflineIssue(clientId: String) {
        viewModelScope.launch { offline.dismiss(clientId) }
    }

    /** Si falla, el botón dice «Crear recuerdo»: crearlo de nuevo lo regenera igual. */
    private suspend fun loadMemory() {
        val memory = (memories.planMemory(planId) as? Result.Success)?.data
        mutableState.update { it.copy(hasMemory = memory != null) }
    }

    /** «Crear recuerdo» o «Actualizar recuerdo»: el servidor lo arma con las paradas y las postales propias. */
    fun createMemory() {
        if (state.value.creatingMemory || !state.value.past) return
        mutableState.update { it.copy(creatingMemory = true) }
        viewModelScope.launch {
            when (val result = memories.createMemory(planId)) {
                is Result.Success -> {
                    mutableState.update { it.copy(creatingMemory = false, hasMemory = true) }
                    eventChannel.send(PlanEvent.MemoryReady)
                }
                is Result.Failure -> mutableState.update {
                    it.copy(creatingMemory = false, message = result.error.toUiText())
                }
            }
        }
    }

    /** US-063: quitar con deshacer. La última parada no se puede quitar (la API da 422). */
    fun removeStop(stop: PlanStop) {
        val plan = state.value.plan ?: return
        if (plan.stops.size <= 1) {
            mutableState.update { it.copy(message = UiText.Res(R.string.plan_last_stop)) }
            return
        }
        if (state.value.offline) {
            queue { offline.removeStop(plan, stop.id) }
            return
        }
        edit({ plans.removeStop(plan, stop.id) }) { it.copy(removed = RemovedStop(stop)) }
    }

    fun undoRemove() {
        val removed = state.value.removed ?: return
        val plan = state.value.plan ?: return
        mutableState.update { it.copy(removed = null) }
        edit({ plans.addStop(plan, removed.stop.placeId, removed.stop.arrives, removed.stop.minutes) })
    }

    fun undoExpired() = mutableState.update { it.copy(removed = null) }

    /** US-065: subir o bajar una parada. La API reparte las mismas horas en el orden nuevo. */
    fun moveUp(stop: PlanStop) = reorder(stop, -1)

    fun moveDown(stop: PlanStop) = reorder(stop, 1)

    private fun reorder(stop: PlanStop, delta: Int) {
        val plan = state.value.plan ?: return
        val ids = plan.stops.map { it.id }.toMutableList()
        val from = ids.indexOf(stop.id)
        val to = from + delta
        if (from < 0 || to !in ids.indices) return
        ids.add(to, ids.removeAt(from))
        edit({ plans.reorder(plan, ids) })
    }

    /** US-064: mover la hora de llegada en pasos de 15 min; la API recalcula traslados y costos (US-066). */
    fun shiftTime(stop: PlanStop, forward: Boolean) {
        val plan = state.value.plan ?: return
        val minutes = if (forward) MOVE_STEP_MINUTES else -MOVE_STEP_MINUTES
        edit({ plans.moveStop(plan, stop.id, shiftIso(stop.arrives, minutes)) })
    }

    /** 40_Cambiar (US-056): alternativas para cambiar una parada. */
    fun openAlternatives(stop: PlanStop) {
        mutableState.update { it.copy(alternatives = AlternativesSheet(stop.id)) }
        loadAlternatives(stop.id, query = null)
    }

    private fun loadAlternatives(stopId: String, query: String?) {
        val plan = state.value.plan ?: return
        viewModelScope.launch {
            val result = plans.alternatives(plan, stopId, query)
            mutableState.update {
                val sheet = it.alternatives?.takeIf { s -> s.stopId == stopId && (query == null || s.query == query) }
                    ?: return@update it
                it.copy(
                    alternatives = sheet.copy(
                        loading = false,
                        items = (result as? Result.Success)?.data.orEmpty(),
                        selected = null
                    ),
                    message = (result as? Result.Failure)?.error?.toUiText()
                )
            }
        }
    }

    fun closeAlternatives() = mutableState.update { it.copy(alternatives = null) }

    fun selectAlternative(alternative: Alternative) =
        mutableState.update { it.copy(alternatives = it.alternatives?.copy(selected = alternative.placeId)) }

    /** «Buscar otro lugar»: la API busca por nombre cerca de la parada (`?q=`, 2 a 60). */
    fun openAlternativeSearch() =
        mutableState.update { it.copy(alternatives = it.alternatives?.copy(searchOpen = true)) }

    fun onAlternativeQuery(query: String) {
        val sheet = state.value.alternatives ?: return
        val text = query.take(MAX_QUERY)
        mutableState.update { it.copy(alternatives = sheet.copy(query = text)) }
        if (text.trim().length < MIN_QUERY) return
        mutableState.update { it.copy(alternatives = it.alternatives?.copy(loading = true)) }
        loadAlternatives(sheet.stopId, text)
    }

    /** «Cambiar parada» con la alternativa elegida. */
    fun replaceSelected() {
        val plan = state.value.plan ?: return
        val sheet = state.value.alternatives ?: return
        val placeId = sheet.selected ?: return
        mutableState.update { it.copy(alternatives = null) }
        edit({ plans.replaceStop(plan, sheet.stopId, placeId) })
    }

    /** «Quitar esta parada» desde 40_Cambiar. */
    fun removeFromSheet() {
        val stop = state.value.plan?.stops?.firstOrNull { it.id == state.value.alternatives?.stopId } ?: return
        mutableState.update { it.copy(alternatives = null) }
        removeStop(stop)
    }

    /** 41_AgregarParada (US-057): sugeridas = alternativas de la última parada (cerca y abiertas a esa hora). */
    fun openAddStop() {
        val plan = state.value.plan ?: return
        if (plan.stops.size >= PLAN_MAX_STOPS) return
        mutableState.update { it.copy(addStop = AddStopSheet()) }
        val last = plan.stops.maxByOrNull { it.arrives } ?: run {
            mutableState.update { it.copy(addStop = it.addStop?.copy(loadingSuggestions = false)) }
            return
        }
        viewModelScope.launch {
            val found = (plans.alternatives(plan, last.id, null) as? Result.Success)?.data.orEmpty()
            mutableState.update { it.copy(addStop = it.addStop?.copy(suggestions = found, loadingSuggestions = false)) }
        }
    }

    fun closeAddStop() = mutableState.update { it.copy(addStop = null) }

    fun onAddTab(tab: AddStopTab) = mutableState.update { it.copy(addStop = it.addStop?.copy(tab = tab)) }

    fun onAddQuery(query: String) {
        mutableState.update { it.copy(addStop = it.addStop?.copy(query = query)) }
        if (query.trim().length < MIN_QUERY) return
        mutableState.update { it.copy(addStop = it.addStop?.copy(searching = true)) }
        viewModelScope.launch {
            val found = (places.search(query) as? Result.Success)?.data.orEmpty()
            mutableState.update {
                val sheet = it.addStop ?: return@update it
                if (sheet.query == query) it.copy(addStop = sheet.copy(results = found, searching = false)) else it
            }
        }
    }

    fun addPlace(place: PlaceCard) = addAt(place.id)

    fun addSuggestion(alternative: Alternative) = addAt(alternative.placeId)

    /** La parada nueva va al final, 15 min después de que termina la última. */
    private fun addAt(placeId: String) {
        val plan = state.value.plan ?: return
        val arrives = nextArrival(plan) ?: return
        mutableState.update { it.copy(addStop = null) }
        edit({ plans.addStop(plan, placeId, arrives, NEW_STOP_MINUTES) })
    }

    /** Hora de llegada de la parada que se agregaría. */
    fun nextArrival(plan: Plan): String? {
        val last = plan.stops.maxByOrNull { it.arrives } ?: return null
        return shiftIso(last.arrives, last.minutes + GAP_MINUTES)
    }

    /** US-061 y 42_Compartir: abre la hoja con el enlace (vence en 7 días); lo crea solo si no hay uno. */
    fun share() {
        val current = state.value
        val plan = current.plan
        if (plan == null || current.share != null) return
        val reused = current.sharedLink
        mutableState.update { it.copy(share = ShareSheet(link = reused, loading = reused == null)) }
        if (reused == null) createLink(plan)
    }

    private fun createLink(plan: Plan) {
        viewModelScope.launch {
            when (val result = plans.share(plan)) {
                is Result.Success -> mutableState.update {
                    it.copy(sharedLink = result.data, share = it.share?.copy(link = result.data, loading = false))
                }
                is Result.Failure -> mutableState.update { it.copy(share = null, message = result.error.toUiText()) }
            }
        }
    }

    /** «Compartir enlace»: el selector del sistema (WhatsApp, correo…). */
    fun sendLink() {
        val link = state.value.share?.link ?: return
        viewModelScope.launch { eventChannel.send(PlanEvent.Share(link.link)) }
    }

    fun linkCopied() = mutableState.update { it.copy(message = UiText.Res(R.string.plan_share_copied)) }

    fun closeShare() = mutableState.update { if (it.share?.stopping == true) it else it.copy(share = null) }

    fun askStopSharing() = mutableState.update { it.copy(share = it.share?.copy(confirmStop = true)) }

    fun cancelStopSharing() = mutableState.update { it.copy(share = it.share?.copy(confirmStop = false)) }

    /** «Dejar de compartir»: el enlace deja de servir. Sin enlace activo (404) es lo mismo para quien lo pide. */
    fun stopSharing() {
        val sheet = state.value.share ?: return
        if (sheet.stopping) return
        mutableState.update { it.copy(share = sheet.copy(confirmStop = false, stopping = true)) }
        viewModelScope.launch {
            val result = plans.stopSharing(planId)
            val done = result is Result.Success || (result as? Result.Failure)?.error is AppError.NotFound
            mutableState.update {
                if (done) {
                    it.copy(share = null, sharedLink = null, message = UiText.Res(R.string.plan_share_stopped))
                } else {
                    it.copy(
                        share = it.share?.copy(stopping = false),
                        message = (result as Result.Failure).error.toUiText()
                    )
                }
            }
        }
    }

    /** US-058: repetir el plan mañana con las mismas horas. */
    fun repeatTomorrow() {
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val result = plans.clone(planId, LocalDate.now(clock).plusDays(1).toString())) {
                is Result.Success -> {
                    mutableState.update { it.copy(busy = false) }
                    eventChannel.send(PlanEvent.Open(result.data.id))
                }
                is Result.Failure -> mutableState.update { it.copy(busy = false, message = result.error.toUiText()) }
            }
        }
    }

    fun startRename() = mutableState.update { it.copy(renaming = it.plan?.name.orEmpty()) }

    fun onRename(name: String) = mutableState.update { it.copy(renaming = name.take(NAME_MAX)) }

    fun cancelRename() = mutableState.update { it.copy(renaming = null) }

    fun confirmRename() {
        val plan = state.value.plan ?: return
        val name = state.value.renaming?.trim().orEmpty()
        mutableState.update { it.copy(renaming = null) }
        if (name.isEmpty() || name == plan.name) return
        if (state.value.offline) {
            queue { offline.rename(plan, name) }
            return
        }
        edit({ plans.rename(plan, name) })
    }

    /** Sin red: el cambio se ve ya y se manda con `POST /sync/pendientes` al volver la red (D-81c). */
    private fun queue(change: suspend () -> Plan) {
        viewModelScope.launch {
            val plan = change()
            mutableState.update { it.copy(plan = plan, message = UiText.Res(R.string.offline_queued)) }
        }
    }

    fun askDelete() = mutableState.update { it.copy(confirmDelete = true) }

    fun cancelDelete() = mutableState.update { it.copy(confirmDelete = false) }

    fun delete() {
        val plan = state.value.plan ?: return
        mutableState.update { it.copy(confirmDelete = false, busy = true) }
        viewModelScope.launch {
            when (val result = plans.delete(plan)) {
                is Result.Success -> eventChannel.send(PlanEvent.Deleted)
                is Result.Failure -> mutableState.update { it.copy(busy = false, message = result.error.toUiText()) }
            }
        }
    }

    fun messageShown() = mutableState.update { it.copy(message = null) }

    /**
     * Toda edición devuelve el plan recalculado. Con 409 (otro dispositivo cambió el plan) se recarga y se
     * avisa, sin reintentar a ciegas.
     */
    private fun edit(call: suspend () -> Result<Plan>, onSuccess: (PlanDetailUiState) -> PlanDetailUiState = { it }) {
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val result = call()) {
                is Result.Success -> mutableState.update { onSuccess(it.copy(busy = false, plan = result.data)) }
                is Result.Failure -> {
                    val conflict = result.error is AppError.Conflict
                    mutableState.update {
                        it.copy(
                            busy = false,
                            message = if (conflict) UiText.Res(R.string.plan_conflict) else result.error.toUiText()
                        )
                    }
                    if (conflict) load()
                }
            }
        }
    }

    private companion object {
        const val NAME_MAX = 80
    }
}

/** Terminó: la última parada más su estancia ya pasó; sin paradas, el día del plan ya pasó (nv-83). */
internal fun Plan.isPast(now: Instant): Boolean {
    val end = stops.mapNotNull { stop ->
        runCatching { Instant.parse(stop.arrives).plus(Duration.ofMinutes(stop.minutes.toLong())) }.getOrNull()
    }.maxOrNull() ?: runCatching { Instant.parse(date).plus(Duration.ofDays(1)) }.getOrNull()
    return end != null && end.isBefore(now)
}
