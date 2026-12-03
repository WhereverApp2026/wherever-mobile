package com.wherever.mobile.feature.plans.domain

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.testing.sampleDirections
import kotlin.math.roundToInt
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** nv-94 (D-94a): un tramo por par de puntos, unidos en orden; si uno falla, falla el recorrido. */
class PlanTripTest {
    private val you = GeoPoint(20.0, -99.0)
    private val one = GeoPoint(20.01, -99.0)
    private val two = GeoPoint(20.02, -99.0)
    private val three = GeoPoint(20.03, -99.0)

    /** Cada tramo mide según su destino, para comprobar el orden. */
    private class Legs(private val fail: GeoPoint? = null, private val estimated: GeoPoint? = null) :
        DirectionsRepository {
        val asked = mutableListOf<Pair<GeoPoint, GeoPoint>>()

        override suspend fun route(from: GeoPoint, to: GeoPoint, mode: TravelMode): Result<Directions> {
            asked += from to to
            if (to == fail) return Result.Failure(AppError.Network)
            val meters = ((to.lat - 20.0) * 100_000).roundToInt()
            return Result.Success(
                sampleDirections(mode, estimated = to == estimated).copy(meters = meters, seconds = meters / 2)
            )
        }
    }

    @Test
    fun `pide un tramo por par y los une en orden con los totales`() = runTest {
        val legs = Legs()

        val trip = (legs.trip(listOf(you, one, two, three), TravelMode.CAR) as Result.Success).data

        assertEquals(setOf(you to one, one to two, two to three), legs.asked.toSet())
        assertEquals(listOf(1000, 2000, 3000), trip.legs.map { it.meters })
        assertEquals(6000, trip.meters)
        assertEquals(3000, trip.seconds)
        assertTrue(trip.legs.all { it.mode == TravelMode.CAR })
        assertFalse(trip.estimated)
    }

    @Test
    fun `un tramo estimado hace aproximado el total`() = runTest {
        val trip = (Legs(estimated = two).trip(listOf(you, one, two), TravelMode.WALK) as Result.Success).data

        assertTrue(trip.estimated)
        assertTrue(trip.legs[1].estimated)
    }

    @Test
    fun `si un tramo falla no hay recorrido a medias`() = runTest {
        val result = Legs(fail = two).trip(listOf(you, one, two, three), TravelMode.WALK)

        assertEquals(Result.Failure(AppError.Network), result)
    }

    @Test
    fun `con un solo punto no hay tramos`() = runTest {
        val legs = Legs()

        val trip = (legs.trip(listOf(you), TravelMode.WALK) as Result.Success).data

        assertTrue(trip.legs.isEmpty())
        assertEquals(0, trip.meters)
        assertTrue(legs.asked.isEmpty())
    }
}
