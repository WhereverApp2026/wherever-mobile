package com.wherever.mobile.integration

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.business.data.BusinessMenuApi
import com.wherever.mobile.feature.business.data.BusinessMenuRepositoryImpl
import com.wherever.mobile.feature.business.domain.NewDish
import com.wherever.mobile.feature.places.data.PlacesApi
import com.wherever.mobile.feature.places.data.PlacesRepositoryImpl
import com.wherever.mobile.testing.ApiDoc
import com.wherever.mobile.testing.reply
import com.wherever.mobile.testing.testRetrofit
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout

/** nv-85 (Data): menú público y alta de platillos contra el contrato de la API. */
class BusinessMenuIntegrationTest {
    @get:Rule
    val timeout: Timeout = Timeout.seconds(20)

    private val server = MockWebServer()
    private lateinit var menu: BusinessMenuRepositoryImpl
    private lateinit var places: PlacesRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val retrofit = testRetrofit(server.url("/api/v1/"))
        menu = BusinessMenuRepositoryImpl(retrofit.create(BusinessMenuApi::class.java))
        places = PlacesRepositoryImpl(retrofit.create(PlacesApi::class.java))
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun `lee el menu con foto, etiquetas y centavos`() = runTest {
        server.reply(
            200,
            """{"secciones":[{"nombre":"Café","platillos":[{"id":"d1","nombre":"Latte","descripcion":"Doble",
            "precio":62.5,"etiquetas":["vegetariano"],"foto_url":"https://img/1.jpg"},
            {"id":"d2","nombre":"Té","descripcion":"","precio":40,"etiquetas":[],"foto_url":null}]}]}"""
        )
        val section = (places.menu("n1") as Result.Success).data.single()
        assertEquals(62.5, section.items.first().price, 0.0)
        assertEquals(listOf("vegetariano"), section.items.first().tags)
        assertNull(section.items.last().photoUrl)
        assertEquals("/api/v1/lugares/n1/menu", server.takeRequest().url.encodedPath)
    }

    @Test
    fun `da de alta un platillo y el tope de 200 llega como conflicto`() = runTest {
        server.reply(201, """{"id":"d1","version":1}""")
        server.reply(409, ApiDoc.error(409, "limite_menu"))
        val dish = NewDish(" Café ", "Latte", "", 62.0, listOf("picante"), imageId = null)
        assertTrue(menu.create("n1", dish) is Result.Success)
        val request = server.takeRequest()
        assertEquals("/api/v1/negocios/n1/menu", request.url.encodedPath)
        assertEquals(
            """{"seccion":"Café","nombre":"Latte","descripcion":"","precio":62.0,"etiquetas":["picante"]}""",
            request.body?.utf8()
        )
        assertTrue((menu.create("n1", dish) as Result.Failure).error is AppError.Conflict)
    }
}
