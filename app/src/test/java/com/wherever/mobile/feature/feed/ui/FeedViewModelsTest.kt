package com.wherever.mobile.feature.feed.ui

import androidx.lifecycle.SavedStateHandle
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.FieldError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.fieldErrors
import com.wherever.mobile.feature.feed.domain.FriendPlanPage
import com.wherever.mobile.feature.feed.domain.Moment
import com.wherever.mobile.feature.feed.domain.MomentAuthor
import com.wherever.mobile.feature.feed.domain.MomentPage
import com.wherever.mobile.feature.feed.domain.ReactionPerson
import com.wherever.mobile.feature.feed.domain.Reactions
import com.wherever.mobile.feature.friends.domain.FriendSuggestion
import com.wherever.mobile.feature.friends.domain.Friendship
import com.wherever.mobile.feature.friends.domain.FriendshipList
import com.wherever.mobile.feature.friends.domain.FriendshipPage
import com.wherever.mobile.feature.friends.domain.Person
import com.wherever.mobile.feature.friends.domain.PersonDetail
import com.wherever.mobile.feature.friends.domain.Relation
import com.wherever.mobile.feature.groups.domain.PendingVote
import com.wherever.mobile.testing.FakeFeedRepository
import com.wherever.mobile.testing.FakeFriendsRepository
import com.wherever.mobile.testing.FakeGroupsRepository
import com.wherever.mobile.testing.FakeMomentSocial
import com.wherever.mobile.testing.FakePlacesRepository
import com.wherever.mobile.testing.FakePlansRepository
import com.wherever.mobile.testing.MainDispatcherRule
import com.wherever.mobile.testing.sampleFriendPlan
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private fun moment(id: String, author: String = "u1", place: String? = "p1", plan: String? = null) = Moment(
    id = id,
    author = MomentAuthor(author, "user_$author", null),
    imageUrl = "https://img/$id.jpg",
    text = "Texto $id",
    placeId = place,
    planId = plan,
    createdAt = "2026-11-20T10:00:00Z",
    own = false
)

private val NOW: Clock = Clock.fixed(Instant.parse("2026-11-20T12:00:00Z"), ZoneOffset.UTC)

