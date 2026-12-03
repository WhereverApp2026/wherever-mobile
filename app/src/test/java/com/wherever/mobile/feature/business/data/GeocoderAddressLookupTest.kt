package com.wherever.mobile.feature.business.data

import com.wherever.mobile.feature.business.domain.Address
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** nv-96 (D-96c): lo que trae el `Geocoder` pasa a los campos de 44_NegUbic. */
class GeocoderAddressLookupTest {
    @Test
    fun `calle y numero juntos y el resto en su campo`() {
        val address = addressFromParts(
            AddressParts("Rio Guadalquivir", "39", "Vista Hermosa", "Tepeji del Rio", "Hidalgo", "42852")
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
    fun `sin numero ni colonia deja esos campos vacios y descarta un CP raro`() {
        val address = addressFromParts(AddressParts("Hidalgo", null, null, "Tula", "Hidalgo", "4280"))!!

        assertEquals("Hidalgo", address.street)
        assertEquals("", address.neighborhood)
        assertEquals("", address.zip)
    }

    @Test
    fun `sin nada util no hay direccion`() {
        assertNull(addressFromParts(AddressParts(null, null, null, null, null, null)))
    }
}
