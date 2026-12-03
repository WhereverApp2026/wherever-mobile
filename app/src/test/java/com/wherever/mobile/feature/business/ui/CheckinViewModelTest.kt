package com.wherever.mobile.feature.business.ui

import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.feature.business.domain.CouponRedemption
import com.wherever.mobile.feature.business.domain.RedemptionRejection
import com.wherever.mobile.feature.business.domain.ReservationCharge
import com.wherever.mobile.feature.business.domain.ReservationStatus
import com.wherever.mobile.testing.FakeBusinessCouponsRepository
import com.wherever.mobile.testing.FakeBusinessHomeRepository
import com.wherever.mobile.testing.MainDispatcherRule
import com.wherever.mobile.testing.sampleBusinessReservation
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

/** nv-35: código válido, 404 y 409 `codigo_ya_usado`. */
@OptIn(ExperimentalCoroutinesApi::class)
class CheckinViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakeBusinessHomeRepository()
    private val coupons = FakeBusinessCouponsRepository()
    private val viewModel = CheckinViewModel(repository, coupons)

    @Test
    fun `sin codigo no se puede confirmar`() {
        viewModel.start("n1", null)
        assertFalse(viewModel.state.value.canConfirm)

        viewModel.onCode("wh-4821 ")
        assertEquals("WH-4821", viewModel.state.value.code)
        assertTrue(viewModel.state.value.canConfirm)
    }

    @Test
    fun `codigo de una reserva trae al cliente y su cobro`() = runTest {
        repository.reservationsResult = Result.Success(listOf(sampleBusinessReservation(deposit = 7400)))
        repository.chargeResult = Result.Success(ReservationCharge(7400, 0, 740, 6660, "pagado"))

        viewModel.start("n1", "WH-4821")
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals("Mariana G.", state.reservation?.client)
        assertNotNull(state.charge)
        assertEquals("WH-4821", repository.reservationQueries.single().third)
    }

    @Test
    fun `codigo valido marca la llegada`() = runTest {
        viewModel.start("n1", null)
        viewModel.onCode("WH-4821")
        viewModel.confirm()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.arrived)
        assertEquals(ReservationStatus.ARRIVED, state.reservation?.status)
        assertTrue("escanear WH-4821" in repository.calls)
        assertFalse(state.canConfirm)
    }

    @Test
    fun `404 dice que no hay reserva de hoy con ese codigo`() = runTest {
        repository.checkInResult = Result.Failure(AppError.NotFound())
        viewModel.start("n1", null)
        viewModel.onCode("WH-0000")
        viewModel.confirm()
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.business_checkin_not_found), viewModel.state.value.error)
    }

    @Test
    fun `409 dice que el codigo ya se uso`() = runTest {
        repository.checkInResult = Result.Failure(AppError.Conflict("codigo_ya_usado"))
        viewModel.start("n1", null)
        viewModel.onCode("WH-4821")
        viewModel.confirm()
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.business_checkin_used), viewModel.state.value.error)
        assertFalse(viewModel.state.value.arrived)
    }

    /** nv-67: `escanear` responde sin `cliente`; tras confirmar no se pierde el nombre (visto en el teléfono). */
    @Test
    fun `al confirmar se conserva el nombre del cliente`() = runTest {
        repository.reservationsResult = Result.Success(listOf(sampleBusinessReservation()))
        repository.checkInResult = Result.Success(
            sampleBusinessReservation(status = ReservationStatus.CONFIRMED).copy(client = "")
        )
        viewModel.start("n1", "WH-4821")
        advanceUntilIdle()

        viewModel.confirm()
        advanceUntilIdle()

        val reservation = viewModel.state.value.reservation
        assertEquals("Mariana G.", reservation?.client)
        assertEquals(ReservationStatus.ARRIVED, reservation?.status)
    }

    /** nv-67 (D-67a): la API solo deja confirmar reservas `confirmada`; con el anticipo sin pagar se avisa. */
    @Test
    fun `con el anticipo sin pagar no se confirma y se dice por que`() = runTest {
        repository.reservationsResult = Result.Success(
            listOf(sampleBusinessReservation(status = ReservationStatus.BLOCKED, deposit = 6_000))
        )

        viewModel.start("n1", "WH-4821")
        advanceUntilIdle()
        viewModel.confirm()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(R.string.business_checkin_unpaid, state.blockedReason)
        assertFalse(state.canConfirm)
        assertFalse("escanear WH-4821" in repository.calls)
    }

    @Test
    fun `cada estado que la API no confirma tiene su aviso`() {
        assertEquals(R.string.business_checkin_unconfirmed, blockedReasonFor(ReservationStatus.PENDING))
        assertEquals(R.string.business_checkin_used, blockedReasonFor(ReservationStatus.ARRIVED))
        assertEquals(R.string.business_checkin_not_valid, blockedReasonFor(ReservationStatus.EXPIRED))
        assertEquals(R.string.business_checkin_not_valid, blockedReasonFor(ReservationStatus.CANCELLED))
        assertNull(blockedReasonFor(ReservationStatus.CONFIRMED))
        assertNull(blockedReasonFor(ReservationStatus.OTHER))
        assertEquals(ReservationStatus.BLOCKED, ReservationStatus.fromApi("bloqueada"))
        assertEquals(ReservationStatus.EXPIRED, ReservationStatus.fromApi("expirada"))
    }

    @Test
    fun `si escanear da 409 se vuelve a leer la reserva y el aviso sale de su estado`() = runTest {
        repository.reservationsResult = Result.Success(listOf(sampleBusinessReservation()))
        viewModel.start("n1", "WH-4821")
        advanceUntilIdle()
        // Mientras tanto la reserva venció: el 409 de `escanear` no dice por qué.
        repository.reservationsResult = Result.Success(
            listOf(sampleBusinessReservation(status = ReservationStatus.EXPIRED))
        )
        repository.checkInResult = Result.Failure(AppError.Conflict("codigo_ya_usado"))

        viewModel.confirm()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(ReservationStatus.EXPIRED, state.reservation?.status)
        assertEquals(R.string.business_checkin_not_valid, state.blockedReason)
        assertNull(state.error)
        assertFalse(state.confirming)
    }

    /** nv-72 (D-72a): un código que no es de una reserva de hoy se puede canjear como cupón, solo con el botón. */
    @Test
    fun `un codigo que no es reserva ofrece canjear el cupon y lo canjea`() = runTest {
        viewModel.start("n1", "7kq2mx")
        advanceUntilIdle()
        assertTrue(viewModel.state.value.notFound)
        assertTrue(viewModel.state.value.canRedeemCoupon)
        assertFalse(viewModel.state.value.canConfirm)
        assertFalse(coupons.calls.any { it.startsWith("canjear") })

        viewModel.redeemCoupon()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(listOf("canjear 7KQ2MX"), coupons.calls)
        assertTrue(state.redemption is CouponRedemption.Accepted)
        assertFalse(state.canRedeemCoupon)
    }

    @Test
    fun `el rojo del canje guarda su motivo y cambiar el codigo lo limpia`() = runTest {
        coupons.redeemResult = Result.Success(CouponRedemption.Rejected(RedemptionRejection.USED))
        viewModel.start("n1", "7KQ2MX")
        advanceUntilIdle()

        viewModel.redeemCoupon()
        advanceUntilIdle()
        assertEquals(
            RedemptionRejection.USED,
            (viewModel.state.value.redemption as CouponRedemption.Rejected).reason
        )

        viewModel.onCode("7KQ2MY")
        assertNull(viewModel.state.value.redemption)
    }

    @Test
    fun `con una reserva encontrada o un codigo de otro largo no se ofrece el canje`() = runTest {
        repository.reservationsResult = Result.Success(listOf(sampleBusinessReservation(code = "AXEL59")))
        viewModel.start("n1", "AXEL59")
        advanceUntilIdle()
        assertFalse(viewModel.state.value.canRedeemCoupon)

        viewModel.onCode("WH-4821")
        viewModel.search()
        advanceUntilIdle()
        assertTrue(viewModel.state.value.notFound)
        assertFalse(viewModel.state.value.canRedeemCoupon)
        viewModel.redeemCoupon()
        assertTrue(coupons.calls.isEmpty())
    }

    @Test
    fun `cada motivo del rojo tiene su texto`() {
        RedemptionRejection.entries.forEach { assertTrue(it.message() != 0) }
        assertEquals(R.string.business_redeem_used, RedemptionRejection.USED.message())
        assertEquals(RedemptionRejection.OUT_OF_HOURS, RedemptionRejection.from("fuera_de_horario"))
        assertEquals(RedemptionRejection.OTHER, RedemptionRejection.from("nuevo_motivo"))
    }

    @Test
    fun `sin reserva encontrada no se puede contactar`() = runTest {
        viewModel.start("n1", "WH-9999")
        advanceUntilIdle()

        assertTrue(viewModel.state.value.notFound)
        assertFalse(viewModel.state.value.canContact)
        assertNull(viewModel.state.value.reservation)
    }
}