/** Pestaña Amigos, 17_PostDetalle y 29_PlanAmigo (specs/nv-17) con repositorios falsos. */
@OptIn(ExperimentalCoroutinesApi::class)
class FeedViewModelsTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    private val feed = FakeFeedRepository()
    private val friends = FakeFriendsRepository()
    private val places = FakePlacesRepository()
    private val plans = FakePlansRepository()
    private val social = FakeMomentSocial()

    private val votes = FakeGroupsRepository()

    private fun feedViewModel() = FriendsFeedViewModel(feed, friends, places, plans, votes, NOW)

    @Test
    fun `falta tu voto se carga con el feed, cuenta los minutos y se relee al volver`() = runTest(mainRule.dispatcher) {
        votes.pendingResult = Result.Success(
            listOf(PendingVote("v1", "g1", "Cumple de Ana", "2026-11-20T13:30:00Z"), PendingVote("v2", "g2", "", "x"))
        )
        val vm = feedViewModel()
        vm.onShown()
        advanceUntilIdle()

        assertEquals(listOf(90L, null), vm.state.value.pendingVotes.map { it.minutesLeft })
        assertEquals("g1", vm.state.value.pendingVotes.first().vote.groupId)

        votes.pendingResult = Result.Success(emptyList())
        vm.onResume()
        advanceUntilIdle()
        assertTrue(vm.state.value.pendingVotes.isEmpty())
        assertEquals(2, votes.calls.count { it == "pending" })
    }

    @Test
    fun `si falla falta tu voto el feed sigue y no queda vacio con votos pendientes`() = runTest(mainRule.dispatcher) {
        votes.pendingResult = Result.Success(listOf(PendingVote("v1", "g1", "Cumple", "2026-11-20T13:30:00Z")))
        val vm = feedViewModel()
        vm.onShown()
        advanceUntilIdle()
        assertFalse(vm.state.value.empty)

        votes.pendingResult = Result.Failure(AppError.Network)
        vm.onResume()
        advanceUntilIdle()
        assertEquals(1, vm.state.value.pendingVotes.size)
        assertNull(vm.state.value.error)
    }

    @Test
    fun `no carga hasta que se muestra la pestaña y luego solo una vez`() = runTest(mainRule.dispatcher) {
        val vm = feedViewModel()
        advanceUntilIdle()
        assertTrue(feed.calls.isEmpty())

        vm.onShown()
        vm.onShown()
        advanceUntilIdle()

        assertEquals(listOf("feed:null", "plans:null"), feed.calls)
    }

    @Test
    fun `resuelve el nombre del amigo y el del lugar una sola vez por lugar`() = runTest(mainRule.dispatcher) {
        feed.pages[null] = Result.Success(MomentPage(listOf(moment("m1"), moment("m2")), nextCursor = null))
        friends.lists[FriendshipList.FRIENDS] = Result.Success(
            FriendshipPage(listOf(Friendship("f1", Person("u1", "Mariana", "mariana", null), false, true)), 0)
        )
        val vm = feedViewModel()
        vm.onShown()
        advanceUntilIdle()

        val items = vm.state.value.items
        assertEquals(listOf("Mariana", "Mariana"), items.map { it.authorName })
        assertEquals("Café Andrade", items.first().placeName)
        assertEquals(listOf("p1"), places.detailCalls)
        assertEquals(UiText.Res(R.string.feed_time_hours, listOf(2L)), items.first().time)
        assertFalse(vm.state.value.loading)
    }

    @Test
    fun `sin momentos queda vacio y sin error`() = runTest(mainRule.dispatcher) {
        val vm = feedViewModel()
        vm.onShown()
        advanceUntilIdle()

        assertTrue(vm.state.value.empty)
        assertNull(vm.state.value.error)
    }

    @Test
    fun `sin red muestra el error y reintentar vuelve a pedir el feed`() = runTest(mainRule.dispatcher) {
        feed.pages[null] = Result.Failure(AppError.Network)
        val vm = feedViewModel()
        vm.onShown()
        advanceUntilIdle()
        assertEquals(UiText.Res(R.string.error_network), vm.state.value.error)
        assertFalse(vm.state.value.empty)

        feed.pages[null] = Result.Success(MomentPage(listOf(moment("m1")), null))
        vm.refresh()
        advanceUntilIdle()

        assertNull(vm.state.value.error)
        assertEquals(1, vm.state.value.items.size)
    }

    @Test
    fun `ver mas agrega la siguiente pagina`() = runTest(mainRule.dispatcher) {
        feed.pages[null] = Result.Success(MomentPage(listOf(moment("m1")), nextCursor = "c2"))
        feed.pages["c2"] = Result.Success(MomentPage(listOf(moment("m2", place = null)), nextCursor = null))
        val vm = feedViewModel()
        vm.onShown()
        advanceUntilIdle()

        vm.loadMore()
        advanceUntilIdle()

        assertEquals(listOf("m1", "m2"), vm.state.value.items.map { it.moment.id })
        assertNull(vm.state.value.nextCursor)
    }

    @Test
    fun `agregar una sugerencia pasa a pendiente y no se manda dos veces`() = runTest(mainRule.dispatcher) {
        val luis = Person("u9", "Luis", "luis", null)
        friends.suggestionsResult = Result.Success(listOf(FriendSuggestion(luis, 3)))
        val vm = feedViewModel()
        vm.onShown()
        advanceUntilIdle()
        assertEquals(1, vm.state.value.suggestions.size)

        vm.request(luis)
        vm.request(luis)
        advanceUntilIdle()

        assertEquals(1, friends.calls.count { it == "request:u9" })
        assertTrue("u9" in vm.state.value.sent)
    }

    @Test
    fun `publicacion borrada o sin permiso se marca como no disponible`() = runTest(mainRule.dispatcher) {
        val vm = MomentDetailViewModel(feed, friends, places, NOW, SavedStateHandle(mapOf("id" to "m1")))
        advanceUntilIdle()

        assertTrue(vm.state.value.gone)
        assertEquals(UiText.Res(R.string.feed_moment_gone), vm.state.value.error)
    }

    @Test
    fun `publicacion con autor y lugar resueltos`() = runTest(mainRule.dispatcher) {
        feed.momentResult = Result.Success(moment("m1", plan = "pl1"))
        friends.personResult = Result.Success(PersonDetail(Person("u1", "Mariana", "mariana", null), Relation.FRIEND))
        val vm = MomentDetailViewModel(feed, friends, places, NOW, SavedStateHandle(mapOf("id" to "m1")))
        advanceUntilIdle()

        val item = vm.state.value.item
        assertEquals("Mariana", item?.authorName)
        assertEquals("Café Andrade", item?.placeName)
        assertEquals("pl1", item?.moment?.planId)
    }

    @Test
    fun `los planes de amigos llegan con el nombre de cada parada`() = runTest(mainRule.dispatcher) {
        feed.plansResult = Result.Success(FriendPlanPage(listOf(sampleFriendPlan()), null))
        val vm = feedViewModel()
        vm.onShown()
        advanceUntilIdle()

        val plan = vm.state.value.plans.single()
        assertEquals(listOf("Café Andrade", "Jardín del Cerro"), plan.stops.map { it.placeName })
        assertEquals(listOf("p1"), places.detailCalls)
        assertFalse("con un plan ya no está vacío", vm.state.value.empty)
    }

    @Test
    fun `al volver a inicio relee los planes y ve que ya me apunte`() = runTest(mainRule.dispatcher) {
        feed.plansResult = Result.Success(FriendPlanPage(listOf(sampleFriendPlan()), null))
        val vm = feedViewModel()
        vm.onResume()
        advanceUntilIdle()
        assertTrue("sin mostrarse no carga", feed.calls.isEmpty())

        vm.onShown()
        advanceUntilIdle()
        feed.plansResult = Result.Success(FriendPlanPage(listOf(sampleFriendPlan(joined = true)), null))
        vm.onResume()
        advanceUntilIdle()

        assertTrue(vm.state.value.plans.single().joinedByMe)
        assertEquals(1, feed.calls.count { it == "feed:null" })
    }

    @Test
    fun `si fallan los planes el feed de momentos sigue sin error`() = runTest(mainRule.dispatcher) {
        feed.plansResult = Result.Failure(AppError.Network)
        feed.pages[null] = Result.Success(MomentPage(listOf(moment("m1")), null))
        val vm = feedViewModel()
        vm.onShown()
        advanceUntilIdle()

        assertTrue(vm.state.value.plans.isEmpty())
        assertEquals(1, vm.state.value.items.size)
        assertNull(vm.state.value.error)
    }

    @Test
    fun `hacer mi version desde la publicacion copia una vez y abre la copia`() = runTest(mainRule.dispatcher) {
        val vm = feedViewModel()
        vm.copy("pl1")
        vm.copy("pl1")
        assertEquals("pl1", vm.state.value.copying)
        advanceUntilIdle()

        assertEquals("2026-11-21", plans.clonedTo)
        assertEquals("plan2", vm.copied.first())
        assertNull(vm.state.value.copying)
    }

    private fun planViewModel(join: Boolean = false) =
        FriendPlanViewModel(plans, feed, social, NOW, SavedStateHandle(mapOf("id" to "pl1", "join" to join)))

    // --- nv-74: «Ya no voy», ver más planes ---

    private fun goingReactions() =
        Reactions(1, 0, 1, listOf(ReactionPerson("yo", "Prueba", null, null, "yo", 0, liked = false, going = true)))

    @Test
    fun `si ya voy el boton es ya no voy y la hoja no se abre`() = runTest(mainRule.dispatcher) {
        social.reactions = goingReactions()
        val vm = planViewModel(join = true)
        advanceUntilIdle()

        assertTrue(vm.state.value.joined)
        assertFalse(vm.state.value.confirmJoin)
        assertTrue("plan:reactions:todos" in social.calls)
    }

    @Test
    fun `ya no voy confirma y sale del plan`() = runTest(mainRule.dispatcher) {
        social.reactions = goingReactions()
        val vm = planViewModel()
        advanceUntilIdle()

        vm.askLeave()
        assertTrue(vm.state.value.confirmLeave)
        vm.leave()
        vm.leave()
        advanceUntilIdle()

        assertEquals(1, feed.calls.count { it == "leave:pl1" })
        assertFalse(vm.state.value.joined)
        assertFalse(vm.state.value.confirmLeave)
        assertEquals(UiText.Res(R.string.feed_left), vm.state.value.message)
    }

    @Test
    fun `quien organiza no puede salir y se le explica`() = runTest(mainRule.dispatcher) {
        social.reactions = goingReactions()
        feed.leaveResult = Result.Failure(AppError.Conflict())
        val vm = planViewModel()
        advanceUntilIdle()

        vm.askLeave()
        vm.leave()
        advanceUntilIdle()

        assertTrue(vm.state.value.joined)
        assertEquals(UiText.Res(R.string.feed_leave_owner), vm.state.value.message)
    }

    @Test
    fun `sin estar apuntado no se puede salir`() = runTest(mainRule.dispatcher) {
        val vm = planViewModel()
        advanceUntilIdle()

        vm.askLeave()
        vm.leave()
        advanceUntilIdle()

        assertFalse(vm.state.value.confirmLeave)
        assertFalse(feed.calls.any { it.startsWith("leave") })
    }

    @Test
    fun `ver mas planes trae la siguiente pagina sin repetir`() = runTest(mainRule.dispatcher) {
        feed.plansResult = Result.Success(FriendPlanPage(listOf(sampleFriendPlan("pl1")), "c2"))
        val vm = feedViewModel()
        vm.onShown()
        advanceUntilIdle()
        assertEquals("c2", vm.state.value.plansCursor)

        feed.plansResult =
            Result.Success(FriendPlanPage(listOf(sampleFriendPlan("pl1"), sampleFriendPlan("pl2")), null))
        vm.loadMorePlans()
        advanceUntilIdle()

        assertTrue("plans:c2" in feed.calls)
        assertEquals(listOf("pl1", "pl2"), vm.state.value.plans.map { it.id })
        assertNull(vm.state.value.plansCursor)
        assertEquals(listOf("Café Andrade", "Jardín del Cerro"), vm.state.value.plans.last().stops.map { it.placeName })
    }

    @Test
    fun `me apunto desde la publicacion abre la hoja al cargar y solo esa vez`() = runTest(mainRule.dispatcher) {
        val vm = planViewModel(join = true)
        advanceUntilIdle()
        assertTrue(vm.state.value.confirmJoin)

        vm.dismissJoin()
        vm.load()
        advanceUntilIdle()
        assertFalse(vm.state.value.confirmJoin)
    }

    @Test
    fun `me apunto confirma en la hoja y queda apuntado`() = runTest(mainRule.dispatcher) {
        val vm = planViewModel()
        advanceUntilIdle()
        vm.askJoin()
        assertTrue(vm.state.value.confirmJoin)

        vm.join()
        vm.join()
        advanceUntilIdle()

        assertEquals(1, feed.calls.count { it == "join:pl1" })
        assertTrue(vm.state.value.joined)
        assertFalse(vm.state.value.confirmJoin)
        assertEquals(UiText.Res(R.string.feed_joined), vm.state.value.message)
    }

    @Test
    fun `plan lleno explica el motivo`() = runTest(mainRule.dispatcher) {
        feed.joinResult = Result.Failure(AppError.Conflict())
        val vm = planViewModel()
        advanceUntilIdle()

        vm.join()
        advanceUntilIdle()

        assertFalse(vm.state.value.joined)
        assertEquals(UiText.Res(R.string.feed_plan_full), vm.state.value.message)
    }

    @Test
    fun `hacer mi version copia el plan para manana y abre la copia`() = runTest(mainRule.dispatcher) {
        val vm = planViewModel()
        advanceUntilIdle()

        vm.copy()
        advanceUntilIdle()

        assertEquals("2026-11-21", plans.clonedTo)
        assertEquals("plan2", vm.copied.first())
    }

    // --- nv-83: la autora edita el texto o borra su momento ---

    private fun mine() = moment("m1").copy(own = true, momentText = "Texto m1", version = 3)

    @Test
    fun `la autora edita el texto con la version del momento`() = runTest(mainRule.dispatcher) {
        feed.momentResult = Result.Success(mine())
        val vm = MomentDetailViewModel(feed, friends, places, NOW, SavedStateHandle(mapOf("id" to "m1")))
        advanceUntilIdle()

        vm.startEdit()
        assertEquals("Texto m1", vm.state.value.editText)
        vm.onEditText("Ya llegamos")
        vm.saveEdit()
        advanceUntilIdle()

        assertTrue("update:m1:v3:Ya llegamos" in feed.calls)
        assertNull(vm.state.value.editText)
        assertEquals("Ya llegamos", vm.state.value.item?.moment?.text)
        assertEquals(UiText.Res(R.string.moment_text_saved), vm.state.value.message)
    }

    @Test
    fun `un momento ajeno no se edita ni se borra`() = runTest(mainRule.dispatcher) {
        feed.momentResult = Result.Success(moment("m1"))
        val vm = MomentDetailViewModel(feed, friends, places, NOW, SavedStateHandle(mapOf("id" to "m1")))
        advanceUntilIdle()

        vm.startEdit()
        vm.askDelete()

        assertNull(vm.state.value.editText)
        assertFalse(vm.state.value.confirmDelete)
    }

    @Test
    fun `borrar pide confirmacion y cierra la pantalla`() = runTest(mainRule.dispatcher) {
        feed.momentResult = Result.Success(mine())
        val vm = MomentDetailViewModel(feed, friends, places, NOW, SavedStateHandle(mapOf("id" to "m1")))
        advanceUntilIdle()

        vm.askDelete()
        assertTrue(vm.state.value.confirmDelete)
        vm.delete()
        advanceUntilIdle()

        assertTrue("delete:m1:v3" in feed.calls)
        assertEquals(Unit, vm.deleted.first())
    }

    @Test
    fun `version vieja avisa y recarga el momento`() = runTest(mainRule.dispatcher) {
        feed.momentResult = Result.Success(mine())
        feed.updateResult = Result.Failure(AppError.Conflict())
        val vm = MomentDetailViewModel(feed, friends, places, NOW, SavedStateHandle(mapOf("id" to "m1")))
        advanceUntilIdle()

        vm.startEdit()
        vm.onEditText("Otro")
        vm.saveEdit()
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.moment_changed), vm.state.value.message)
        assertEquals(2, feed.calls.count { it == "moment:m1" })
    }

    @Test
    fun `texto rechazado por moderacion muestra el motivo en el dialogo abierto`() = runTest(mainRule.dispatcher) {
        val rejected = AppError.Validation(listOf(FieldError("texto", "el texto no cumple las normas de la comunidad")))
        feed.momentResult = Result.Success(mine())
        feed.updateResult = Result.Failure(rejected)
        val vm = MomentDetailViewModel(feed, friends, places, NOW, SavedStateHandle(mapOf("id" to "m1")))
        advanceUntilIdle()

        vm.startEdit()
        vm.onEditText("Otro")
        vm.saveEdit()
        advanceUntilIdle()

        assertEquals("Otro", vm.state.value.editText)
        assertEquals(rejected.fieldErrors()["texto"], vm.state.value.editError)
        assertNull(vm.state.value.message)
        assertFalse(vm.state.value.busy)

        vm.onEditText("Otro texto")
        assertNull(vm.state.value.editError)
    }
}
