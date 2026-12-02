package com.wherever.mobile.feature.plans.domain

import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.testing.sampleDirections
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** nv-30 (D-30k): paso siguiente, lo que falta, salirse del trazo y llegar, con una ruta de 300 m + 200 m. */
class NavigationProgressTest {
    private val route = sampleDirections()

    @Test
    fun `distancia entre puntos en metros`() {
        // 0.0027° de latitud son unos 300 m.
        assertEquals(300.0, distanceMeters(GeoPoint(20.0, -99.0), GeoPoint(20.0027, -99.0)), 2.0)
    }

    @Test
    fun `al salir el siguiente paso es el giro a 300 m`() {
        val progress = route.progress(GeoPoint(20.0, -99.0))

        assertEquals(1, progress.nextStep)
        assertEquals(300.0, progress.metersToStep.toDouble(), 3.0)
        assertEquals(500.0, progress.remainingMeters.toDouble(), 5.0)
        assertEquals(400.0, progress.remainingSeconds.toDouble(), 5.0)
        assertFalse(progress.offRoute)
        assertFalse(progress.arrived)
    }

    @Test
    fun `a mitad de la calle faltan 150 m para el giro`() {
        val progress = route.progress(GeoPoint(20.00135, -99.0))

        assertEquals(1, progress.nextStep)
        assertEquals(150.0, progress.metersToStep.toDouble(), 3.0)
        assertEquals(350.0, progress.remainingMeters.toDouble(), 5.0)
    }

    @Test
    fun `pasado el giro solo queda la llegada`() {
        // 53 m después de la esquina: faltan unos 147 m.
        val progress = route.progress(GeoPoint(20.0027, -98.9995))

        assertEquals(2, progress.nextStep)
        assertEquals(147.0, progress.metersToStep.toDouble(), 4.0)
    }

    @Test
    fun `lejos del trazo pide recalcular`() {
        // Unos 100 m al oeste de la calle.
        assertTrue(route.progress(GeoPoint(20.001, -99.00096)).offRoute)
    }

    @Test
    fun `cerca del destino es llegada y no quedan pasos`() {
        val progress = route.progress(GeoPoint(20.0027, -98.9982))

        assertTrue(progress.arrived)
        assertNull(progress.nextStep)
        assertFalse(progress.offRoute)
    }

    @Test
    fun `una ruta estimada no tiene paso siguiente pero si lo que falta`() {
        val progress = sampleDirections(estimated = true).progress(GeoPoint(20.0, -99.0))

        assertNull(progress.nextStep)
        assertTrue(progress.remainingMeters > 0)
        assertFalse(progress.arrived)
    }

    @Test
    fun `maniobras y modos desconocidos caen en recto y a pie`() {
        assertEquals(Maneuver.STRAIGHT, Maneuver.from("salto"))
        assertEquals(Maneuver.ENTER_ROUNDABOUT, Maneuver.from("entrar_glorieta"))
        assertEquals(TravelMode.WALK, TravelMode.from(null))
        assertEquals(TravelMode.CAR, Mobility.CAR.routeMode())
        assertEquals(TravelMode.WALK, Mobility.BIKE.routeMode())
    }
}
