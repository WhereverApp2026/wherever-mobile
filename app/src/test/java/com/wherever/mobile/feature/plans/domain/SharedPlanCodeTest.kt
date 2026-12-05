package com.wherever.mobile.feature.plans.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** nv-75 (Unit): solo se abre un enlace de plan nuestro con un código bien formado. */
class SharedPlanCodeTest {
    private val host = "api.wherever.test"
    private val code = "Xk3J9qLm2Vt8RbN4pQw7Zc"

    @Test
    fun `el enlace web de la API da el codigo del fragmento`() {
        assertEquals(code, sharedPlanCode("https://$host/plan#codigo=$code", host))
        assertEquals(code, sharedPlanCode("https://API.Wherever.test/plan/#codigo=$code", host))
    }

    @Test
    fun `el esquema de la app acepta ruta o fragmento`() {
        assertEquals(code, sharedPlanCode("wherever://plan/$code", host))
        assertEquals(code, sharedPlanCode("wherever://plan#codigo=$code", host))
    }

    @Test
    fun `otro host, otra ruta o sin https se ignoran`() {
        assertNull(sharedPlanCode("https://otro.example.com/plan#codigo=$code", host))
        assertNull(sharedPlanCode("https://$host.evil.com/plan#codigo=$code", host))
        assertNull(sharedPlanCode("https://$host/planes#codigo=$code", host))
        assertNull(sharedPlanCode("http://$host/plan#codigo=$code", host))
        assertNull(sharedPlanCode("wherever://checkin/$code", host))
        assertNull(sharedPlanCode("javascript://plan/$code", host))
    }

    @Test
    fun `vacio, sin codigo o con caracteres raros no abre nada`() {
        assertNull(sharedPlanCode(null, host))
        assertNull(sharedPlanCode("", host))
        assertNull(sharedPlanCode("https://$host/plan", host))
        assertNull(sharedPlanCode("https://$host/plan#codigo=", host))
        assertNull(sharedPlanCode("https://$host/plan#otro=$code", host))
        assertNull(sharedPlanCode("wherever://plan/abc", host))
        assertNull(sharedPlanCode("wherever://plan/$code%2F..%2Fadmin", host))
        assertNull(sharedPlanCode("https://$host/plan#codigo=$code&x=1", host))
        assertNull(sharedPlanCode("no es un enlace", host))
    }
}
