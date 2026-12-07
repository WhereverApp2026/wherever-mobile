package com.wherever.mobile.integration

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.places.data.PlaceSocialApi
import com.wherever.mobile.feature.places.data.PlaceSocialRepositoryImpl
import com.wherever.mobile.testing.ApiDoc
import com.wherever.mobile.testing.reply
import com.wherever.mobile.testing.testRetrofit
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout

/** specs/nv-78 (Data): amigos y postales del lugar con el contrato de wherever-backend `docs/endpoints.md`. */
class PlaceSocialIntegrationTest {
    @get:Rule
    val timeout: Timeout = Timeout.seconds(20)

    private val server = MockWebServer()
    private lateinit var repository: PlaceSocialRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        repository = PlaceSocialRepositoryImpl(testRetrofit(server.url("/api/v1/")).create(PlaceSocialApi::class.java))
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun `amigos lee total, hasta tres avatares y degradado`() = runTest {
        server.reply(
            200,
            """{"total":5,"amigos":[{"id":"u1","nombre":"Ana","nombre_usuario":"ana","foto_url":"https://f/1.jpg"},
            {"id":"u2","nombre":"Beto","nombre_usuario":"beto","foto_url":""},
            {"id":"u3","nombre":"Caro","nombre_usuario":"caro"}],"degradado":false}"""
        )

        val friends = (repository.friends("p1") as Result.Success).data

        assertEquals("/api/v1/lugares/p1/amigos", server.takeRequest().url.encodedPath)
        assertEquals(5, friends.total)
        assertEquals(listOf("Ana", "Beto", "Caro"), friends.shown.map { it.name })
        assertEquals("https://f/1.jpg", friends.shown.first().photoUrl)
        assertNull(friends.shown[1].photoUrl)
        assertTrue(friends.visible)
    }

    @Test
    fun `degradado oculta el bloque sin error`() = runTest {
        server.reply(200, """{"total":0,"amigos":[],"degradado":true}""")

        val friends = (repository.friends("p1") as Result.Success).data

        assertTrue(friends.degraded)
        assertFalse(friends.visible)
    }

    @Test
    fun `negocio no publico en amigos es NotFound`() = runTest {
        server.reply(404, ApiDoc.error(404, "no encontrado"))

        assertTrue((repository.friends("x") as Result.Failure).error is AppError.NotFound)
    }

    @Test
    fun `postales manda cursor y limite, lee autor y salta las que no traen imagen`() = runTest {
        server.reply(
            200,
            """{"items":[
              {"id":"c1","imagen_url":"https://img/c1.jpg","estilo":"polaroid","texto":"Qué rico","visibilidad":"publica",
               "estado":"lista","negocio_id":"p1","propia":false,"version":1,"creado_en":"2026-12-01T18:00:00Z",
               "autor":{"id":"u1","nombre_usuario":"ana","foto_url":"https://f/1.jpg"}},
              {"id":"c2","estilo":"clasica","visibilidad":"publica","estado":"lista","autor":{"id":"u2","nombre_usuario":"beto"}}
            ],"siguiente_cursor":"k2"}"""
        )

        val page = (repository.postcards("p1", "k1", 20) as Result.Success).data

        val url = server.takeRequest().url
        assertEquals("/api/v1/lugares/p1/postales", url.encodedPath)
        assertEquals("k1", url.queryParameter("cursor"))
        assertEquals("20", url.queryParameter("limite"))
        assertEquals(listOf("c1"), page.items.map { it.id })
        assertEquals("ana", page.items.single().authorUsername)
        assertEquals("Qué rico", page.items.single().text)
        assertEquals("k2", page.nextCursor)
    }

    @Test
    fun `ultima pagina sin cursor y sin postales`() = runTest {
        server.reply(200, """{"items":[],"siguiente_cursor":"","limite":6}""")

        val page = (repository.postcards("p1", null, 6) as Result.Success).data

        assertNull(server.takeRequest().url.queryParameter("cursor"))
        assertTrue(page.items.isEmpty())
        assertNull(page.nextCursor)
    }
}
