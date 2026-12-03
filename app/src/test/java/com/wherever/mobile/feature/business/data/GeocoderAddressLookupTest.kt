package com.wherever.mobile.feature.business.data

import com.wherever.mobile.feature.business.domain.Address
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** nv-96 (D-96c) y nv-98 (D-98e): lo que trae el `Geocoder` pasa a los campos de 44_NegUbic. */
class GeocoderAddressLookupTest {
    @Test
    fun `calle y numero juntos y el resto en su campo`() {
        val address = addressFromParts(
            AddressParts(
                "Rio Guadalquivir",
                "39",
                "Vista Hermosa",
                "Tepeji del Rio",
                "Tepeji del Rio",
                "Hidalgo",
                "42852"
            )
        )

        assertEquals(
            Address(
                street = "Rio Guadalquivir 39",
                neighborhood = "Vista Hermosa",
                city = "Tepeji del Rio",
                state = "Hidalgo",
                zip = "42852"
            ),
            address
        )
    }

    @Test
    fun `el municipio sale de subAdminArea y no de la localidad`() {
        // Caso de la prueba en teléfono (nv-98): la localidad quedaba en «Municipio».
        val address = addressFromParts(
            AddressParts("Del Calvario", null, "Santa María", "San Miguel", "Tula de Allende", "Hidalgo", "42849")
        )!!

        assertEquals("Tula de Allende", address.city)
        assertEquals("Santa María", address.neighborhood)
    }

    @Test
    fun `sin colonia la localidad pasa a colonia si no es el municipio`() {
        val other = addressFromParts(AddressParts("Hidalgo", null, null, "San Miguel", "Tula", "Hidalgo", null))!!
        assertEquals("San Miguel", other.neighborhood)
        assertEquals("Tula", other.city)

        val same = addressFromParts(AddressParts("Hidalgo", null, null, "Tula", "Tula", "Hidalgo", null))!!
        assertEquals("", same.neighborhood)
    }

    @Test
    fun `sin numero ni colonia deja esos campos vacios y descarta un CP raro`() {
        val address = addressFromParts(AddressParts("Hidalgo", null, null, "Tula", "Tula", "Hidalgo", "4280"))!!

        assertEquals("Hidalgo", address.street)
        assertEquals("", address.neighborhood)
        assertEquals("Tula", address.city)
        assertEquals("", address.zip)
    }

    @Test
    fun `sin nada util no hay direccion`() {
        assertNull(addressFromParts(AddressParts(null, null, null, null, null, null, null)))
    }

    @Test
    fun `sin municipio la localidad va a colonia y municipio queda vacio`() {
        // Prueba en teléfono de nv-98 (D-98e): Google trae solo la localidad; no se inventa el municipio.
        val address = addressFromParts(AddressParts(null, null, null, "San Marcos", null, "Hidalgo", "42836"))!!

        assertEquals("San Marcos", address.neighborhood)
        assertEquals("", address.city)
        assertEquals("42836", address.zip)
    }

    @Test
    fun `la busqueda junta lo escrito y agrega el pais`() {
        assertEquals(
            "Hidalgo 23, Centro, Tula, Hidalgo, México",
            addressQuery(Address(street = "Hidalgo 23", neighborhood = "Centro", city = "Tula", state = "Hidalgo"))
        )
    }
}
