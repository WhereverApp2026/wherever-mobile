package com.wherever.mobile.feature.plans.ui

import androidx.lifecycle.SavedStateHandle
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.plans.domain.Mobility
import com.wherever.mobile.feature.plans.domain.SharedPlan
import com.wherever.mobile.feature.plans.domain.SharedPlansRepository
import com.wherever.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** nv-75 (Unit): vista pública de un plan compartido y «Unirme». */
class SharedPlanViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakeSharedPlans()

    private fun TestScope.vm(): SharedPlanViewModel {
        val vm = SharedPlanViewModel(SavedStateHandle(mapOf("code" to CODE)), repository)
        advanceUntilIdle()
        return vm
    }

    @Test
    fun `abre la vista publica con el codigo y deja unirse`() = runTest(mainDispatcher.dispatcher) {
        val vm = vm()

        assertEquals(listOf("open:$CODE"), repository.calls)
        assertEquals("Sábado de cafés", vm.state.value.plan?.name)
        assertTrue(vm.state.value.canJoin)

        vm.join()
        advanceUntilIdle()
        assertEquals("join:$CODE", repository.calls.last())
        assertEquals("g1", vm.joined.first())
        assertFalse(vm.state.value.joining)
    }

    @Test
    fun `enlace vencido, revocado o de un plan borrado es el mismo estado`() = runTest(mainDispatcher.dispatcher) {
        repository.openResult = Result.Failure(AppError.NotFound())
        val vm = vm()

        assertTrue(vm.state.value.gone)
        assertFalse(vm.state.value.canJoin)
        vm.join()
        advanceUntilIdle()
        assertEquals(listOf("open:$CODE"), repository.calls)
    }

    @Test
    fun `sin red muestra el error y reintentar vuelve a pedir`() = runTest(mainDispatcher.dispatcher) {
        repository.openResult = Result.Failure(AppError.Network)
        val vm = vm()
        assertNotNull(vm.state.value.loadError)
        assertFalse(vm.state.value.gone)

        repository.openResult = Result.Success(PLAN)
        vm.load()
        advanceUntilIdle()
        assertEquals("Sábado de cafés", vm.state.value.plan?.name)
    }

    @Test
    fun `plan lleno no deja unirse`() = runTest(mainDispatcher.dispatcher) {
        repository.openResult = Result.Success(PLAN.copy(taken = 12))
        val vm = vm()

        assertTrue(vm.state.value.full)
        assertFalse(vm.state.value.canJoin)
    }

    @Test
    fun `al unirse, 409 es lleno, 410 vencido y otro error un aviso`() = runTest(mainDispatcher.dispatcher) {
        val vm = vm()

        repository.joinResult = Result.Failure(AppError.RateLimited())
        vm.join()
        advanceUntilIdle()
        assertNotNull(vm.state.value.message)
        assertTrue(vm.state.value.canJoin)

        repository.joinResult = Result.Failure(AppError.Conflict())
        vm.join()
        advanceUntilIdle()
        assertTrue(vm.state.value.full)

        val other = vm()
        repository.joinResult = Result.Failure(AppError.Gone())
        other.join()
        advanceUntilIdle()
        assertTrue(other.state.value.gone)
    }

    private class FakeSharedPlans : SharedPlansRepository {
        val calls = mutableListOf<String>()
        var openResult: Result<SharedPlan> = Result.Success(PLAN)
        var joinResult: Result<String> = Result.Success("g1")

        override suspend fun open(code: String): Result<SharedPlan> {
            calls += "open:$code"
            return openResult
        }

        override suspend fun join(code: String): Result<String> {
            calls += "join:$code"
            return joinResult
        }
    }

    private companion object {
        const val CODE = "Xk3J9qLm2Vt8RbN4pQw7Zc"
        val PLAN = SharedPlan(
            name = "Sábado de cafés",
            date = "2026-12-12T06:00:00Z",
            people = 4,
            mobility = Mobility.WALK,
            costPerPerson = 420,
            stops = emptyList(),
            capacity = 12,
            taken = 3,
            expiresAt = "2026-12-12T05:08:04Z"
        )
    }
}
