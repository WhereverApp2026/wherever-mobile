package com.wherever.mobile.feature.plans.ui

import androidx.lifecycle.SavedStateHandle
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.feature.plans.domain.Mobility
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** nv-94: «Tu recorrido» con todos los tramos y 18_Navegando en modo plan, parada por parada. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlanTripViewModelsTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule(UnconfinedTestDispatcher())

    private val start = GeoPoint(20.0, -99.0)

    /** Donde termina la ruta falsa (`sampleDirections`): ahí se da por llegada. */
    private val end = GeoPoint(20.0027, -98.9982)
    private val plans = FakePlansRepository().apply { plan = samplePlan().copy(mobility = Mobility.CAR) }
    private val places = FakePlacesRepository()
    private val directions = FakeDirectionsRepository()
    private val location = FakeLocationProvider(granted = true, point = start)
    private val clock = Clock.fixed(Instant.parse("2026-12-02T16:50:00Z"), ZoneOffset.UTC)

    private fun overview() = PlanTripViewModel(
        plans,
        places,
        directions,
        location,
        SavedStateHandle(mapOf("id" to "plan1"))
    )

    private val handle = SavedStateHandle(mapOf("id" to "plan1", "stopId" to "s1", "mode" to "auto", "trip" to true))

    private fun navigate(saved: SavedStateHandle = handle) =
        PlanNavigateViewModel(plans, places, directions, location, clock, saved)

    @Test
    fun `el recorrido pide un tramo por parada con el modo del plan`() {
        val state = overview().state.value

        assertEquals(RoutePhase.READY, state.phase)
        assertEquals(listOf("s1", "s2", "s3"), state.stops.map { it.stopId })
        assertEquals(listOf(1, 2, 3), state.stops.map { it.number })
        assertEquals(TravelMode.CAR, state.selected)
        assertEquals(List(3) { TravelMode.CAR }, directions.calls)
        assertEquals(start, directions.origins.first())
        assertEquals(3, state.trip!!.legs.size)
        assertEquals(1500, state.trip!!.meters)
        assertEquals(start, state.origin)
    }

    @Test
    fun `cambiar de modo pide solo ese modo y volver no pide nada`() {
        val viewModel = overview()
        directions.calls.clear()

        viewModel.select(TravelMode.TRANSIT)
        assertEquals(List(3) { TravelMode.TRANSIT }, directions.calls)
        assertTrue(viewModel.state.value.trip!!.estimated)

        directions.calls.clear()
        viewModel.select(TravelMode.CAR)
        assertTrue(directions.calls.isEmpty())
        assertEquals(RoutePhase.READY, viewModel.state.value.phase)
        assertFalse(viewModel.state.value.trip!!.estimated)
    }

    @Test
    fun `sin permiso explica y con permiso traza el recorrido`() {
        location.granted = false
        val viewModel = overview()
        assertEquals(RoutePhase.NEEDS_PERMISSION, viewModel.state.value.phase)
        assertTrue(directions.calls.isEmpty())

        location.granted = true
        viewModel.onPermissionResult()

        assertEquals(RoutePhase.READY, viewModel.state.value.phase)
    }

    @Test
    fun `un tramo fallido, sin ubicacion o sin paradas es error con reintentar`() {
        directions.results = mapOf(TravelMode.CAR to Result.Failure(AppError.Network))
        assertEquals(RoutePhase.ERROR, overview().state.value.phase)

        directions.results = emptyMap()
        location.point = null
        assertEquals(RoutePhase.NO_LOCATION, overview().state.value.phase)

        location.point = start
        plans.plan = samplePlan().copy(stops = emptyList())
        val empty = overview().state.value
        assertEquals(RoutePhase.ERROR, empty.phase)
        assertNull(empty.trip)
    }

    @Test
    fun `navegar en modo plan empieza en la parada 1 con todas las paradas`() {
        val state = navigate().state.value

        assertTrue(state.trip)
        assertEquals(1, state.stopNumber)
        assertEquals(3, state.stops.size)
        assertTrue(state.hasNext)
        assertEquals(RoutePhase.READY, state.phase)
        assertEquals(listOf(TravelMode.CAR), directions.calls)
    }

    @Test
    fun `siguiente parada pide la ruta desde la posicion actual`() = runTest(mainDispatcher.dispatcher) {
        val viewModel = navigate()
        location.positions.emit(end)
        assertTrue(viewModel.state.value.progress!!.arrived)

        viewModel.nextStop()

        val state = viewModel.state.value
        assertEquals(2, state.stopNumber)
        assertEquals("n2", state.target?.arrival?.placeId)
        assertEquals(end, directions.origins.last())
        assertEquals(2, directions.calls.size)
        assertEquals(RoutePhase.READY, state.phase)
    }

    @Test
    fun `al volver de la llegada pasa sola a la siguiente parada`() {
        val viewModel = navigate()

        handle[TRIP_ADVANCE_KEY] = true

        assertEquals(2, viewModel.state.value.stopNumber)
        assertEquals(false, handle.get<Boolean>(TRIP_ADVANCE_KEY))
    }

    @Test
    fun `en la ultima parada no hay siguiente`() {
        val viewModel = navigate(
            SavedStateHandle(mapOf("id" to "plan1", "stopId" to "s3", "mode" to "auto", "trip" to true))
        )
        assertEquals(3, viewModel.state.value.stopNumber)
        assertFalse(viewModel.state.value.hasNext)
        directions.calls.clear()

        viewModel.nextStop()

        assertEquals(3, viewModel.state.value.stopNumber)
        assertTrue(directions.calls.isEmpty())
    }

    @Test
    fun `fuera del modo plan no hay paradas ni siguiente`() {
        val single = navigate(SavedStateHandle(mapOf("id" to "plan1", "stopId" to "s2", "mode" to "auto")))

        assertFalse(single.state.value.trip)
        assertFalse(single.state.value.hasNext)
        single.nextStop()
        assertEquals(2, single.state.value.stopNumber)
    }
}
