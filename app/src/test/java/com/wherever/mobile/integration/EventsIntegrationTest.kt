package com.wherever.mobile.integration

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.feature.events.data.EventsApi
import com.wherever.mobile.feature.events.data.EventsRepositoryImpl
import com.wherever.mobile.feature.events.domain.EventChange
import com.wherever.mobile.feature.events.domain.NewEvent
import com.wherever.mobile.testing.ApiDoc
import com.wherever.mobile.testing.reply
import com.wherever.mobile.testing.testRetrofit
import java.time.Instant
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout

/** nv-86 (Data): eventos contra el contrato de la API. */
class EventsIntegrationTest {
    @get:Rule
    val timeout: Timeout = Timeout.seconds(20)

    private val server = MockWebServer()
    private lateinit var events: EventsRepositoryImpl

    private fun body(id: String = "e1", business: String = "n1", state: String = "publicado", version: Int = 2) =
        """{"id":"$id","titulo":"Jazz","tipo":"evento","negocio_id":"$business","ubicacion":{"lat":19.4,"lng":-99.1},
        "direccion":"Juárez 12","inicio":"2026-11-28T02:00:00Z","fin":"2026-11-28T04:00:00Z","precio":15000,
        "estado":"$state","version":$version,"creado_en":"2026-11-20T18:00:00Z"}"""

    @Before
    fun setUp() {
        server.start()
        events = EventsRepositoryImpl(testRetrofit(server.url("/api/v1/")).create(EventsApi::class.java))
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun `lista solo los del negocio`() = runTest {
        server.reply(200, """{"items":[${body()},${body("e2", "otro")}],"siguiente_cursor":null}""")
        val list = (events.upcoming("n1", GeoPoint(19.4, -99.1)) as Result.Success).data
        assertEquals("e1", list.single().id)
        val url = server.takeRequest().url
        assertEquals("/api/v1/eventos", url.encodedPath)
        assertEquals("30", url.queryParameter("dias"))
    }

    @Test
    fun `crea, edita solo lo que cambio, cancela y borra con If-Match`() = runTest {
        server.reply(201, body(version = 1))
        server.reply(200, body())
        server.reply(200, body(state = "cancelado", version = 3))
        server.reply(204)
        val start = Instant.parse("2026-11-28T02:00:00Z")
        val new =
            NewEvent("n1", "Jazz", "", GeoPoint(19.4, -99.1), "Juárez 12", start, start.plusSeconds(7200), 0, null)
        val created = (events.create(new) as Result.Success).data
        val edited = (events.update(created, EventChange(priceCents = 15_000)) as Result.Success).data
        val cancelled = (events.cancel(edited) as Result.Success).data
        assertTrue(cancelled.cancelled)
        assertTrue(events.delete(cancelled) is Result.Success)

        assertEquals(
            """{"titulo":"Jazz","tipo":"evento","negocio_id":"n1","ubicacion":{"lat":19.4,"lng":-99.1},""" +
                """"direccion":"Juárez 12","inicio":"2026-11-28T02:00:00Z","fin":"2026-11-28T04:00:00Z","precio":0}""",
            server.takeRequest().body?.utf8()
        )
        val patch = server.takeRequest()
        assertEquals("\"1\"", patch.headers["If-Match"])
        assertEquals("""{"precio":15000}""", patch.body?.utf8())
        assertEquals("""{"estado":"cancelado"}""", server.takeRequest().body?.utf8())
        val delete = server.takeRequest()
        assertEquals("DELETE", delete.method)
        assertEquals("\"3\"", delete.headers["If-Match"])
    }

    @Test
    fun `un evento que ya no se ve es 404`() = runTest {
        server.reply(404, ApiDoc.error(404, "evento no encontrado"))
        assertTrue((events.detail("e1") as Result.Failure).error is AppError.NotFound)
        assertEquals("/api/v1/eventos/e1", server.takeRequest().url.encodedPath)
    }
}
