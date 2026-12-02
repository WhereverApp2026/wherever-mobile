package com.wherever.mobile.feature.reservations.ui

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.reservations.domain.CancellationPolicy
import com.wherever.mobile.feature.reservations.domain.DepositPayment
import com.wherever.mobile.feature.reservations.domain.NewReservation
import com.wherever.mobile.feature.reservations.domain.PaymentState
import com.wherever.mobile.feature.reservations.domain.PaymentStatus
import com.wherever.mobile.feature.reservations.domain.PaymentsConfig
import com.wherever.mobile.feature.reservations.domain.RefundQuote
import com.wherever.mobile.feature.reservations.domain.Reservation
import com.wherever.mobile.feature.reservations.domain.ReservationPage
import com.wherever.mobile.feature.reservations.domain.ReservationStatus
import com.wherever.mobile.feature.reservations.domain.ReservationsRepository
import com.wherever.mobile.feature.reservations.domain.TimeSlot
import com.wherever.mobile.testing.FakePlacesRepository
import com.wherever.mobile.testing.MainDispatcherRule
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val SECRET = "pi_123_secret_456"

private fun held(status: ReservationStatus = ReservationStatus.HELD) = Reservation(
    id = "r1",
    code = "K7M2P9",
    placeId = "p1",
    dateTime = "2026-11-20T01:00:00Z",
    people = 2,
    note = null,
    status = status,
    holdExpiresAt = "2026-11-19T18:10:00Z",
    depositCents = 7_400,
    policy = CancellationPolicy("flexible", 24, 100, 50),
    refundCents = 0,
    canChange = false,
    canCancel = true,
    version = 1
)

private class PaymentRepository : ReservationsRepository {
    var getResults = ArrayDeque<Result<Reservation>>(listOf(Result.Success(held())))
    var startResult: Result<DepositPayment> = Result.Success(DepositPayment("pg1", SECRET, 7_400, "mxn"))
    val statuses = ArrayDeque<Result<PaymentStatus>>()
    val keys = mutableListOf<String>()
    var statusCalls = 0

    override suspend fun get(id: String): Result<Reservation> =
        if (getResults.size > 1) getResults.removeFirst() else getResults.first()

    override suspend fun startPayment(reservationId: String, idempotencyKey: String): Result<DepositPayment> {
        keys += idempotencyKey
        return startResult
    }

    override suspend fun paymentStatus(paymentId: String): Result<PaymentStatus> {
        statusCalls++
        return statuses.removeFirstOrNull()
            ?: Result.Success(PaymentStatus(PaymentState.PROCESSING, ReservationStatus.HELD))
    }

    override suspend fun availability(placeId: String, date: LocalDate, people: Int): Result<List<TimeSlot>> = unused()

    override suspend fun create(reservation: NewReservation): Result<Reservation> = unused()

    override suspend fun list(upcoming: Boolean, cursor: String?): Result<ReservationPage> = unused()

    override suspend fun refundQuote(id: String): Result<RefundQuote> = unused()

    override suspend fun cancel(id: String, reason: String?): Result<Reservation> = unused()

    override suspend fun changeTime(reservation: Reservation, dateTime: String): Result<Reservation> = unused()

    private fun unused(): Nothing = error("La pasarela no usa esta llamada")
}

