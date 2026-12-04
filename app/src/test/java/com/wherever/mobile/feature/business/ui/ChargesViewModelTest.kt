package com.wherever.mobile.feature.business.ui

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.business.domain.ChargeFilter
import com.wherever.mobile.feature.business.domain.ChargePage
import com.wherever.mobile.feature.business.domain.ChargeStatus
import com.wherever.mobile.testing.FakeBusinessOpsRepository
import com.wherever.mobile.testing.MainDispatcherRule
import com.wherever.mobile.testing.businessClock
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** nv-73: cobros de 57 con periodo y estado, totales del rango y «Ver más» por cursor. */
@OptIn(ExperimentalCoroutinesApi::class)
class ChargesViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val ops = FakeBusinessOpsRepository()

    private fun viewModel() = ChargesViewModel(ops, businessClock)

    @Test
    fun `carga todo, pagina y no repite la primera pagina`() = runTest(mainDispatcher.dispatcher) {
        val vm = viewModel()
        vm.start("n1")
        vm.start("n1")
        advanceUntilIdle()
        assertEquals(ChargeFilter() to null, ops.chargeCalls.single())
        assertEquals(listOf("pay1"), vm.state.value.items.map { it.id })
        assertEquals(5_400L, vm.state.value.totals?.net)

        vm.loadMore()
        advanceUntilIdle()
        assertEquals("c2", ops.chargeCalls.last().second)
        assertEquals(listOf("pay1", "pay2"), vm.state.value.items.map { it.id })
        assertNull(vm.state.value.nextCursor)
        assertEquals("los totales son del rango, no de la página", 5_400L, vm.state.value.totals?.net)
    }

    @Test
    fun `periodos en la Ciudad de Mexico y estado que se quita al tocarlo otra vez`() =
        runTest(mainDispatcher.dispatcher) {
            val vm = viewModel()
            vm.start("n1")
            advanceUntilIdle()
            // El reloj de prueba marca el 17 de octubre de 2026 a mediodía en la Ciudad de México.
            val today = LocalDate.of(2026, 10, 17)

            vm.onPeriod(ChargePeriod.LAST_7_DAYS)
            advanceUntilIdle()
            assertEquals(ChargeFilter(today.minusDays(6), today), ops.chargeCalls.last().first)
            vm.onPeriod(ChargePeriod.THIS_MONTH)
            advanceUntilIdle()
            assertEquals(ChargeFilter(LocalDate.of(2026, 10, 1), today), ops.chargeCalls.last().first)
            vm.onPeriod(ChargePeriod.LAST_MONTH)
            advanceUntilIdle()
            assertEquals(
                ChargeFilter(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30)),
                ops.chargeCalls.last().first
            )

            vm.onStatus(ChargeStatus.REFUNDED)
            advanceUntilIdle()
            assertEquals(ChargeStatus.REFUNDED, ops.chargeCalls.last().first.status)
            vm.onStatus(ChargeStatus.REFUNDED)
            advanceUntilIdle()
            assertNull(ops.chargeCalls.last().first.status)
            assertNull(vm.state.value.status)
        }

    @Test
    fun `error al cargar se muestra y al pedir mas solo avisa`() = runTest(mainDispatcher.dispatcher) {
        ops.chargesResult = Result.Failure(AppError.Server())
        val vm = viewModel()
        vm.start("n1")
        advanceUntilIdle()
        assertNotNull(vm.state.value.error)
        assertFalse(vm.state.value.empty)

        ops.chargesResult = Result.Success(
            ChargePage(emptyList(), "c2", null)
        )
        ops.moreChargesResult = Result.Failure(AppError.Network)
        vm.load()
        advanceUntilIdle()
        assertTrue(vm.state.value.empty)
        vm.loadMore()
        advanceUntilIdle()
        assertNotNull(vm.state.value.message)
        assertNull(vm.state.value.error)
        assertEquals("c2", vm.state.value.nextCursor)
    }
}
