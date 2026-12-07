package com.wherever.mobile.feature.feed.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.feed.domain.FeedRepository
import com.wherever.mobile.feature.feed.domain.FriendPlanPost
import com.wherever.mobile.feature.feed.domain.Moment
import com.wherever.mobile.feature.friends.domain.FriendSuggestion
import com.wherever.mobile.feature.friends.domain.FriendsRepository
import com.wherever.mobile.feature.friends.domain.FriendshipList
import com.wherever.mobile.feature.friends.domain.Person
import com.wherever.mobile.feature.groups.domain.PendingVote
import com.wherever.mobile.feature.groups.domain.VotesRepository
import com.wherever.mobile.feature.places.domain.PlacesRepository
import com.wherever.mobile.feature.plans.domain.PlansRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Votación pendiente con los minutos que le quedan; nulos si la hora no se pudo leer. */
data class PendingVoteItem(val vote: PendingVote, val minutesLeft: Long?)

/** Un momento listo para pintar: con el nombre del amigo y del lugar ya resueltos. */
data class FeedItem(
    val moment: Moment,
    val authorName: String?,
    val authorPhoto: String?,
    val placeName: String?,
    val time: UiText?
)

data class FriendsFeedUiState(
    val loading: Boolean = true,
    val items: List<FeedItem> = emptyList(),
    val nextCursor: String? = null,
    val loadingMore: Boolean = false,
    val error: UiText? = null,
    val suggestions: List<FriendSuggestion> = emptyList(),
    val sent: Set<String> = emptySet(),
    val sending: Set<String> = emptySet(),
    /** Planes de amistades (`GET /planes/amigos`), con el nombre de cada parada ya resuelto. */
    val plans: List<FriendPlanPost> = emptyList(),
    /** Siguiente página de `GET /planes/amigos` (specs/nv-74); nula, ya no hay más. */
    val plansCursor: String? = null,
    val loadingMorePlans: Boolean = false,
    /** Plan que se está copiando con «Hacer mi versión». */
    val copying: String? = null,
    /** «Falta tu voto» (`GET /votaciones/pendientes`, specs/nv-76): votaciones abiertas sin mi voto. */
    val pendingVotes: List<PendingVoteItem> = emptyList()
) {
    val empty: Boolean
        get() = !loading && error == null && items.isEmpty() && plans.isEmpty() && pendingVotes.isEmpty()
}

/**
 * Pestaña Amigos de Inicio (11_InicioAmigos y 12_InicioMas, specs/nv-17). El feed no trae el nombre del autor
 * ni el del lugar: se cruzan con la lista de amigos y con la ficha de cada lugar (una vez por lugar).
 */
