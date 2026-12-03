package com.wherever.mobile.feature.groups.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.friends.domain.FriendsRepository
import com.wherever.mobile.feature.friends.domain.FriendshipList
import com.wherever.mobile.feature.friends.domain.Person
import com.wherever.mobile.feature.groups.domain.Group
import com.wherever.mobile.feature.groups.domain.GroupMembersRepository
import com.wherever.mobile.feature.groups.domain.GroupsRepository
import com.wherever.mobile.feature.groups.domain.MemberStatus
import com.wherever.mobile.feature.plans.domain.PlanSummary
import com.wherever.mobile.feature.plans.domain.PlansRepository
import com.wherever.mobile.feature.plans.domain.PlansTab
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Un grupo tiene hasta 12 lugares: el organizador y 11 amigos (backend nv-37). */
const val MAX_INVITEES = 11

data class CreateGroupUiState(
    val loading: Boolean = true,
    val loadError: UiText? = null,
    /** «Nuevo grupo» de 44_MisGrupos: primero se elige el plan (un grupo nace de un plan). */
    val pickingPlan: Boolean = false,
    /** Mis planes próximos para elegir (solo con [pickingPlan]). */
    val plans: List<PlanSummary> = emptyList(),
    /** Se llegó eligiendo el plan: atrás vuelve a la lista de planes. */
    val canChangePlan: Boolean = false,
    /** `true` = invitar a un grupo que ya existe; `false` = crear el grupo del plan. */
    val inviting: Boolean = false,
    /** «Invitar amigos» de 39_Plan: se invita al plan, sin nombre de grupo (el grupo se arma por detrás). */
    val planInvite: Boolean = false,
    /** El plan ya tiene grupo y lo organiza otra persona: solo ella invita (la API deja un grupo por plan). */
    val groupOfOther: String? = null,
    /** El plan es de otra persona y aún no tiene grupo: solo quien lo armó puede crearlo. */
    val notPlanOwner: Boolean = false,
    val planName: String? = null,
    val name: String = "",
    val query: String = "",
    val friends: List<Person> = emptyList(),
    /** Quienes ya están en el grupo (al invitar): no se pueden volver a elegir. */
    val alreadyIn: Set<String> = emptySet(),
    val selected: Set<String> = emptySet(),
    val saving: Boolean = false,
    val error: UiText? = null
) {
    /** Lugares que quedan para invitar. */
    val seatsLeft: Int
        get() = (MAX_INVITEES - alreadyIn.size).coerceAtLeast(0)

    val visibleFriends: List<Person>
        get() {
            val q = query.trim()
            return friends.filter {
                q.isEmpty() ||
                    it.name.contains(q, ignoreCase = true) ||
                    it.username?.contains(q, ignoreCase = true) == true
            }
        }

    /** Hay amigos para elegir: ni eligiendo plan ni en un plan donde no puedo invitar. */
    val showsPicker: Boolean
        get() = !pickingPlan && groupOfOther == null && !notPlanOwner

    val canSubmit: Boolean
        get() = showsPicker &&
            !saving &&
            !loading &&
            selected.isNotEmpty() &&
            selected.size <= seatsLeft &&
            name.trim().length <= MAX_GROUP_NAME

    fun canPick(id: String): Boolean = id !in alreadyIn && (id in selected || selected.size < seatsLeft)
}

sealed interface CreateGroupEvent {
    data class Done(val groupId: String) : CreateGroupEvent

    /** «Invitar amigos» de 39_Plan sin amigos: se va directo a Agregar amigos. */
    data object NoFriends : CreateGroupEvent
}

/**
 * 43_CrearGrupo (specs/nv-25, D-25g): el grupo nace de un plan; también invita a más amigos a un grupo existente.
 * Sin plan («Nuevo grupo» de 44_MisGrupos) primero se elige uno. Si el plan ya tiene grupo se invita a ese
 * mismo grupo, porque la API deja uno por plan (409).
 */
