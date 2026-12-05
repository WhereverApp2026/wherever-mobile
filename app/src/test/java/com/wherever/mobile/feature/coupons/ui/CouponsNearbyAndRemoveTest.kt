package com.wherever.mobile.feature.coupons.ui

import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.PageResult
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.feature.coupons.domain.CouponsTab
import com.wherever.mobile.feature.coupons.domain.SaveOutcome
import com.wherever.mobile.testing.FakeCouponRepository
import com.wherever.mobile.testing.FakeLocationProvider
import com.wherever.mobile.testing.MainDispatcherRule
import com.wherever.mobile.testing.TEST_POINT
import com.wherever.mobile.testing.sampleNearbyCoupon
import com.wherever.mobile.testing.sampleWalletCoupon
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private val NOW: Clock = Clock.fixed(Instant.parse("2026-11-25T18:00:00Z"), ZoneId.of("America/Mexico_City"))

/** nv-79: «Cerca de ti», guardar y quitar con «Deshacer» en 29_Cupones. */
@OptIn(ExperimentalCoroutinesApi::class)
class CouponsNearbyAndRemoveTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule(UnconfinedTestDispatcher())

    private val repository = FakeCouponRepository()
    private val location = FakeLocationProvider(granted = true)

    private fun create(appScope: TestScope = TestScope(mainDispatcher.dispatcher)) =
        CouponsViewModel(repository, NOW, location, appScope)

    @Test
    fun `sin permiso de ubicacion Cerca de ti no aparece ni se pide`() {
        location.granted = false

        val viewModel = create()

        assertEquals(NearbySection.Hidden, viewModel.state.value.nearby)
        assertFalse(repository.calls.any { it.startsWith("nearby") })
    }

    @Test
    fun `con ubicacion pide los cupones cerca de la posicion`() {
        val viewModel = create()

        assertEquals("nearby ${TEST_POINT.lat},${TEST_POINT.lng}", repository.calls.last { it.startsWith("nearby") })
        assertEquals(listOf("c-n1"), viewModel.state.value.nearbyItems.map { it.coupon.couponId })
        assertEquals(350, viewModel.state.value.nearbyItems.single().distanceM)
    }

    @Test
    fun `un cupon que ya esta en la cartera no sale en Cerca de ti`() {
        // La cartera de prueba tiene el cupón c-w1.
        repository.nearbyResult = Result.Success(listOf(sampleNearbyCoupon("c-w1"), sampleNearbyCoupon("c-n2")))

        val viewModel = create()

        assertEquals(listOf("c-n2"), viewModel.state.value.nearbyItems.map { it.coupon.couponId })
    }

    @Test
    fun `sin cupones cerca la seccion queda vacia y un error no tapa la cartera`() {
        repository.nearbyResult = Result.Success(emptyList())
        assertTrue(create().state.value.nearbyItems.isEmpty())

        repository.nearbyResult = Result.Failure(AppError.Network)
        val failed = create().state.value
        assertEquals(NearbySection.Failed, failed.nearby)
        assertNull(failed.error)
        assertEquals(1, failed.availableCount)
    }

    @Test
    fun `guardar pasa el cupon a la cartera y lo saca de Cerca de ti`() {
        val viewModel = create()
        val card = viewModel.state.value.nearbyItems.single()

        viewModel.save(card)

        val state = viewModel.state.value
        assertTrue(state.nearbyItems.isEmpty())
        assertEquals("c-n1", state.current.first().coupon.couponId)
        assertEquals(2, state.availableCount)
        assertEquals(UiText.Res(R.string.coupons_saved), state.message)
        assertTrue(state.saving.isEmpty())
    }

    @Test
    fun `ya guardado cuenta como guardado y vuelve a pedir la cartera`() {
        repository.saveResult = Result.Success(SaveOutcome.AlreadySaved)
        val viewModel = create()
        repository.calls.clear()
        // La cartera recargada ya trae el cupón (como la API tras `ya_guardado`).
        repository.walletResults[CouponsTab.AVAILABLE] =
            Result.Success(PageResult(listOf(sampleWalletCoupon("w9").copy(couponId = "c-n1")), null))

        viewModel.save(viewModel.state.value.nearbyItems.single())

        assertTrue(viewModel.state.value.nearbyItems.isEmpty())
        assertEquals(UiText.Res(R.string.coupons_already_saved), viewModel.state.value.message)
        assertTrue("wallet vigentes" in repository.calls)
    }

    @Test
    fun `agotado avisa y lo saca de la lista`() {
        repository.saveResult = Result.Success(SaveOutcome.Unavailable)
        val viewModel = create()

        viewModel.save(viewModel.state.value.nearbyItems.single())

        assertTrue(viewModel.state.value.nearbyItems.isEmpty())
        assertEquals(UiText.Res(R.string.coupons_unavailable), viewModel.state.value.message)
        assertEquals(1, viewModel.state.value.availableCount)
    }

    @Test
    fun `quitar lo saca al momento y manda el DELETE al vencer Deshacer`() = runTest(mainDispatcher.dispatcher) {
        val viewModel = create(this)
        val card = viewModel.state.value.current.single()

        viewModel.remove(card)
        assertTrue(viewModel.state.value.current.isEmpty())
        assertEquals(card, viewModel.state.value.undoable?.card)
        assertFalse(repository.calls.any { it.startsWith("remove") })

        advanceTimeBy(REMOVE_UNDO_MS + 1)

        assertEquals("remove w1", repository.calls.last())
        assertNull(viewModel.state.value.undoable)
        assertTrue(viewModel.state.value.current.isEmpty())
    }

    @Test
    fun `Deshacer lo regresa a su lugar y no borra`() = runTest(mainDispatcher.dispatcher) {
        repository.walletResults[CouponsTab.AVAILABLE] = Result.Success(
            PageResult(listOf(sampleWalletCoupon("w1"), sampleWalletCoupon("w2"), sampleWalletCoupon("w3")), null)
        )
        val viewModel = create(this)
        val second = viewModel.state.value.current[1]

        viewModel.remove(second)
        viewModel.undo()
        advanceTimeBy(REMOVE_UNDO_MS + 1)

        assertEquals(listOf("w1", "w2", "w3"), viewModel.state.value.current.map { it.coupon.id })
        assertFalse(repository.calls.any { it.startsWith("remove") })
        assertNull(viewModel.state.value.undoable)
    }

    /** Visto en el Samsung (2026-12-04): guardado y luego quitado, ya no volvía a «Cerca de ti». */
    @Test
    fun `un cupon cercano guardado y quitado vuelve a Cerca de ti`() = runTest(mainDispatcher.dispatcher) {
        val viewModel = create(this)
        viewModel.save(viewModel.state.value.nearbyItems.single())
        assertTrue(viewModel.state.value.nearbyItems.isEmpty())

        val saved = viewModel.state.value.current.first { it.coupon.couponId == "c-n1" }
        viewModel.remove(saved)

        assertEquals(listOf("c-n1"), viewModel.state.value.nearbyItems.map { it.coupon.couponId })
        advanceTimeBy(REMOVE_UNDO_MS + 1)
        assertEquals("remove w-c-n1", repository.calls.last())
        assertEquals(listOf("c-n1"), viewModel.state.value.nearbyItems.map { it.coupon.couponId })
    }

    @Test
    fun `si el DELETE falla el cupon vuelve con el error`() = runTest(mainDispatcher.dispatcher) {
        repository.removeResult = Result.Failure(AppError.Network)
        val viewModel = create(this)
        val card = viewModel.state.value.current.single()

        viewModel.remove(card)
        advanceTimeBy(REMOVE_UNDO_MS + 1)

        assertEquals(listOf(card), viewModel.state.value.current)
        assertEquals(UiText.Res(R.string.error_network), viewModel.state.value.message)
    }
}
