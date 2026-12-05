package com.wherever.mobile.feature.groups.ui

import androidx.lifecycle.SavedStateHandle
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.FieldError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.feature.plans.domain.Alternative
import com.wherever.mobile.testing.FakeGroupsRepository
import com.wherever.mobile.testing.FakePlansRepository
import com.wherever.mobile.testing.MainDispatcherRule
import com.wherever.mobile.testing.sampleGroup
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** nv-76 (Unit): «Proponer votación» desde 48_Votar. */
class CreateVoteViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val groups = FakeGroupsRepository().apply {
        groupResult = Result.Success(sampleGroup().copy(iAmOrganizer = true))
    }
    private val plans = FakePlansRepository().apply {
        alternativesResult = Result.Success(
            listOf(
                Alternative("n7", "Café Nuevo", "cafeteria", 300.0, 4),
                Alternative("n8", "La Casa de Toño", "restaurante", 500.0, 6),
                Alternative("n9", "El Cardenal", "restaurante", 900.0, -2)
            )
        )
    }
    private val clock = Clock.fixed(Instant.parse("2026-12-05T18:00:00.750Z"), ZoneOffset.UTC)

    private fun TestScope.vm(): CreateVoteViewModel {
        val vm = CreateVoteViewModel(SavedStateHandle(mapOf("id" to "g1")), groups, plans, groups, clock)
        advanceUntilIdle()
        return vm
    }

    @Test
    fun `manda la parada, el lugar actual primero y el cierre en RFC3339 sin fracciones`() =
        runTest(mainDispatcher.dispatcher) {
            val vm = vm()
            assertEquals(listOf("s1", "s2", "s3"), vm.state.value.stops.map { it.id })
            assertFalse(vm.state.value.canSend)

            vm.selectStop("s2")
            advanceUntilIdle()
            assertEquals(listOf("s2" to null), plans.alternativeQueries)
            assertEquals(3, vm.state.value.alternatives.size)
            assertFalse(vm.state.value.canSend)

            vm.toggle("n9")
            vm.toggle("n7")
            vm.selectDeadline(VoteDeadline.DAY_1)
            assertTrue(vm.state.value.canSend)
            vm.send()
            advanceUntilIdle()

            assertEquals("propose:g1:s2:n2,n9,n7:2026-12-06T18:00:00Z", groups.calls.last())
            assertEquals(Unit, vm.created.first())
            assertFalse(vm.state.value.sending)
        }

    @Test
    fun `solo deja dos propuestas y desmarcar libera el lugar`() = runTest(mainDispatcher.dispatcher) {
        val vm = vm()
        vm.selectStop("s1")
        advanceUntilIdle()

        vm.toggle("n7")
        vm.toggle("n8")
        vm.toggle("n9")
        assertEquals(listOf("n7", "n8"), vm.state.value.picked)

        vm.toggle("n7")
        vm.toggle("n9")
        assertEquals(listOf("n8", "n9"), vm.state.value.picked)
    }

    @Test
    fun `cambiar de parada borra lo elegido`() = runTest(mainDispatcher.dispatcher) {
        val vm = vm()
        vm.selectStop("s1")
        advanceUntilIdle()
        vm.toggle("n7")

        vm.selectStop("s3")
        advanceUntilIdle()
        assertTrue(vm.state.value.picked.isEmpty())
        assertEquals("s3", vm.state.value.stopId)
    }

    @Test
    fun `sin alternativas no hay nada que proponer`() = runTest(mainDispatcher.dispatcher) {
        plans.alternativesResult = Result.Success(emptyList())
        val vm = vm()
        vm.selectStop("s1")
        advanceUntilIdle()

        assertTrue(vm.state.value.alternatives.isEmpty())
        assertFalse(vm.state.value.canSend)
        vm.send()
        advanceUntilIdle()
        assertFalse(groups.calls.any { it.startsWith("propose") })
    }

    @Test
    fun `quien no organiza no ve el formulario ni pide el plan`() = runTest(mainDispatcher.dispatcher) {
        groups.groupResult = Result.Success(sampleGroup())
        val vm = vm()

        assertTrue(vm.state.value.notOrganizer)
        assertFalse("get" in plans.calls)
    }

    @Test
    fun `409, 403 y 422 se explican y dejan volver a intentar`() = runTest(mainDispatcher.dispatcher) {
        val vm = vm()
        vm.selectStop("s1")
        advanceUntilIdle()
        vm.toggle("n7")

        groups.proposeResult = Result.Failure(AppError.Conflict())
        vm.send()
        advanceUntilIdle()
        assertEquals(UiText.Res(R.string.vote_create_conflict), vm.state.value.error)
        assertTrue(vm.state.value.canSend)

        groups.proposeResult = Result.Failure(AppError.Forbidden())
        vm.send()
        advanceUntilIdle()
        assertEquals(UiText.Res(R.string.vote_create_not_organizer), vm.state.value.error)

        groups.proposeResult = Result.Failure(
            AppError.Validation(fields = listOf(FieldError("cierra_en", "debe ser futura")))
        )
        vm.send()
        advanceUntilIdle()
        assertEquals(UiText.Plain("Debe ser futura"), vm.state.value.error)
    }

    @Test
    fun `sin red al cargar muestra el error y reintentar vuelve a pedir`() = runTest(mainDispatcher.dispatcher) {
        groups.groupResult = Result.Failure(AppError.Network)
        val vm = vm()
        assertNotNull(vm.state.value.loadError)

        groups.groupResult = Result.Success(sampleGroup().copy(iAmOrganizer = true))
        vm.load()
        advanceUntilIdle()
        assertNull(vm.state.value.loadError)
        assertEquals(3, vm.state.value.stops.size)
    }
}