@HiltViewModel
class FriendsFeedViewModel @Inject constructor(
    private val feed: FeedRepository,
    private val friends: FriendsRepository,
    private val places: PlacesRepository,
    private val plansRepository: PlansRepository,
    private val votes: VotesRepository,
    private val clock: Clock
) : ViewModel() {
    private val mutableState = MutableStateFlow(FriendsFeedUiState())
    val state: StateFlow<FriendsFeedUiState> = mutableState.asStateFlow()

    private val copiedChannel = Channel<String>(Channel.BUFFERED)

    /** Id de la copia propia que dejó «Hacer mi versión», para abrirla. */
    val copied = copiedChannel.receiveAsFlow()

    private var started = false
    private val people = mutableMapOf<String, Person>()
    private val placeNames = mutableMapOf<String, String>()

    /** Se llama al mostrar la pestaña: la primera vez carga; después no repite. */
    fun onShown() {
        if (started) return
        started = true
        refresh()
    }

    /**
     * Al volver a Inicio (p. ej. de 29_PlanAmigo tras «Me apunto»): relee solo los planes para que la
     * publicación pase a «Ya te apuntaste» y cuente a quien se sumó. Antes de mostrarse no hace nada.
     */
    fun onResume() {
        if (!started || state.value.loading) return
        viewModelScope.launch {
            launch { loadPlans() }
            loadPendingVotes()
        }
    }

    fun refresh() {
        mutableState.update { it.copy(loading = it.items.isEmpty(), error = null) }
        viewModelScope.launch {
            val (page, _) = coroutineScope {
                val page = async { feed.feed(null) }
                val people = async { loadFriends() }
                val suggestions = async { loadSuggestions() }
                val plans = async { loadPlans() }
                val pending = async { loadPendingVotes() }
                Pair(page.await(), listOf(people, suggestions, plans, pending).awaitAll())
            }
            when (page) {
                is Result.Success -> {
                    val items = enrich(page.data.items)
                    mutableState.update {
                        it.copy(loading = false, items = items, nextCursor = page.data.nextCursor, error = null)
                    }
                }
                is Result.Failure -> mutableState.update { it.copy(loading = false, error = page.error.toUiText()) }
            }
        }
    }

    fun loadMore() {
        val current = state.value
        val cursor = current.nextCursor ?: return
        if (current.loadingMore) return
        mutableState.update { it.copy(loadingMore = true) }
        viewModelScope.launch {
            when (val page = feed.feed(cursor)) {
                is Result.Success -> {
                    val items = enrich(page.data.items)
                    mutableState.update {
                        it.copy(loadingMore = false, items = it.items + items, nextCursor = page.data.nextCursor)
                    }
                }
                is Result.Failure -> mutableState.update { it.copy(loadingMore = false, error = page.error.toUiText()) }
            }
        }
    }

    /** 12_InicioMas · solicitud enviada: Agregar pasa a Pendiente. */
    fun request(person: Person) {
        if (person.id in state.value.sending || person.id in state.value.sent) return
        mutableState.update { it.copy(sending = it.sending + person.id) }
        viewModelScope.launch {
            val result = friends.request(person.id)
            mutableState.update {
                when (result) {
                    is Result.Success -> it.copy(sending = it.sending - person.id, sent = it.sent + person.id)
                    is Result.Failure -> it.copy(sending = it.sending - person.id, error = result.error.toUiText())
                }
            }
        }
    }

    /**
     * 11_InicioAmigos · «Hacer mi versión»: copia el plan para mañana (`POST /planes/{id}/clonar`, nv-84),
     * como 29_PlanAmigo; la fecha se cambia en la copia.
     */
    fun copy(planId: String) {
        if (state.value.copying != null) return
        mutableState.update { it.copy(copying = planId) }
        viewModelScope.launch {
            when (val result = plansRepository.clone(planId, LocalDate.now(clock).plusDays(1).toString())) {
                is Result.Success -> {
                    mutableState.update { it.copy(copying = null) }
                    copiedChannel.send(result.data.id)
                }
                is Result.Failure -> mutableState.update { it.copy(copying = null, error = result.error.toUiText()) }
            }
        }
    }

    /**
     * Al votar o al cerrarse una votación desaparece de la lista: se relee al volver. Si falla, se deja la
     * lista anterior: no tapa el feed (spec nv-76 §4).
     */
    private suspend fun loadPendingVotes() {
        val pending = (votes.pending() as? Result.Success)?.data ?: return
        val now = clock.instant()
        val items = pending.map { vote ->
            val closes = runCatching { Instant.parse(vote.closesAt) }.getOrNull()
            PendingVoteItem(vote, closes?.let { Duration.between(now, it).toMinutes().coerceAtLeast(1) })
        }
        mutableState.update { it.copy(pendingVotes = items) }
    }

    /** Sin planes no se muestra la sección: su error no tapa el feed de momentos. */
    private suspend fun loadPlans() {
        val page = (feed.friendPlans() as? Result.Success)?.data ?: return
        val plans = named(page.items)
        mutableState.update { it.copy(plans = plans, plansCursor = page.nextCursor) }
    }

    /** «Ver más planes»: la siguiente página de `GET /planes/amigos`, sin repetir planes. */
    fun loadMorePlans() {
        val current = state.value
        val cursor = current.plansCursor ?: return
        if (current.loadingMorePlans) return
        mutableState.update { it.copy(loadingMorePlans = true) }
        viewModelScope.launch {
            when (val page = feed.friendPlans(cursor)) {
                is Result.Success -> {
                    val plans = named(page.data.items)
                    mutableState.update {
                        it.copy(
                            loadingMorePlans = false,
                            plans = (it.plans + plans).distinctBy(FriendPlanPost::id),
                            plansCursor = page.data.nextCursor
                        )
                    }
                }
                is Result.Failure -> mutableState.update {
                    it.copy(loadingMorePlans = false, error = page.error.toUiText())
                }
            }
        }
    }

    /** Pone el nombre a las paradas que llegan sin él. */
    private suspend fun named(items: List<FriendPlanPost>): List<FriendPlanPost> {
        resolvePlaces(items.flatMap { it.stops }.filter { it.placeName == null }.mapNotNull { it.placeId })
        return items.map { plan ->
            plan.copy(stops = plan.stops.map { it.copy(placeName = it.placeName ?: it.placeId?.let(placeNames::get)) })
        }
    }

    /** Nombre de cada lugar, una vez por lugar (el feed y `planes/amigos` pueden traerlo vacío). */
    private suspend fun resolvePlaces(ids: List<String>) {
        val missing = ids.distinct().filterNot { it in placeNames }
        coroutineScope {
            missing.map { id ->
                async { (places.detail(id) as? Result.Success)?.data?.name?.let { placeNames[id] = it } }
            }.awaitAll()
        }
    }

    private suspend fun loadFriends() {
        (friends.list(FriendshipList.FRIENDS) as? Result.Success)?.data?.items?.forEach {
            people[it.person.id] =
                it.person
        }
    }

    private suspend fun loadSuggestions() {
        (friends.suggestions() as? Result.Success)?.let { result ->
            mutableState.update { it.copy(suggestions = result.data) }
        }
    }

    private suspend fun enrich(moments: List<Moment>): List<FeedItem> {
        resolvePlaces(moments.mapNotNull { it.placeId })
        val now = clock.instant()
        return moments.map { moment ->
            val person = people[moment.author.id]
            FeedItem(
                moment = moment,
                authorName = person?.name,
                authorPhoto = moment.author.photoUrl ?: person?.photoUrl,
                placeName = moment.placeId?.let(placeNames::get),
                time = relativeTime(moment.createdAt, now)
            )
        }
    }
}

/** Acciones de la pestaña Amigos; la navegación la resuelve quien la muestra. */
data class FriendsFeedActions(
    val onMoment: (String) -> Unit,
    val onPlace: (String) -> Unit,
    val onPlan: (String) -> Unit,
    /** 14_MeApunto desde la publicación: abre 29_PlanAmigo con la hoja abierta. */
    val onJoinPlan: (String) -> Unit,
    val onCopyPlan: (String) -> Unit,
    val onPerson: (String) -> Unit,
    val onAddFriends: () -> Unit,
    val onRequest: (Person) -> Unit,
    val onRetry: () -> Unit,
    val onLoadMore: () -> Unit,
    /** «Ver más planes» (specs/nv-74). */
    val onMorePlans: () -> Unit = {},
    /** «Falta tu voto»: abre 48_Votar del grupo (specs/nv-76). */
    val onVote: (String) -> Unit = {}
)
