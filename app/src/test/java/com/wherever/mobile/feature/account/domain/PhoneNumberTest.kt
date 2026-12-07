package com.wherever.mobile.feature.account.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** nv-80 (Unit): normalización a E.164 antes de `PUT /usuarios/yo/telefono`. */
class PhoneNumberTest {
    @Test
    fun `quita espacios, guiones, puntos y parentesis y antepone la lada`() {
        assertEquals("+527730000000", toE164(DialCode.MX, "773 000 0000"))
        assertEquals("+527730000000", toE164(DialCode.MX, "(773) 000-00.00"))
        assertEquals("+12025550123", toE164(DialCode.US, "202-555-0123"))
    }

    @Test
    fun `si ya trae mas se toma tal cual y la lada no se usa`() {
        assertEquals("+34612345678", toE164(DialCode.MX, "+34 612 345 678"))
    }

    @Test
    fun `vacio, corto, largo, con letras o con cero inicial no es valido`() {
        assertNull(toE164(DialCode.MX, " - "))
        assertNull(toE164(DialCode.MX, "773"))
        assertNull(toE164(DialCode.MX, "77300000001234567"))
        assertNull(toE164(DialCode.MX, "773 abc 0000"))
        assertNull(toE164(DialCode.MX, "+0527730000000"))
    }
}
