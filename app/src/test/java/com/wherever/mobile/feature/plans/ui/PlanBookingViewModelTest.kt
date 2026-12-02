package com.wherever.mobile.feature.plans.ui

import androidx.lifecycle.SavedStateHandle
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.plans.domain.StopBookingStatus
import com.wherever.mobile.testing.FakePlanBookingRepository
import com.wherever.mobile.testing.FakePlansRepository
import com.wherever.mobile.testing.MainDispatcherRule
import com.wherever.mobile.testing.allBooked
import com.wherever.mobile.testing.mixedBooking
import com.wherever.mobile.testing.samplePlan
import java.util.UUID
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** nv-69 (Unit): reservar todo un plan desde 39_Plan y su resumen por parada. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlanBookingViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val plans = FakePlansRepository()
    private val bookings = FakePlanBookingRepository()

    private fun TestScope.open(book: Boolean = true): PlanBookingViewModel {
        val vm = PlanBookingViewModel(plans, bookings, SavedStateHandle(mapOf("id" to "plan1", "book" to book)))
        advanceUntilIdle()
        return vm
    }

    @Test
    fun `resultado mixto muestra cada parada y ofrece pagar el anticipo`() = runTest(mainDispatcher.dispatcher) {
        bookings.bookResults += Result.Success(mixedBooking())

        val state = open().state.value

        assertEquals(1, bookings.keys.size)
        assertEquals(
            listOf(StopBookingStatus.BOOKED, StopBookingStatus.AWAITING_DEPOSIT, StopBookingStatus.NOT_ACCEPTED),
            state.rows.map { it.booking?.status }
        )
        assertEquals(2, state.bookedCount)
        assertFalse(state.allBooked)
        assertTrue(state.rows[1].booking!!.needsDeposit)
        assertEquals(15_000L, state.booking?.depositTotalCents)
        // Queda una parada sin reservar: el dueño puede intentar «Reservar lo que falta».
        assertTrue(state.canBook)
    }

    @Test
    fun `todo reservado ya no ofrece reservar`() = runTest(mainDispatcher.dispatcher) {
        bookings.bookResults += Result.Success(allBooked())

        val state = open().state.value

        assertTrue(state.allBooked)
        assertEquals(3, state.bookedCount)
        assertFalse(state.canBook)
        assertNull(state.error)
    }

    @Test
    fun `un error se muestra y el reintento manda una llave nueva`() = runTest(mainDispatcher.dispatcher) {
        bookings.bookResults += Result.Failure(AppError.Network)
        bookings.bookResults += Result.Success(mixedBooking())
        val vm = open()

        assertNotNull(vm.state.value.error)
        assertFalse(vm.state.value.sending)
        assertNull(vm.state.value.booking)
        assertTrue(vm.state.value.canBook)

        vm.book()
        advanceUntilIdle()

        assertNull(vm.state.value.error)
        assertEquals(2, vm.state.value.bookedCount)
        assertEquals(2, bookings.keys.size)
        assertNotEquals(bookings.keys[0], bookings.keys[1])
        bookings.keys.forEach { UUID.fromString(it) }
    }

    @Test
    fun `quien no es dueno no reserva aunque se pida al abrir`() = runTest(mainDispatcher.dispatcher) {
        plans.plan = samplePlan().copy(isOwner = false)

        val vm = open()
        vm.book()
        advanceUntilIdle()

        assertTrue(bookings.keys.isEmpty())
        assertFalse(vm.state.value.canBook)
        assertEquals(3, vm.state.value.rows.size)
    }

    @Test
    fun `con un resumen previo se muestra sin volver a reservar`() = runTest(mainDispatcher.dispatcher) {
        bookings.summaryResult = Result.Success(mixedBooking())

        val state = open().state.value

        assertTrue(bookings.keys.isEmpty())
        assertEquals(2, state.bookedCount)
    }

    @Test
    fun `desde el chat solo se lee el resumen y al volver se pone al dia`() = runTest(mainDispatcher.dispatcher) {
        val vm = open(book = false)
        assertTrue(bookings.keys.isEmpty())
        assertNull(vm.state.value.booking)

        bookings.summaryResult = Result.Success(allBooked())
        vm.refresh()
        advanceUntilIdle()

        assertTrue(vm.state.value.allBooked)
    }

    @Test
    fun `si el plan no carga se puede reintentar`() = runTest(mainDispatcher.dispatcher) {
        plans.getResult = Result.Failure(AppError.Network)
        val vm = open()

        assertNotNull(vm.state.value.loadError)
        assertTrue(bookings.keys.isEmpty())

        plans.getResult = null
        vm.load()
        advanceUntilIdle()

        assertNull(vm.state.value.loadError)
        assertNotNull(vm.state.value.plan)
    }
}
