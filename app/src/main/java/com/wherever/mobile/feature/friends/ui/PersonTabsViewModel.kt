package com.wherever.mobile.feature.friends.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wherever.mobile.core.common.PageResult
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.toUiText
import com.wherever.mobile.feature.feed.domain.Moment
import com.wherever.mobile.feature.friends.domain.PersonBadge
import com.wherever.mobile.feature.friends.domain.PersonCounters
import com.wherever.mobile.feature.friends.domain.PersonPlan
import com.wherever.mobile.feature.friends.domain.PersonProfileRepository
import com.wherever.mobile.feature.friends.domain.PersonReview
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Pestañas de 26_PerfilAmigo (specs/nv-77). */
enum class PersonTab { MOMENTS, PLANS, REVIEWS }

/** Una pestaña paginada: se pide la primera vez que se abre y «Ver más» sigue el cursor. */
data class TabPage<T>(
    val items: List<T> = emptyList(),
    val cursor: String? = null,
    val loaded: Boolean = false,
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: UiText? = null
)

data class PersonTabsUiState(
    val started: Boolean = false,
    val counters: PersonCounters = PersonCounters(null, null, null),
    val tab: PersonTab = PersonTab.MOMENTS,
    val moments: TabPage<Moment> = TabPage(),
    val plans: TabPage<PersonPlan> = TabPage(),
    val reviews: TabPage<PersonReview> = TabPage(),
    /** Hoja con todas las insignias ganadas. */
    val badgesOpen: Boolean = false,
    val badges: List<PersonBadge>? = null,
    val badgesLoading: Boolean = false,
    val badgesError: UiText? = null
) {
    /**
     * Su privacidad no deja ver la pestaña: con `actividad` cerrada a quien mira no se ve ninguna; con
     * `compartir_planes` o `compartir_resenas` apagado la API manda ese contador en nulo.
     */
    fun isPrivate(tab: PersonTab): Boolean = counters.hidden ||
        when (tab) {
            PersonTab.MOMENTS -> false
            PersonTab.PLANS -> counters.plans == null
            PersonTab.REVIEWS -> counters.reviews == null
        }
}

@HiltViewModel
class PersonTabsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: PersonProfileRepository
) : ViewModel() {
    private val personId: String = checkNotNull(savedStateHandle["id"])
    private val mutableState = MutableStateFlow(PersonTabsUiState())
    val state: StateFlow<PersonTabsUiState> = mutableState.asStateFlow()

    /** Se llama con el perfil ya cargado: privado = no se pide ninguna lista (spec nv-77). */
    fun start(counters: PersonCounters) {
        val current = state.value
        if (current.started && current.counters == counters) return
        // Si cambió (p. ej. al volverse amigos) se empieza de cero con lo que ahora se puede ver.
        mutableState.value = PersonTabsUiState(started = true, counters = counters, tab = current.tab)
        loadIfNeeded(current.tab)
    }

    fun select(tab: PersonTab) {
        mutableState.update { it.copy(tab = tab) }
        loadIfNeeded(tab)
    }

    fun retry() = load(state.value.tab, more = false)

    fun loadMore() = load(state.value.tab, more = true)

    fun openBadges() {
        mutableState.update { it.copy(badgesOpen = true) }
        if (state.value.badges == null && !state.value.badgesLoading) loadBadges()
    }

    fun closeBadges() = mutableState.update { it.copy(badgesOpen = false) }

    fun loadBadges() {
        mutableState.update { it.copy(badgesLoading = true, badgesError = null) }
        viewModelScope.launch {
            val result = repository.badges(personId)
            mutableState.update {
                when (result) {
                    is Result.Success -> it.copy(badgesLoading = false, badges = result.data)
                    is Result.Failure -> it.copy(badgesLoading = false, badgesError = result.error.toUiText())
                }
            }
        }
    }

    private fun loadIfNeeded(tab: PersonTab) {
        val current = state.value
        val loaded = when (tab) {
            PersonTab.MOMENTS -> current.moments.loaded || current.moments.loading
            PersonTab.PLANS -> current.plans.loaded || current.plans.loading
            PersonTab.REVIEWS -> current.reviews.loaded || current.reviews.loading
        }
        if (!loaded) load(tab, more = false)
    }

    private fun load(tab: PersonTab, more: Boolean) {
        if (!state.value.started || state.value.isPrivate(tab)) return
        when (tab) {
            PersonTab.MOMENTS -> page(more, { it.moments }, { s, p -> s.copy(moments = p) }) {
                repository.moments(personId, it)
            }
            PersonTab.PLANS -> page(more, { it.plans }, { s, p -> s.copy(plans = p) }) {
                repository.plans(personId, it)
            }
            PersonTab.REVIEWS -> page(more, { it.reviews }, { s, p -> s.copy(reviews = p) }) {
                repository.reviews(personId, it)
            }
        }
    }

    private fun <T> page(
        more: Boolean,
        get: (PersonTabsUiState) -> TabPage<T>,
        set: (PersonTabsUiState, TabPage<T>) -> PersonTabsUiState,
        call: suspend (String?) -> Result<PageResult<T>>
    ) {
        val current = get(state.value)
        if (current.loading || current.loadingMore) return
        val cursor = if (more) current.cursor ?: return else null
        mutableState.update { set(it, get(it).copy(loading = !more, loadingMore = more, error = null)) }
        viewModelScope.launch {
            val result = call(cursor)
            mutableState.update { state ->
                val tab = get(state)
                set(
                    state,
                    when (result) {
                        is Result.Success -> tab.copy(
                            items = if (more) tab.items + result.data.items else result.data.items,
                            cursor = result.data.nextCursor,
                            loaded = true,
                            loading = false,
                            loadingMore = false
                        )
                        is Result.Failure -> tab.copy(
                            loading = false,
                            loadingMore = false,
                            error = result.error.toUiText()
                        )
                    }
                )
            }
        }
    }
}

/** Eventos de las pestañas e insignias de 26_PerfilAmigo. */
data class PersonTabsActions(
    val onTab: (PersonTab) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onMore: () -> Unit = {},
    val onMoment: (String) -> Unit = {},
    val onPlan: (String) -> Unit = {},
    val onPlace: (String) -> Unit = {},
    val onBadges: () -> Unit = {}
)
