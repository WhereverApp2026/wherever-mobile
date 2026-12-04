package com.wherever.mobile.feature.business.data

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.DispatcherProvider
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.business.domain.ChargeFilter
import com.wherever.mobile.feature.business.domain.ChargeStatus
import com.wherever.mobile.feature.business.domain.Crowd
import com.wherever.mobile.feature.business.domain.SeatsOverride
import com.wherever.mobile.testing.testRetrofit
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** nv-73 (datos): cupo por hora con If-Match, cobros con filtros, documentos e insignia SVG en Descargas. */
class BusinessOpsRepositoryImplTest {
    private val server = MockWebServer()
    private val saved = mutableMapOf<String, Pair<String, ByteArray>>()
    private val saver = ReportSaver { name, mime, input ->
        saved[name] = mime to ByteArrayOutputStream().also { input.copyTo(it) }.toByteArray()
        true
    }
    private val dispatchers = object : DispatcherProvider {
        override val io: CoroutineDispatcher = Dispatchers.Unconfined
    }
    private lateinit var repository: BusinessOpsRepositoryImpl

    private val gridJson = """
        {"negocio_id":"n1","capacidad_por_horario":12,"turno_minutos":60,"version":3,
        "dias":[{"dia":6,"horas":[{"hora":"13:00","lugares":12,"afluencia":"pico"},
        {"hora":"14:00","lugares":0,"afluencia":null}]},{"dia":0,"horas":[]}]}
    """.trimIndent()

    @Before
    fun setUp() {
        server.start()
        repository = BusinessOpsRepositoryImpl(
            testRetrofit(server.url("/")).create(BusinessOpsApi::class.java),
            saver,
            dispatchers
        )
    }

    @After
    fun tearDown() = server.close()

    private fun enqueue(code: Int, body: String) = server.enqueue(MockResponse.Builder().code(code).body(body).build())

    @Test
    fun `cupo por hora se lee por dia con su afluencia`() = runTest {
        enqueue(200, gridJson)

        val grid = (repository.hourlyCapacity("n1") as Result.Success).data

        assertEquals("/negocios/n1/cupo", server.takeRequest(5, TimeUnit.SECONDS)!!.url.encodedPath)
        assertEquals(12, grid.general)
        assertEquals(3L, grid.version)
        assertEquals(Crowd.PEAK, grid.days[6]?.first()?.crowd)
        assertNull(grid.days[6]?.last()?.crowd)
        assertEquals(emptyList<Any>(), grid.days[0])
    }

    @Test
    fun `guardar el cupo manda If-Match con la version y la lista completa`() = runTest {
        enqueue(200, gridJson.replace("\"version\":3", "\"version\":4"))

        val result = repository.saveHourlyCapacity("n1", 3, listOf(SeatsOverride(6, "14:00", 0)))

        val request = server.takeRequest(5, TimeUnit.SECONDS)!!
        assertEquals("PUT", request.method)
        assertEquals("\"3\"", request.headers["If-Match"])
        assertEquals("""{"cupo_por_hora":[{"dia":6,"hora":"14:00","lugares":0}]}""", request.body?.utf8())
        assertEquals(4L, (result as Result.Success).data.version)
    }

    @Test
    fun `cupo cambiado en otro lado es 409`() = runTest {
        enqueue(409, """{"detail":"version"}""")
        val result = repository.saveHourlyCapacity("n1", 3, emptyList())
        assertTrue((result as Result.Failure).error is AppError.Conflict)
    }

    @Test
    fun `cobros manda filtros y cursor y lee montos, tarjeta y totales`() = runTest {
        enqueue(
            200,
            """
            {"items":[{"pago_id":"p1","reserva_id":"r1","fecha_reserva":"2026-10-17T21:00:00Z",
            "fecha_cobro":"2026-10-17T20:00:00Z","anticipo":6000,"reembolsos":3000,"comision":600,"neto":2400,
            "estado":"reembolsado_parcial","tarjeta":{"marca":"visa","ultimos4":"4242"}},
            {"pago_id":"p2","anticipo":6000,"estado":"nuevo_estado"}],
            "siguiente_cursor":"c2","limite":20,
            "totales":{"pagos":1,"anticipo":6000,"reembolsos":3000,"comision":600,"neto":2400}}
            """.trimIndent()
        )

        val filter = ChargeFilter(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 17), ChargeStatus.PAID)
        val page = (repository.charges("n1", filter, "c1") as Result.Success).data

        val request = server.takeRequest(5, TimeUnit.SECONDS)!!
        assertEquals("/negocios/n1/cobros", request.url.encodedPath)
        assertEquals("c1", request.url.queryParameter("cursor"))
        assertEquals("20", request.url.queryParameter("limite"))
        assertEquals("2026-10-01", request.url.queryParameter("desde"))
        assertEquals("2026-10-17", request.url.queryParameter("hasta"))
        assertEquals("aprobado", request.url.queryParameter("estado"))
        val first = page.items.first()
        assertEquals(ChargeStatus.PARTLY_REFUNDED, first.status)
        assertEquals(3_000L, first.refunds)
        assertEquals("4242", first.cardLast4)
        assertNull("un estado nuevo no rompe la lista", page.items.last().status)
        assertNull(page.items.last().cardLast4)
        assertEquals("c2", page.nextCursor)
        assertEquals(2_400L, page.totals?.net)
    }

    @Test
    fun `documentos solo con metadatos`() = runTest {
        enqueue(
            200,
            """
            {"items":[{"tipo":"ine_frente","subido_en":"2026-10-01T10:00:00Z","estado":"vigente"},
            {"tipo":"cuenta_deposito","subido_en":"2026-10-02T10:00:00Z","estado":"sustituido",
            "borrar_despues_de":"2026-12-01T10:00:00Z"}]}
            """.trimIndent()
        )

        val docs = (repository.documents("n1") as Result.Success).data

        assertEquals("/negocios/n1/documentos", server.takeRequest(5, TimeUnit.SECONDS)!!.url.encodedPath)
        assertEquals(listOf(true, false), docs.map { it.current })
        assertEquals("2026-12-01T10:00:00Z", docs.last().deleteAfter.toString())
    }

    @Test
    fun `la insignia se guarda como SVG y sin sello es 404`() = runTest {
        enqueue(200, "<svg/>")
        val result = repository.downloadSealBadge("n1")

        val request = server.takeRequest(5, TimeUnit.SECONDS)!!
        assertEquals("/negocios/n1/sello/insignia", request.url.encodedPath)
        assertEquals("svg", request.url.queryParameter("formato"))
        assertEquals("wherever-sello.svg", (result as Result.Success).data)
        assertEquals(MIME_SVG, saved["wherever-sello.svg"]?.first)
        assertEquals("<svg/>", saved["wherever-sello.svg"]?.second?.decodeToString())

        enqueue(404, """{"detail":"el negocio no tiene el Sello de Excelencia"}""")
        assertTrue((repository.downloadSealBadge("n1") as Result.Failure).error is AppError.NotFound)
    }
}
