package com.wherever.mobile.feature.groups.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.fieldErrors
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.groups.domain.GroupsRepository
import com.wherever.mobile.feature.groups.domain.NewVote
import com.wherever.mobile.feature.groups.domain.VOTE_MAX_OPTIONS
import com.wherever.mobile.feature.groups.domain.VotesRepository
import com.wherever.mobile.feature.plans.domain.Alternative
import com.wherever.mobile.feature.plans.domain.Plan
import com.wherever.mobile.feature.plans.domain.PlanStop
import com.wherever.mobile.feature.plans.domain.PlansRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Cuándo cierra la votación: dentro del rango de la API (5 min a 7 días). */
enum class VoteDeadline(val duration: Duration) {
    MINUTES_30(Duration.ofMinutes(HALF_HOUR_MINUTES)),
    HOURS_2(Duration.ofHours(2)),
    DAY_1(Duration.ofDays(1)),
    DAYS_3(Duration.ofDays(THREE_DAYS))
}

private const val HALF_HOUR_MINUTES = 30L
private const val THREE_DAYS = 3L

/** Propuestas por votación además del lugar actual de la parada (1 o 2). */
const val VOTE_MAX_PROPOSALS = VOTE_MAX_OPTIONS - 1

data class CreateVoteUiState(
    val loading: Boolean = true,
    val loadError: UiText? = null,
    val plan: Plan? = null,
    /** La API solo deja proponer al organizador (403); la pantalla lo dice en vez de dejar intentarlo. */
    val notOrganizer: Boolean = false,
    val stopId: String? = null,
    val alternatives: List<Alternative> = emptyList(),
    val loadingAlternatives: Boolean = false,
    val alternativesError: UiText? = null,
    /** Propuestas elegidas, en el orden en que se tocaron. */
    val picked: List<String> = emptyList(),
    val deadline: VoteDeadline = VoteDeadline.HOURS_2,
    val sending: Boolean = false,
    val error: UiText? = null
) {
    val stops: List<PlanStop> get() = plan?.stops.orEmpty().sortedBy { it.arrives }

    val stop: PlanStop? get() = stops.firstOrNull { it.id == stopId }

    val canSend: Boolean get() = stop != null && picked.isNotEmpty() && !sending
}

/**
 * «Proponer votación» (specs/nv-76): el organizador elige una parada, 1 o 2 lugares además del actual y
 * cuándo cierra. El lugar actual va primero: en empate gana la primera opción y la parada se queda igual.
 */
@HiltViewModel
class CreateVoteViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val groups: GroupsRepository,
    private val plans: PlansRepository,
    private val votes: VotesRepository,
    private val clock: Clock
) : ViewModel() {
    private val groupId: String = checkNotNull(savedStateHandle["id"])
    private val mutableState = MutableStateFlow(CreateVoteUiState())
    val state: StateFlow<CreateVoteUiState> = mutableState.asStateFlow()

    private val createdChannel = Channel<Unit>(Channel.BUFFERED)

    /** La votación quedó abierta: la pantalla vuelve a 48_Votar. */
    val created = createdChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(loading = true, loadError = null) }
        viewModelScope.launch {
            val group = when (val result = groups.group(groupId)) {
                is Result.Success -> result.data
                is Result.Failure -> {
                    mutableState.update { it.copy(loading = false, loadError = result.error.toUiText()) }
                    return@launch
                }
            }
            if (!group.iAmOrganizer) {
                mutableState.update { it.copy(loading = false, notOrganizer = true) }
                return@launch
            }
            mutableState.update {
                when (val plan = plans.get(group.planId)) {
                    is Result.Success -> it.copy(loading = false, plan = plan.data)
                    is Result.Failure -> it.copy(loading = false, loadError = plan.error.toUiText())
                }
            }
        }
    }

    fun selectStop(stopId: String) {
        val plan = state.value.plan ?: return
        if (stopId == state.value.stopId && state.value.alternativesError == null) return
        mutableState.update {
            it.copy(
                stopId = stopId,
                picked = emptyList(),
                alternatives = emptyList(),
                loadingAlternatives = true,
                alternativesError = null,
                error = null
            )
        }
        viewModelScope.launch {
            val result = plans.alternatives(plan, stopId, null)
            mutableState.update {
                if (it.stopId != stopId) return@update it
                when (result) {
                    is Result.Success -> it.copy(loadingAlternatives = false, alternatives = result.data)
                    is Result.Failure -> it.copy(
                        loadingAlternatives = false,
                        alternativesError = result.error.toUiText()
                    )
                }
            }
        }
    }

    /** Marca o desmarca una propuesta; con 2 marcadas, la tercera no entra. */
    fun toggle(placeId: String) = mutableState.update {
        when {
            placeId in it.picked -> it.copy(picked = it.picked - placeId)
            it.picked.size >= VOTE_MAX_PROPOSALS -> it
            else -> it.copy(picked = it.picked + placeId)
        }
    }

    fun selectDeadline(deadline: VoteDeadline) = mutableState.update { it.copy(deadline = deadline) }

    fun send() {
        val current = state.value
        val stop = current.stop
        if (!current.canSend || stop == null) return
        val closesAt = Instant.now(clock).plus(current.deadline.duration).truncatedTo(ChronoUnit.SECONDS)
        val vote = NewVote(stop.id, listOf(stop.placeId) + current.picked, closesAt.toString())
        mutableState.update { it.copy(sending = true, error = null) }
        viewModelScope.launch {
            when (val result = votes.propose(groupId, vote)) {
                is Result.Success -> {
                    mutableState.update { it.copy(sending = false) }
                    createdChannel.send(Unit)
                }
                is Result.Failure -> mutableState.update { it.copy(sending = false, error = errorText(result.error)) }
            }
        }
    }

    private fun errorText(error: AppError): UiText = when (error) {
        is AppError.Conflict -> UiText.Res(R.string.vote_create_conflict)
        is AppError.Forbidden -> UiText.Res(R.string.vote_create_not_organizer)
        is AppError.Validation -> error.fieldErrors().values.firstOrNull() ?: error.toUiText()
        else -> error.toUiText()
    }
}

data class CreateVoteActions(
    val onBack: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onStop: (String) -> Unit = {},
    val onToggle: (String) -> Unit = {},
    val onDeadline: (VoteDeadline) -> Unit = {},
    val onSend: () -> Unit = {}
)