/** nv-68 (Unit): 35_Pasarela y 36_PagoError con PaymentSheet simulada en el borde de la pantalla. */
@OptIn(ExperimentalCoroutinesApi::class)
class PaymentViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = PaymentRepository()
    private val places = FakePlacesRepository()

    private fun vm(key: String = "pk_test_123") = PaymentViewModel(
        SavedStateHandle(mapOf("reservationId" to "r1")),
        repository,
        places,
        PaymentsConfig(key)
    )

    private fun approved(reservation: ReservationStatus = ReservationStatus.CONFIRMED) =
        Result.Success(PaymentStatus(PaymentState.APPROVED, reservation))

    @Test
    fun `exito abre la hoja con el client_secret y confirma la reserva al consultar el estado`() =
        runTest(mainDispatcher.dispatcher) {
            repository.statuses += Result.Success(PaymentStatus(PaymentState.PROCESSING, ReservationStatus.HELD))
            repository.statuses += approved()
            val vm = vm()
            advanceUntilIdle()
            assertTrue(vm.state.value.canPay)

            vm.sheet.test {
                vm.pay()
                val request = awaitItem()
                assertEquals(SECRET, request.clientSecret)
                assertEquals("pk_test_123", request.publishableKey)
                assertFalse(request.toString().contains(SECRET))
            }
            assertEquals(PaymentStage.Paying, vm.state.value.stage)
            assertFalse(vm.state.value.canPay)

            vm.confirmed.test {
                vm.onSheetResult(PaymentSheetOutcome.COMPLETED)
                assertEquals("r1", awaitItem())
            }
            assertEquals(2, repository.statusCalls)
            assertEquals(1, repository.keys.size)
        }

    @Test
    fun `rechazo de la tarjeta o de 3D Secure lleva a PagoError`() = runTest(mainDispatcher.dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.pay()
        advanceUntilIdle()

        vm.onSheetResult(PaymentSheetOutcome.FAILED)

        assertEquals(PaymentStage.Failed(PaymentFailure.REJECTED), vm.state.value.stage)
        assertEquals(0, repository.statusCalls)
    }

    @Test
    fun `la API dice rechazado al consultar el estado`() = runTest(mainDispatcher.dispatcher) {
        repository.statuses += Result.Success(PaymentStatus(PaymentState.REJECTED, ReservationStatus.HELD))
        val vm = vm()
        advanceUntilIdle()
        vm.pay()
        advanceUntilIdle()

        vm.onSheetResult(PaymentSheetOutcome.COMPLETED)
        advanceUntilIdle()

        assertEquals(PaymentStage.Failed(PaymentFailure.REJECTED), vm.state.value.stage)
    }

    @Test
    fun `cerrar la hoja es cancelacion sin cargo`() = runTest(mainDispatcher.dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.pay()
        advanceUntilIdle()

        vm.onSheetResult(PaymentSheetOutcome.CANCELED)

        assertEquals(PaymentStage.Failed(PaymentFailure.CANCELED), vm.state.value.stage)
    }

    @Test
    fun `reintentar pide otro pago con una llave nueva`() = runTest(mainDispatcher.dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.pay()
        advanceUntilIdle()
        vm.onSheetResult(PaymentSheetOutcome.FAILED)

        vm.pay()
        advanceUntilIdle()

        assertEquals(2, repository.keys.size)
        assertNotEquals(repository.keys[0], repository.keys[1])
        assertEquals(PaymentStage.Paying, vm.state.value.stage)
    }

    @Test
    fun `apartado vencido 410 no ofrece reintentar`() = runTest(mainDispatcher.dispatcher) {
        repository.startResult = Result.Failure(AppError.Gone("apartado vencido"))
        val vm = vm()
        advanceUntilIdle()
        vm.pay()
        advanceUntilIdle()

        assertEquals(PaymentStage.Failed(PaymentFailure.EXPIRED), vm.state.value.stage)
        vm.pay()
        advanceUntilIdle()
        assertEquals(1, repository.keys.size)
    }

    @Test
    fun `reserva que ya no esta apartada abre vencida y sin boton`() = runTest(mainDispatcher.dispatcher) {
        repository.getResults = ArrayDeque(listOf(Result.Success(held(ReservationStatus.EXPIRED))))
        val vm = vm()
        advanceUntilIdle()

        assertEquals(PaymentStage.Failed(PaymentFailure.EXPIRED), vm.state.value.stage)
        assertFalse(vm.state.value.canPay)
    }

    @Test
    fun `pago tardio sin cupo cancela la reserva y se muestra como vencida`() = runTest(mainDispatcher.dispatcher) {
        repository.statuses += Result.Success(PaymentStatus(PaymentState.REFUNDED, ReservationStatus.CANCELLED))
        val vm = vm()
        advanceUntilIdle()
        vm.pay()
        advanceUntilIdle()

        vm.onSheetResult(PaymentSheetOutcome.COMPLETED)
        advanceUntilIdle()

        assertEquals(PaymentStage.Failed(PaymentFailure.EXPIRED), vm.state.value.stage)
    }

    @Test
    fun `409 ya pagada abre la confirmacion`() = runTest(mainDispatcher.dispatcher) {
        repository.getResults = ArrayDeque(
            listOf(Result.Success(held()), Result.Success(held(ReservationStatus.CONFIRMED)))
        )
        repository.startResult = Result.Failure(AppError.Conflict("ya pagada"))
        val vm = vm()
        advanceUntilIdle()

        vm.confirmed.test {
            vm.pay()
            assertEquals("r1", awaitItem())
        }
    }

    @Test
    fun `sin estado final tras el tope queda procesando`() = runTest(mainDispatcher.dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.pay()
        advanceUntilIdle()

        vm.onSheetResult(PaymentSheetOutcome.COMPLETED)
        assertEquals(PaymentStage.Confirming, vm.state.value.stage)
        advanceUntilIdle()

        assertEquals(PaymentStage.Processing, vm.state.value.stage)
        assertEquals(PAYMENT_POLL_MAX, repository.statusCalls)
    }

    @Test
    fun `falla de red al pedir el cobro vuelve a la pasarela con error`() = runTest(mainDispatcher.dispatcher) {
        repository.startResult = Result.Failure(AppError.Network)
        val vm = vm()
        advanceUntilIdle()
        vm.pay()
        advanceUntilIdle()

        assertEquals(PaymentStage.Review, vm.state.value.stage)
        assertTrue(vm.state.value.error != null)
        assertTrue(vm.state.value.canPay)
    }

    @Test
    fun `sin llave publicable no se cobra`() = runTest(mainDispatcher.dispatcher) {
        val vm = vm(key = "")
        advanceUntilIdle()

        vm.pay()
        advanceUntilIdle()

        assertFalse(vm.state.value.paymentsEnabled)
        assertFalse(vm.state.value.canPay)
        assertTrue(repository.keys.isEmpty())
    }

    @Test
    fun `una reserva ya pagada abre directo la confirmacion`() = runTest(mainDispatcher.dispatcher) {
        repository.getResults = ArrayDeque(listOf(Result.Success(held(ReservationStatus.CONFIRMED))))
        val vm = vm()

        vm.confirmed.test {
            assertEquals("r1", awaitItem())
        }
        assertTrue(repository.keys.isEmpty())
    }

    @Test
    fun `el client_secret no aparece al imprimir el pago`() {
        val payment = DepositPayment("pg1", SECRET, 7_400, "mxn")
        assertFalse(payment.toString().contains(SECRET))
        assertEquals(PaymentState.OTHER, PaymentState.from("nuevo"))
        assertEquals(PaymentState.APPROVED, PaymentState.from("aprobado"))
    }
}
