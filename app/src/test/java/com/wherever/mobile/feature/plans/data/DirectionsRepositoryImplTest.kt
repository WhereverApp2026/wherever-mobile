package com.wherever.mobile.feature.plans.data

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.core.network.RedactedLoggingInterceptor
import com.wherever.mobile.feature.plans.domain.Maneuver
import com.wherever.mobile.feature.plans.domain.TravelMode
import com.wherever.mobile.testing.testRetrofit
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** nv-30 (D-30k, datos y seguridad): `GET /geo/ruta` de ORS o estimada; ninguna coordenada en el log. */
class DirectionsRepositoryImplTest {
    private val server = MockWebServer()
    private val logs = mutableListOf<String>()
    private lateinit var repository: DirectionsRepositoryImpl
    private val from = GeoPoint(20.058899, -99.335176)
    private val to = GeoPoint(20.057133, -99.337210)

    @Before
    fun setUp() {
        server.start()
        val client = OkHttpClient.Builder().addInterceptor(RedactedLoggingInterceptor { logs += it }).build()
        repository = DirectionsRepositoryImpl(testRetrofit(server.url("/"), client).create(DirectionsApi::class.java))
    }

    @After
    fun tearDown() = server.close()

    private fun enqueue(code: Int, body: String) = server.enqueue(MockResponse.Builder().code(code).body(body).build())

    @Test
    fun `ruta de ORS con pasos, maniobras y geometria lat lng`() = runTest {
        enqueue(
            200,
            """{"fuente":"ors","modo":"a_pie","distancia_m":650,"duracion_s":480,
            "geometria":[[20.0589,-99.3352],[20.0580,-99.3360],[20.0571,-99.3372]],
            "pasos":[{"instruccion":"Gire a la derecha por Calle Juárez","distancia_m":300,"duracion_s":230,
            "maniobra":"derecha","punto":[20.058,-99.336]},
            {"instruccion":"Llegó","distancia_m":0,"duracion_s":0,"maniobra":"nueva","punto":[20.0571,-99.3372]}]}"""
        )

        val route = (repository.route(from, to, TravelMode.WALK) as Result.Success).data

        val request = server.takeRequest(5, TimeUnit.SECONDS)!!
        assertEquals("/geo/ruta", request.url.encodedPath)
        assertEquals("20.05890,-99.33518", request.url.queryParameter("desde"))
        assertEquals("20.05713,-99.33721", request.url.queryParameter("hasta"))
        assertEquals("a_pie", request.url.queryParameter("modo"))
        assertFalse(route.estimated)
        assertEquals(650, route.meters)
        assertEquals(3, route.path.size)
        assertEquals(20.0589, route.path.first().lat, 0.0)
        assertEquals(-99.3352, route.path.first().lng, 0.0)
        assertEquals(Maneuver.RIGHT, route.steps.first().maneuver)
        assertEquals(Maneuver.STRAIGHT, route.steps.last().maneuver)
        assertEquals(20.058, route.steps.first().start!!.lat, 0.0)
    }

    @Test
    fun `transporte publico llega estimada y sin pasos`() = runTest {
        enqueue(
            200,
            """{"fuente":"estimada","modo":"transporte_publico","distancia_m":376,"duracion_s":301,
            "geometria":[[20.0589,-99.3352],[20.0571,-99.3372]],"pasos":[]}"""
        )

        val route = (repository.route(from, to, TravelMode.TRANSIT) as Result.Success).data

        assertEquals("transporte_publico", server.takeRequest(5, TimeUnit.SECONDS)!!.url.queryParameter("modo"))
        assertTrue(route.estimated)
        assertEquals(TravelMode.TRANSIT, route.mode)
        assertTrue(route.steps.isEmpty())
        assertEquals(2, route.path.size)
    }

    @Test
    fun `422 y 429 son errores de la app`() = runTest {
        enqueue(
            422,
            """{"codigo":"validacion","mensaje":"datos inválidos","campos":[{"campo":"hasta","mensaje":"no es válido"}],
            "traza_id":"t"}"""
        )
        server.enqueue(MockResponse.Builder().code(429).addHeader("Retry-After", "60").body("{}").build())

        assertTrue((repository.route(from, to, TravelMode.CAR) as Result.Failure).error is AppError.Validation)
        assertTrue(repository.route(from, to, TravelMode.CAR) is Result.Failure)
    }

    @Test
    fun `las coordenadas no salen en el log`() = runTest {
        enqueue(
            200,
            """{"fuente":"estimada","modo":"a_pie","distancia_m":1,"duracion_s":1,"geometria":[],"pasos":[]}"""
        )

        repository.route(from, to, TravelMode.WALK)

        server.takeRequest(5, TimeUnit.SECONDS)
        assertTrue(logs.isNotEmpty())
        logs.forEach { line ->
            assertFalse(line.contains("20.05"))
            assertFalse(line.contains("99.33"))
        }
    }
}
