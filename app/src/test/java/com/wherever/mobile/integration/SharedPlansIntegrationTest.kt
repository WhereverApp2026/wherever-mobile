package com.wherever.mobile.integration

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.places.data.PlacesApi
import com.wherever.mobile.feature.plans.data.PlansApi
import com.wherever.mobile.feature.plans.data.PlansRepositoryImpl
import com.wherever.mobile.feature.plans.data.SharedPlansApi
import com.wherever.mobile.feature.plans.data.SharedPlansRepositoryImpl
import com.wherever.mobile.feature.plans.domain.Mobility
import com.wherever.mobile.testing.reply
import com.wherever.mobile.testing.testRetrofit
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout

/** nv-75 (Data): abrir un enlace, unirse y dejar de compartir contra MockWebServer (backend nv-38). */
class SharedPlansIntegrationTest {
    @get:Rule
    val timeout: Timeout = Timeout.seconds(20)

    private val server = MockWebServer()
    private lateinit var shared: SharedPlansRepositoryImpl
    private lateinit var plans: PlansRepositoryImpl

    // Respuesta real de staging (2026-12-04), sin la foto.
    private val view = """{"nombre":"Prueba nv-75","fecha":"2026-12-12T06:00:00Z","personas":2,"movilidad":"auto",
        "costo_por_persona":100,"paradas":[{"lugar":{"id":"n2","slug":"jardin","nombre":"Jardín","categoria":"cafeteria",
        "nivel_precio":1,"precio_promedio":90,"calificacion":{"promedio":4.0,"total_resenas":3},"abierto_ahora":true},
        "llega":"2026-12-12T23:00:00Z","minutos":45},{"lugar":{"id":"n1","slug":"cafe-madero",
        "nombre":"Restaurante Cafe Madero","categoria":"restaurante","nivel_precio":2,"precio_promedio":180,
        "calificacion":{"promedio":4.5,"total_resenas":2},"abierto_ahora":false},"llega":"2026-12-12T22:00:00Z",
        "minutos":60}],"cupo":{"max":12,"ocupados":1},"vence_en":"2026-12-12T05:08:04.545Z"}"""

    @Before
    fun setUp() {
        server.start()
        val retrofit = testRetrofit(server.url("/api/v1/"))
        shared = SharedPlansRepositoryImpl(retrofit.create(SharedPlansApi::class.java))
        plans = PlansRepositoryImpl(retrofit.create(PlansApi::class.java), retrofit.create(PlacesApi::class.java))
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun `abrir manda el codigo en el cuerpo y lee la vista publica en orden`() = runTest {
        server.reply(200, view)

        val plan = (shared.open(CODE) as Result.Success).data

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/planes/compartidos", request.url.encodedPath)
        assertEquals("""{"codigo":"$CODE"}""", request.body?.utf8())
        assertFalse(CODE in request.url.toString())
        assertEquals(Mobility.CAR, plan.mobility)
        assertEquals(listOf("Restaurante Cafe Madero", "Jardín"), plan.stops.map { it.place?.name })
        assertEquals(12, plan.capacity)
        assertEquals(1, plan.taken)
        assertFalse(plan.full)
    }

    @Test
    fun `enlace que ya no sirve es NotFound`() = runTest {
        server.reply(404, """{"codigo":"no_encontrado","mensaje":"enlace no encontrado","campos":[],"traza_id":"t"}""")

        val result = shared.open(CODE) as Result.Failure

        assertTrue(result.error is AppError.NotFound)
    }

    @Test
    fun `unirse manda el codigo en el cuerpo y devuelve el grupo, 410 y 409 se distinguen`() = runTest {
        server.reply(200, """{"id":"g1","plan_id":"p1","mi_rol":"integrante","mi_estado":"confirmado"}""")
        server.reply(410, """{"codigo":"vencido","mensaje":"el enlace venció","campos":[],"traza_id":"t"}""")
        server.reply(409, """{"codigo":"conflicto","mensaje":"sin cupo","campos":[],"traza_id":"t"}""")

        assertEquals(Result.Success("g1"), shared.join(CODE))
        assertTrue((shared.join(CODE) as Result.Failure).error is AppError.Gone)
        assertTrue((shared.join(CODE) as Result.Failure).error is AppError.Conflict)

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/grupos/unirse", request.url.encodedPath)
        assertEquals("""{"codigo":"$CODE"}""", request.body?.utf8())
    }

    @Test
    fun `dejar de compartir es DELETE del enlace del plan`() = runTest {
        server.reply(204)
        server.reply(404, """{"codigo":"no_encontrado","mensaje":"enlace no encontrado","campos":[],"traza_id":"t"}""")

        assertTrue(plans.stopSharing("p1") is Result.Success)
        assertTrue((plans.stopSharing("p1") as Result.Failure).error is AppError.NotFound)

        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/api/v1/planes/p1/compartir", request.url.encodedPath)
    }

    private companion object {
        const val CODE = "Xk3J9qLm2Vt8RbN4pQw7Zc"
    }
}
