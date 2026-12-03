package com.wherever.mobile.feature.business.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** nv-96: «Calle y número» en un campo y la API los pide aparte (`validateAddress` del backend). */
class StreetNumberTest {
    @Test
    fun `separa el numero del final con o sin prefijo`() {
        assertEquals("Rio Guadalquivir" to "39", splitStreetNumber("Rio Guadalquivir #39"))
        assertEquals("Hidalgo" to "23", splitStreetNumber("Hidalgo 23"))
        assertEquals("Av. Juárez" to "120", splitStreetNumber("Av. Juárez No. 120"))
        assertEquals("Morelos" to "5", splitStreetNumber("Morelos, núm. 5"))
        assertEquals("Calle 5 de Mayo" to "12B", splitStreetNumber("Calle 5 de Mayo 12B"))
        assertEquals("Allende" to "120-3", splitStreetNumber("  Allende 120-3  "))
    }

    @Test
    fun `sin numero acepta S N`() {
        assertEquals("Juárez" to "S/N", splitStreetNumber("Juárez S/N"))
        assertEquals("Juárez" to "S/N", splitStreetNumber("Juárez s/n"))
    }

    @Test
    fun `sin numero o solo numero no se puede separar`() {
        assertNull(splitStreetNumber("Av. 16 de Septiembre"))
        assertNull(splitStreetNumber("Hidalgo"))
        assertNull(splitStreetNumber("23"))
        assertNull(splitStreetNumber(""))
    }

    @Test
    fun `la direccion completa pide lo mismo que la API`() {
        val full = Address(
            street = "Hidalgo 23",
            neighborhood = "Centro",
            city = "Tula",
            state = "Hidalgo",
            zip = "42800"
        )
        assertTrue(full.complete)
        assertFalse(full.copy(street = "Hidalgo").complete)
        assertTrue(full.copy(street = "Hidalgo").missingNumber)
        assertFalse(full.copy(street = "").missingNumber)
        assertFalse(full.copy(state = "").complete)
        assertFalse(full.copy(zip = "4280").complete)
    }

    @Test
    fun `juntar y llenar solo lo vacio`() {
        assertEquals("Hidalgo 23", joinStreetNumber("Hidalgo", "23"))
        assertEquals("Hidalgo", joinStreetNumber("Hidalgo ", ""))
        val typed = Address(street = "Hidalgo 23", zip = "")
        val found = Address(street = "Otra 1", neighborhood = "Centro", city = "Tula", state = "Hidalgo", zip = "42800")
        assertEquals(
            Address(street = "Hidalgo 23", neighborhood = "Centro", city = "Tula", state = "Hidalgo", zip = "42800"),
            typed.fillBlanks(found)
        )
    }
}
