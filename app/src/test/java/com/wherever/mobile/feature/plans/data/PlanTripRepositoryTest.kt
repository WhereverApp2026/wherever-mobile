package com.wherever.mobile.feature.plans.data

import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.core.network.RedactedLoggingInterceptor
import com.wherever.mobile.feature.plans.domain.TravelMode
import com.wherever.mobile.feature.plans.domain.trip
import com.wherever.mobile.testing.testRetrofit
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.test.runTest
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * nv-94 (D-94a, datos y seguridad): el recorrido pide sus tramos a `GET /geo/ruta` a la vez y los une en orden;
 * un 429 en un tramo es error del recorrido; ninguna coordenada queda en el log.
 */
class PlanTripRepositoryTest {
    private val server = MockWebServer()
    private val logs = mutableListOf<String>()
    private lateinit var repository: DirectionsRepositoryImpl
    private val you = GeoPoint(20.058899, -99.335176)
    private val first = GeoPoint(20.057133, -99.337210)
    private val second = GeoPoint(20.055412, -99.340301)
    private val third = GeoPoint(20.051700, -99.341700)

    @Before
    fun setUp() {
        server.start()
        val client = OkHttpClient.Builder().addInterceptor(RedactedLoggingInterceptor { logs += it }).build()
        repository = DirectionsRepositoryImpl(testRetrofit(server.url("/"), client).create(DirectionsApi::class.java))
    }

    @After
    fun tearDown() = server.close()

    /** Un tramo por destino; la distancia dice cuál es para comprobar el orden. */
    private fun legBody(to: String?) = when (to) {
        "20.05713,-99.33721" -> leg(300)
        "20.05541,-99.34030" -> leg(500)
        else -> leg(700)
    }

    private fun leg(meters: Int) = """{"fuente":"ors","modo":"a_pie","distancia_m":$meters,"duracion_s":${meters / 2},
        "geometria":[[20.0589,-99.3352],[20.0571,-99.3372]],"pasos":[]}"""

    @Test
    fun `los tres tramos van a la vez y se unen en orden`() = runTest {
        val arrived = CountDownLatch(3)
        val together = AtomicBoolean(true)
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                arrived.countDown()
                // Si se pidieran uno tras otro, el primero esperaría aquí a los demás sin que lleguen.
                if (!arrived.await(5, TimeUnit.SECONDS)) together.set(false)
                return MockResponse.Builder().code(200).body(legBody(request.url.queryParameter("hasta"))).build()
            }
        }

        val trip = (repository.trip(listOf(you, first, second, third), TravelMode.WALK) as Result.Success).data

        assertTrue(together.get())
        assertEquals(listOf(300, 500, 700), trip.legs.map { it.meters })
        assertEquals(1500, trip.meters)
        val asked = List(3) { server.takeRequest(5, TimeUnit.SECONDS)!!.url }
        assertTrue(asked.all { it.encodedPath == "/geo/ruta" && it.queryParameter("modo") == "a_pie" })
        assertEquals(
            setOf(
                "20.05890,-99.33518" to "20.05713,-99.33721",
                "20.05713,-99.33721" to "20.05541,-99.34030",
                "20.05541,-99.34030" to "20.05170,-99.34170"
            ),
            asked.map { it.queryParameter("desde") to it.queryParameter("hasta") }.toSet()
        )
    }

    @Test
    fun `un tramo con 429 deja el recorrido en error`() = runTest {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                if (request.url.queryParameter("hasta") == "20.05541,-99.34030") {
                    MockResponse.Builder().code(429)
                        .body("""{"codigo":"demasiadas_peticiones","mensaje":"Espera un momento"}""").build()
                } else {
                    MockResponse.Builder().code(200).body(legBody(request.url.queryParameter("hasta"))).build()
                }
        }

        val result = repository.trip(listOf(you, first, second, third), TravelMode.WALK)

        assertTrue(result is Result.Failure)
    }

    @Test
    fun `Security ninguna coordenada del recorrido queda en el log`() = runTest {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                MockResponse.Builder().code(200).body(legBody(request.url.queryParameter("hasta"))).build()
        }

        repository.trip(listOf(you, first, second, third), TravelMode.WALK)

        assertTrue(logs.isNotEmpty())
        listOf("20.058", "99.335", "20.057", "99.337", "20.055", "99.340", "20.051", "99.341").forEach { digits ->
            assertFalse("$digits en el log", logs.any { it.contains(digits) })
        }
    }
}