@HiltViewModel
class CreateGroupViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val groups: GroupsRepository,
    private val members: GroupMembersRepository,
    private val friendsRepository: FriendsRepository,
    private val plans: PlansRepository
) : ViewModel() {
    private var planId: String = savedStateHandle.get<String>("planId").orEmpty()
    private var groupId: String = savedStateHandle.get<String>("groupId").orEmpty()
    private val fromPlan: Boolean = savedStateHandle.get<Boolean>("fromPlan") == true
    private val mutableState = MutableStateFlow(
        CreateGroupUiState(pickingPlan = planId.isEmpty(), inviting = groupId.isNotEmpty(), planInvite = fromPlan)
    )
    val state: StateFlow<CreateGroupUiState> = mutableState.asStateFlow()
    private val eventChannel = Channel<CreateGroupEvent>(Channel.BUFFERED)
    val events: Flow<CreateGroupEvent> = eventChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        if (planId.isEmpty()) loadPlans() else loadForm()
    }

    /** Elige el plan del grupo nuevo y sigue con los amigos. */
    fun pickPlan(id: String) {
        planId = id
        groupId = ""
        mutableState.update { CreateGroupUiState(canChangePlan = true, plans = it.plans) }
        loadForm()
    }

    /** Atrás desde los amigos cuando el plan se eligió aquí: vuelve a la lista de planes. */
    fun changePlan() {
        planId = ""
        groupId = ""
        mutableState.update { CreateGroupUiState(pickingPlan = true, plans = it.plans) }
        loadPlans()
    }

    private fun loadPlans() {
        mutableState.update { it.copy(loading = true, loadError = null, pickingPlan = true) }
        viewModelScope.launch {
            val result = plans.list(PlansTab.UPCOMING)
            mutableState.update {
                when (result) {
                    is Result.Success -> it.copy(loading = false, plans = result.data)
                    is Result.Failure -> it.copy(loading = false, loadError = result.error.toUiText())
                }
            }
        }
    }

    private fun loadForm() {
        mutableState.update { it.copy(loading = true, loadError = null) }
        viewModelScope.launch {
            val plan = async { (plans.get(planId) as? Result.Success)?.data }
            val existing =
                async { if (groupId.isEmpty()) (members.groupOfPlan(planId) as? Result.Success)?.data else null }
            val group = async { if (groupId.isEmpty()) null else (groups.group(groupId) as? Result.Success)?.data }
            val friends = friendsRepository.list(FriendshipList.FRIENDS)
            val found = existing.await()
            val loadedPlan = plan.await()
            if (found?.iAmOrganizer == true) groupId = found.id
            val access = PlanAccess(
                groupOfOther = found?.takeUnless { g -> g.iAmOrganizer }?.id,
                notPlanOwner = found == null && groupId.isEmpty() && loadedPlan?.isOwner == false
            )
            when (friends) {
                is Result.Success -> showFriends(
                    friends.data.items.filter { f -> f.accepted }.map { f -> f.person },
                    loadedPlan?.name,
                    access,
                    (found ?: group.await()).activeMembers()
                )
                is Result.Failure -> mutableState.update {
                    it.copy(loading = false, loadError = friends.error.toUiText())
                }
            }
        }
    }

    private suspend fun showFriends(
        friends: List<Person>,
        planName: String?,
        access: PlanAccess,
        alreadyIn: Set<String>
    ) {
        if (fromPlan && friends.isEmpty() && access.canInvite) eventChannel.send(CreateGroupEvent.NoFriends)
        mutableState.update {
            it.copy(
                loading = false,
                planName = planName,
                inviting = groupId.isNotEmpty(),
                groupOfOther = access.groupOfOther,
                notPlanOwner = access.notPlanOwner,
                friends = friends.sortedBy { p -> p.name.lowercase() },
                alreadyIn = alreadyIn
            )
        }
    }

    fun onName(value: String) = mutableState.update { it.copy(name = value.take(MAX_GROUP_NAME)) }

    fun onQuery(value: String) = mutableState.update { it.copy(query = value) }

    fun toggle(person: Person) {
        val current = state.value
        if (!current.canPick(person.id)) return
        mutableState.update {
            it.copy(selected = if (person.id in it.selected) it.selected - person.id else it.selected + person.id)
        }
    }

    fun submit() {
        val current = state.value
        if (!current.canSubmit) return
        mutableState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            val ids = current.selected.toList()
            val result = if (groupId.isNotEmpty()) members.invite(groupId, ids) else members.create(planId, ids)
            when (result) {
                is Result.Success -> {
                    val name = current.name.trim()
                    // El nombre es opcional: si falla, el grupo ya existe y se puede renombrar en 46_Grupo.
                    if (!current.inviting && !current.planInvite && name.isNotEmpty()) {
                        members.rename(result.data, name)
                    }
                    mutableState.update { it.copy(saving = false) }
                    eventChannel.send(CreateGroupEvent.Done(result.data.id))
                }
                is Result.Failure -> mutableState.update { it.copy(saving = false, error = result.error.toUiText()) }
            }
        }
    }
}

/** Si puedo invitar a este plan: su grupo lo organiza otra persona, o el plan es ajeno y aún no tiene grupo. */
private data class PlanAccess(val groupOfOther: String?, val notPlanOwner: Boolean) {
    val canInvite: Boolean get() = groupOfOther == null && !notPlanOwner
}

/** Quienes no declinaron: no se pueden volver a elegir. */
private fun Group?.activeMembers(): Set<String> = this?.members.orEmpty()
    .filter { it.status != MemberStatus.DECLINED }
    .map { it.userId }
    .toSet()

data class CreateGroupActions(
    val onBack: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onName: (String) -> Unit = {},
    val onQuery: (String) -> Unit = {},
    val onToggle: (Person) -> Unit = {},
    val onSubmit: () -> Unit = {},
    val onAddFriends: () -> Unit = {},
    val onPickPlan: (String) -> Unit = {},
    val onCreatePlan: () -> Unit = {},
    val onOpenGroup: (String) -> Unit = {}
)
