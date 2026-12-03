package com.wherever.mobile.integration

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.security.SessionTokens
import com.wherever.mobile.feature.places.data.SemanticSearchApi
import com.wherever.mobile.feature.places.data.SemanticSearchRepositoryImpl
import com.wherever.mobile.feature.places.domain.SEMANTIC_MAX_CHARS
import com.wherever.mobile.feature.places.domain.SemanticSource
import com.wherever.mobile.testing.FakeTokenStore
import com.wherever.mobile.testing.RealNetwork
import com.wherever.mobile.testing.reply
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

/** nv-89 (Data): `GET /lugares/semantica` (backend nv-51) con MockWebServer. */
class SemanticSearchIntegrationTest {
    @get:Rule
    val timeout: Timeout = Timeout.seconds(20)

    private val server = MockWebServer()
    private lateinit var repository: SemanticSearchRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val tokens = FakeTokenStore(SessionTokens("acceso", "refresh", "2026-12-02T15:15:00Z"))
        repository = SemanticSearchRepositoryImpl(
            RealNetwork(server, tokens).retrofit.create(SemanticSearchApi::class.java)
        )
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun `fuente semantica con afinidad y ubicacion`() = runTest {
        server.reply(
            200,
            """{"fuente":"semantica","items":[{"id":"n1","nombre":"Café Tizne","categoria":"cafeteria",""" +
                """"nivel_precio":1,"precio_promedio":90,"calificacion":{"promedio":4.5,"total_resenas":3},""" +
                """"foto_portada":"","ubicacion":{"lat":20.05,"lng":-99.34},"abierto_ahora":true,"afinidad":0.87}]}"""
        )
        val result = (repository.search("  un lugar tranquilo con café  ") as Result.Success).data

        val request = server.takeRequest()
        assertEquals("/api/v1/lugares/semantica", request.url.encodedPath)
        assertEquals("un lugar tranquilo con café", request.url.queryParameter("q"))
        assertEquals("10", request.url.queryParameter("limite"))
        assertEquals(SemanticSource.MEANING, result.source)
        val place = result.places.single()
        assertEquals(0.87, place.affinity!!, 0.0)
        assertEquals("Café Tizne", place.place.name)
        assertNull(place.place.coverUrl)
        assertNull(place.place.distanceMeters)
        assertEquals(20.05, place.place.location!!.lat, 0.0)
    }

    @Test
    fun `fuente de reglas trae aviso y sin afinidad`() = runTest {
        server.reply(
            200,
            """{"fuente":"reglas","aviso":"Búsqueda por palabras clave","items":[{"id":"n2","nombre":"Tacos"}]}"""
        )
        val result = (repository.search("tacos") as Result.Success).data

        assertEquals(SemanticSource.RULES, result.source)
        assertEquals("Búsqueda por palabras clave", result.notice)
        assertNull(result.places.single().affinity)
    }

    @Test
    fun `texto de mas de 200 caracteres se recorta`() = runTest {
        server.reply(200, """{"fuente":"semantica","items":[]}""")
        repository.search("a".repeat(SEMANTIC_MAX_CHARS + 50))

        assertEquals(SEMANTIC_MAX_CHARS, server.takeRequest().url.queryParameter("q")!!.length)
    }

    @Test
    fun `429 es limite de peticiones`() = runTest {
        server.reply(
            429,
            """{"codigo":"demasiadas_peticiones","mensaje":"demasiadas peticiones","campos":[]}""",
            "Retry-After" to "30"
        )
        val result = repository.search("café")

        assertTrue((result as Result.Failure).error is AppError.RateLimited)
    }
}
