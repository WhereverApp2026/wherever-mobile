package com.wherever.mobile.feature.feed.ui

import androidx.lifecycle.SavedStateHandle
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.feed.domain.ReactionPerson
import com.wherever.mobile.feature.feed.domain.ReactionTab
import com.wherever.mobile.feature.feed.domain.Reactions
import com.wherever.mobile.testing.FakeFriendsRepository
import com.wherever.mobile.testing.FakeMomentSocial
import com.wherever.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** nv-74 (Unit): lo social de un plan usa las rutas de `planes/{id}`. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlanSocialViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val social = FakeMomentSocial()
    private val friends = FakeFriendsRepository()

    private fun viewModel() = PlanSocialViewModel(SavedStateHandle(mapOf("id" to "pl1")), social, friends)

    @Test
    fun `al abrir lee comentarios y si di me gusta desde la pestana todos`() = runTest(mainDispatcher.dispatcher) {
        social.reactions =
            Reactions(2, 2, 1, listOf(ReactionPerson("yo", "Prueba", null, null, "yo", 0, liked = true, going = true)))
        val vm = viewModel()
        advanceUntilIdle()

        assertTrue("plan:comments:pl1" in social.calls)
        assertTrue("plan:reactions:todos" in social.calls)
        assertTrue(vm.state.value.liked)
        assertEquals(2, vm.state.value.likes)
        assertEquals(listOf("c1"), vm.state.value.comments.map { it.id })
    }

    @Test
    fun `me gusta y comentar van al plan`() = runTest(mainDispatcher.dispatcher) {
        social.reactions = Reactions(0, 0, 0, emptyList())
        val vm = viewModel()
        advanceUntilIdle()

        vm.toggleLike()
        vm.onDraft("Me late")
        vm.send()
        advanceUntilIdle()

        assertTrue("plan:like:true" in social.calls)
        assertTrue("plan:add:Me late:null" in social.calls)
        assertEquals(1, vm.state.value.commentsDelta)
    }

    @Test
    fun `si el me gusta falla se regresa y avisa`() = runTest(mainDispatcher.dispatcher) {
        social.reactions = Reactions(0, 0, 0, emptyList())
        social.likeResult = Result.Failure(AppError.NotFound())
        val vm = viewModel()
        advanceUntilIdle()

        vm.toggleLike()
        advanceUntilIdle()

        assertFalse(vm.state.value.liked)
        assertEquals(0, vm.state.value.likes)
        assertNotNull(vm.state.value.error)
    }

    @Test
    fun `las reacciones del plan abren en la pestana van`() = runTest(mainDispatcher.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.openReactions(ReactionTab.GOING)
        advanceUntilIdle()

        assertTrue("plan:reactions:van" in social.calls)
        assertEquals(ReactionTab.GOING, vm.state.value.sheet?.tab)
    }
}
