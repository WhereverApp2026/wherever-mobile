package com.wherever.mobile.feature.friends.ui

import androidx.lifecycle.SavedStateHandle
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.PageResult
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.feed.domain.Moment
import com.wherever.mobile.feature.feed.domain.MomentAuthor
import com.wherever.mobile.feature.friends.domain.PersonBadge
import com.wherever.mobile.feature.friends.domain.PersonCounters
import com.wherever.mobile.feature.friends.domain.PersonPlan
import com.wherever.mobile.feature.friends.domain.PersonProfileRepository
import com.wherever.mobile.feature.friends.domain.PersonReview
import com.wherever.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** nv-77 (Unit): pestañas e insignias de 26_PerfilAmigo. */
class PersonTabsViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakePersonProfile()
    private val visible = PersonCounters(plans = 3, friends = 5, reviews = 2)

    private fun TestScope.vm(counters: PersonCounters = visible): PersonTabsViewModel {
        val vm = PersonTabsViewModel(SavedStateHandle(mapOf("id" to "u2")), repository)
        vm.start(counters)
        advanceUntilIdle()
        return vm
    }

    @Test
    fun `no pide nada antes del perfil y luego carga solo la pestana abierta`() = runTest(mainDispatcher.dispatcher) {
        val vm = PersonTabsViewModel(SavedStateHandle(mapOf("id" to "u2")), repository)
        vm.select(PersonTab.PLANS)
        advanceUntilIdle()
        assertTrue(repository.calls.isEmpty())

        vm.start(visible)
        advanceUntilIdle()
        assertEquals(listOf("plans:u2:null"), repository.calls)
        assertEquals(1, vm.state.value.plans.items.size)
    }

    @Test
    fun `cada pestana se pide una vez y ver mas sigue el cursor`() = runTest(mainDispatcher.dispatcher) {
        val vm = vm()
        vm.select(PersonTab.REVIEWS)
        vm.select(PersonTab.MOMENTS)
        advanceUntilIdle()
        assertEquals(listOf("moments:u2:null", "reviews:u2:null"), repository.calls)

        vm.loadMore()
        advanceUntilIdle()
        assertEquals("moments:u2:c2", repository.calls.last())
        assertEquals(2, vm.state.value.moments.items.size)
        assertEquals(null, vm.state.value.moments.cursor)

        vm.loadMore()
        advanceUntilIdle()
        assertEquals(3, repository.calls.size)
    }

    @Test
    fun `perfil privado no pide ninguna lista`() = runTest(mainDispatcher.dispatcher) {
        val vm = vm(PersonCounters(null, null, null))
        PersonTab.entries.forEach {
            vm.select(it)
            assertTrue(vm.state.value.isPrivate(it))
        }
        vm.retry()
        advanceUntilIdle()

        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun `sin compartir planes solo esa pestana queda privada`() = runTest(mainDispatcher.dispatcher) {
        val vm = vm(visible.copy(plans = null))
        vm.select(PersonTab.PLANS)
        vm.select(PersonTab.REVIEWS)
        advanceUntilIdle()

        assertTrue(vm.state.value.isPrivate(PersonTab.PLANS))
        assertFalse(vm.state.value.isPrivate(PersonTab.MOMENTS))
        assertEquals(listOf("moments:u2:null", "reviews:u2:null"), repository.calls)
    }

    @Test
    fun `error de la pestana y reintentar`() = runTest(mainDispatcher.dispatcher) {
        repository.fail = true
        val vm = vm()
        assertNotNull(vm.state.value.moments.error)
        assertFalse(vm.state.value.moments.loaded)

        repository.fail = false
        vm.retry()
        advanceUntilIdle()
        assertTrue(vm.state.value.moments.loaded)
    }

    @Test
    fun `al volverse amigos se empieza de cero con lo que ahora se ve`() = runTest(mainDispatcher.dispatcher) {
        val vm = vm(PersonCounters(null, null, null))
        vm.start(visible)
        advanceUntilIdle()

        assertEquals(listOf("moments:u2:null"), repository.calls)
        vm.start(visible)
        advanceUntilIdle()
        assertEquals(1, repository.calls.size)
    }

    @Test
    fun `insignias se piden al abrir la hoja una sola vez`() = runTest(mainDispatcher.dispatcher) {
        val vm = vm()
        vm.openBadges()
        advanceUntilIdle()
        vm.closeBadges()
        vm.openBadges()
        advanceUntilIdle()

        assertEquals(1, repository.calls.count { it.startsWith("badges") })
        assertTrue(vm.state.value.badgesOpen)
        assertEquals(listOf("Reseñista"), vm.state.value.badges?.map { it.name })
    }

    private class FakePersonProfile : PersonProfileRepository {
        val calls = mutableListOf<String>()
        var fail = false

        private fun <T> page(items: List<T>, next: String?): Result<PageResult<T>> =
            if (fail) Result.Failure(AppError.Network) else Result.Success(PageResult(items, next))

        override suspend fun moments(personId: String, cursor: String?): Result<PageResult<Moment>> {
            calls += "moments:$personId:$cursor"
            val id = cursor ?: "c1"
            return page(
                listOf(Moment("m$id", MomentAuthor("u2", "qa_b", null), null, "t", null, null, "", false)),
                if (cursor == null) "c2" else null
            )
        }

        override suspend fun plans(personId: String, cursor: String?): Result<PageResult<PersonPlan>> {
            calls += "plans:$personId:$cursor"
            return page(listOf(PersonPlan("p1", "Domingo", 3, 320, 0, emptyList())), null)
        }

        override suspend fun reviews(personId: String, cursor: String?): Result<PageResult<PersonReview>> {
            calls += "reviews:$personId:$cursor"
            return page(listOf(PersonReview("r1", "n1", "Café", 5, null, "", null)), null)
        }

        override suspend fun badges(personId: String): Result<List<PersonBadge>> {
            calls += "badges:$personId"
            return Result.Success(listOf(PersonBadge("resenista", "Reseñista", "")))
        }
    }
}
