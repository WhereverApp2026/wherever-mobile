package com.wherever.mobile.feature.plans.ui

import androidx.lifecycle.SavedStateHandle
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.feature.plans.domain.Mobility
import com.wherever.mobile.feature.plans.domain.Transfer
import com.wherever.mobile.feature.plans.domain.TravelMode
import com.wherever.mobile.testing.FakeDirectionsRepository
import com.wherever.mobile.testing.FakeLocationProvider
import com.wherever.mobile.testing.FakePlacesRepository
import com.wherever.mobile.testing.FakePlansRepository
import com.wherever.mobile.testing.MainDispatcherRule
import com.wherever.mobile.testing.samplePlan
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** nv-30 (D-30k): 15_Llegar y 18_Navegando con la ruta de `GET /geo/ruta`, la ubicación y el reloj inyectados. */
@OptIn(ExperimentalCoroutinesApi::class)
class RouteViewModelsTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule(UnconfinedTestDispatcher())

    private val start = GeoPoint(20.0, -99.0)
    private val plans = FakePlansRepository().apply {
        plan = samplePlan().copy(mobility = Mobility.CAR, transfers = listOf(Transfer("s2", "s3", 12, 1.0)))
    }
    private val places = FakePlacesRepository()
    private val directions = FakeDirectionsRepository()
    private val location = FakeLocationProvider(granted = true, point = start)
    private var now = Instant.parse("2026-12-02T16:50:00Z")
    private val clock = object : Clock() {
        override fun getZone() = ZoneOffset.UTC

        override fun withZone(zone: java.time.ZoneId?) = this

        override fun instant(): Instant = now
    }

    private fun arrive(stopId: String = "s2") = PlanArriveViewModel(
        plans,
        places,
        directions,
        location,
        clock,
        SavedStateHandle(mapOf("id" to "plan1", "stopId" to stopId))
    )

    private fun navigate(mode: String = "a_pie") = PlanNavigateViewModel(
        plans,
        places,
        directions,
        location,
        clock,
        SavedStateHandle(mapOf("id" to "plan1", "stopId" to "s2", "mode" to mode))
    )

    @Test
    fun `15 pide las tres pestanas y empieza con el modo del plan`() {
        val state = arrive().state.value

        assertEquals(RoutePhase.READY, state.phase)
        assertEquals(TravelMode.tabs.toSet(), directions.calls.toSet())
        assertEquals(TravelMode.CAR, state.selected)
        assertEquals(2, state.target?.number)
        assertEquals("Lugar n2", state.target?.name)
        // La parada siguiente y su traslado van a «Ya llegué».
        assertEquals("Lugar n3", state.target?.arrival?.nextName)
        assertEquals(12, state.target?.arrival?.nextMinutes)
        assertEquals(start, state.origin)
        assertEquals("2026-12-02T16:56:40Z", state.arrivesAt)
    }

    @Test
    fun `15 al cambiar de pestana cambia la ruta y la hora de llegada`() {
        val viewModel = arrive()
        directions.calls.clear()

        viewModel.select(TravelMode.TRANSIT)

        val state = viewModel.state.value
        assertTrue(state.route!!.estimated)
        assertEquals(TravelMode.TRANSIT, state.selected)
        assertTrue(directions.calls.isEmpty())
    }

    @Test
    fun `15 sin permiso explica y con permiso traza`() {
        location.granted = false
        val viewModel = arrive()
        assertEquals(RoutePhase.NEEDS_PERMISSION, viewModel.state.value.phase)
        assertTrue(directions.calls.isEmpty())

        location.granted = true
        viewModel.onPermissionResult()

        assertEquals(RoutePhase.READY, viewModel.state.value.phase)
    }

    @Test
    fun `15 sin ubicacion o con todas las rutas fallidas muestra error con reintentar`() {
        location.point = null
        assertEquals(RoutePhase.NO_LOCATION, arrive().state.value.phase)

        location.point = start
        directions.results = TravelMode.tabs.associateWith { Result.Failure(AppError.Network) }
        val failed = arrive().state.value
        assertEquals(RoutePhase.ERROR, failed.phase)
        assertNotNull(failed.error)
    }

    @Test
    fun `15 con una pestana fallida muestra las otras`() {
        directions.results = mapOf(TravelMode.CAR to Result.Failure(AppError.Network))

        val state = arrive().state.value

        assertEquals(RoutePhase.READY, state.phase)
        assertNull(state.route)
        assertEquals(setOf(TravelMode.WALK, TravelMode.TRANSIT), state.routes.keys)
    }

    @Test
    fun `15 parada que no esta en el plan es error`() {
        assertEquals(RoutePhase.ERROR, arrive(stopId = "otra").state.value.phase)
    }

    @Test
    fun `18 traza desde la ubicacion actual y sigue el avance`() = runTest(mainDispatcher.dispatcher) {
        val viewModel = navigate(mode = "auto")
        assertEquals(RoutePhase.READY, viewModel.state.value.phase)
        assertEquals(listOf(TravelMode.CAR), directions.calls)
        assertEquals(1, viewModel.state.value.progress?.nextStep)

        location.positions.emit(GeoPoint(20.00135, -99.0))

        val progress = viewModel.state.value.progress!!
        assertEquals(150.0, progress.metersToStep.toDouble(), 3.0)
        assertEquals(1, directions.calls.size)
        assertNotNull(viewModel.state.value.arrivesAt)
    }

    @Test
    fun `18 fuera del trazo recalcula una vez cada 30 segundos`() = runTest(mainDispatcher.dispatcher) {
        val viewModel = navigate()
        val off = GeoPoint(20.001, -99.00096)

        // Recién trazada la ruta no se pide otra aunque salga del trazo.
        location.positions.emit(off)
        assertEquals(1, directions.calls.size)

        now = now.plusSeconds(31)
        location.positions.emit(off)
        assertEquals(2, directions.calls.size)
        assertEquals(off, directions.origins.last())

        // La ruta falsa vuelve a empezar en el mismo punto: sigue fuera, pero no pasan 30 s.
        location.positions.emit(GeoPoint(20.0011, -99.00096))
        assertEquals(2, directions.calls.size)

        now = now.plusSeconds(31)
        location.positions.emit(GeoPoint(20.0012, -99.00096))
        assertEquals(3, directions.calls.size)
        assertFalse(viewModel.state.value.recalculating)
    }

    @Test
    fun `18 al llegar marca la llegada`() = runTest(mainDispatcher.dispatcher) {
        val viewModel = navigate()

        location.positions.emit(GeoPoint(20.0027, -98.9982))

        assertTrue(viewModel.state.value.progress!!.arrived)
        assertEquals("n2", viewModel.state.value.target?.arrival?.placeId)
    }

    @Test
    fun `18 recentrar, mover el mapa y ver toda la ruta`() {
        val viewModel = navigate()
        assertTrue(viewModel.state.value.following)

        viewModel.onMapMoved()
        assertFalse(viewModel.state.value.following)
        viewModel.recenter()
        assertTrue(viewModel.state.value.following)
        viewModel.showOverview()

        assertFalse(viewModel.state.value.following)
        assertEquals(1, viewModel.state.value.overview)
    }

    @Test
    fun `18 sin permiso no pide ruta y sin ruta inicial muestra error`() {
        location.granted = false
        assertEquals(RoutePhase.NEEDS_PERMISSION, navigate().state.value.phase)
        assertTrue(directions.calls.isEmpty())

        location.granted = true
        directions.results = mapOf(TravelMode.WALK to Result.Failure(AppError.Network))
        assertEquals(RoutePhase.ERROR, navigate().state.value.phase)
    }

    @Test
    fun `18 con la precisa no avisa que avanza poco a poco`() {
        assertFalse(navigate().state.value.precise)

        location.precise = true

        assertTrue(navigate().state.value.precise)
    }
}
