package com.wherever.mobile.feature.business.ui

import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.testing.FakeBusinessCouponsRepository
import com.wherever.mobile.testing.MainDispatcherRule
import com.wherever.mobile.testing.sampleCoupon
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** nv-72 (D-72b): hoja de un cupón en 53_NegCupones con estadísticas de 30 días y «Borrar cupón». */
@OptIn(ExperimentalCoroutinesApi::class)
class CouponStatsAndDeleteTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakeBusinessCouponsRepository()
    private val viewModel = CouponsViewModel(repository)

    private fun openFirst() {
        viewModel.start("n1")
        viewModel.open(sampleCoupon("c1"))
    }

    @Test
    fun `tocar un cupon abre su hoja con las estadisticas`() = runTest {
        openFirst()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals("c1", state.selected?.id)
        assertFalse(state.statsLoading)
        assertEquals(2, state.stats?.redemptions)
        assertTrue("stats c1" in repository.calls)
    }

    @Test
    fun `si fallan las estadisticas se muestra el error y cerrar limpia`() = runTest {
        repository.statsResult = Result.Failure(AppError.Network)
        openFirst()
        advanceUntilIdle()
        assertEquals(UiText.Res(R.string.error_network), viewModel.state.value.statsError)

        viewModel.closeDetail()
        assertNull(viewModel.state.value.selected)
    }

    @Test
    fun `borrar pide confirmacion, quita el cupon y avisa`() = runTest {
        openFirst()
        advanceUntilIdle()

        viewModel.askDelete()
        assertTrue(viewModel.state.value.confirmDelete)
        viewModel.delete()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue("borrar c1" in repository.calls)
        assertNull(state.selected)
        assertFalse(state.coupons.any { it.id == "c1" })
        assertEquals(UiText.Res(R.string.coupon_deleted), state.message)
    }

    @Test
    fun `con canjes no se borra y sugiere pausarlo`() = runTest {
        repository.deleteResult = Result.Failure(AppError.Conflict("con_canjes: el cupón ya tiene canjes"))
        openFirst()
        advanceUntilIdle()

        viewModel.delete()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(UiText.Res(R.string.coupon_delete_has_redemptions), state.message)
        assertEquals("c1", state.selected?.id)
        assertTrue(state.coupons.any { it.id == "c1" })
    }

    @Test
    fun `otra version al borrar recarga la lista`() = runTest {
        repository.deleteResult = Result.Failure(AppError.Conflict("el cupón cambió"))
        openFirst()
        advanceUntilIdle()
        repository.calls.clear()

        viewModel.delete()
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.coupons_changed), viewModel.state.value.message)
        assertTrue("cupones" in repository.calls)
        // La hoja se cierra: el siguiente intento abre el cupón con su versión nueva.
        assertNull(viewModel.state.value.selected)
    }

    @Test
    fun `cancelar no borra`() = runTest {
        openFirst()
        advanceUntilIdle()
        viewModel.askDelete()
        viewModel.cancelDelete()

        assertFalse(viewModel.state.value.confirmDelete)
        assertFalse(repository.calls.any { it.startsWith("borrar") })
    }
}
