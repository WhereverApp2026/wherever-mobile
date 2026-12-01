package com.wherever.mobile.feature.business.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** specs/nv-59: los estados que manda `GET /negocios/mios` (`internal/negocios/model.go` del backend). */
class BusinessStateTest {

    @Test
    fun `lee los cinco estados de la API`() {
        assertEquals(BusinessState.DRAFT, BusinessState.fromApi("borrador"))
        assertEquals(BusinessState.IN_REVIEW, BusinessState.fromApi("en_revision"))
        assertEquals(BusinessState.REJECTED, BusinessState.fromApi("rechazado"))
        assertEquals(BusinessState.APPROVED, BusinessState.fromApi("aprobado"))
        assertEquals(BusinessState.PAUSED, BusinessState.fromApi("pausado"))
    }

    @Test
    fun `un estado desconocido nunca es borrador`() {
        assertEquals(BusinessState.UNKNOWN, BusinessState.fromApi("publicado"))
        assertEquals(BusinessState.UNKNOWN, BusinessState.fromApi(""))
        assertFalse(BusinessState.fromApi("suspendido").editable)
    }

    @Test
    fun `solo borrador y rechazado se pueden editar como la API`() {
        assertEquals(
            setOf(BusinessState.DRAFT, BusinessState.REJECTED),
            BusinessState.entries.filter { it.editable }.toSet()
        )
        assertTrue(BusinessState.REJECTED.editable)
    }
}
