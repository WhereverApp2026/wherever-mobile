package com.wherever.mobile.feature.business.data

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.network.RedactedLoggingInterceptor
import com.wherever.mobile.feature.business.domain.CapacityConfig
import com.wherever.mobile.feature.business.domain.CouponRedemption
import com.wherever.mobile.feature.business.domain.CouponType
import com.wherever.mobile.feature.business.domain.NewCoupon
import com.wherever.mobile.feature.business.domain.RedemptionRejection
import com.wherever.mobile.testing.sampleCoupon
import com.wherever.mobile.testing.testRetrofit
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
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

/** nv-37 (datos y seguridad): POST cupones, PATCH y PUT con If-Match y nada del cupón en el log. */
class BusinessCouponsRepositoryImplTest {
    private val server = MockWebServer()
    private val logs = mutableListOf<String>()
    private lateinit var repository: BusinessCouponsRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val client = OkHttpClient.Builder().addInterceptor(RedactedLoggingInterceptor { logs += it }).build()
        repository = BusinessCouponsRepositoryImpl(
            testRetrofit(server.url("/"), client).create(BusinessCouponsApi::class.java)
        )
    }

    @After
    fun tearDown() = server.close()

    private fun enqueue(code: Int, body: String) = server.enqueue(MockResponse.Builder().code(code).body(body).build())

    private val couponJson = """{"id":"c9","titulo":"Café secreto","tipo":"monto","valor":5000,"estado":"activo",
        "limite_usos":50,"usos_actuales":0,"version":1}"""

    private fun newCoupon(type: CouponType, value: Long?) = NewCoupon(
        title = " Café secreto ",
        type = type,
        value = value,
        conditions = null,
        start = OffsetDateTime.parse("2026-10-17T12:00:00-06:00"),
        end = OffsetDateTime.parse("2026-11-16T23:59:59-06:00"),
        days = listOf(4, 1),
        hoursFrom = LocalTime.of(12, 0),
        hoursTo = LocalTime.of(19, 0),
        usageLimit = 50
    )

    @Test
    fun `crear manda monto en centavos, dias ordenados y horas`() = runTest {
        enqueue(201, couponJson)

        val coupon = (repository.create("n1", newCoupon(CouponType.AMOUNT, 5_000)) as Result.Success).data

        val request = server.takeRequest(5, TimeUnit.SECONDS)!!
        val body = request.body!!.utf8()
        assertEquals("/negocios/n1/cupones", request.url.encodedPath)
        assertTrue(body.contains("\"titulo\":\"Café secreto\""))
        assertTrue(body.contains("\"tipo\":\"monto\""))
        assertTrue(body.contains("\"valor\":5000"))
        assertTrue(body.contains("\"dias_validos\":[1,4]"))
        assertTrue(body.contains("\"horas_validas\":{\"desde\":\"12:00\",\"hasta\":\"19:00\"}"))
        assertTrue(body.contains("\"vigencia_fin\":\"2026-11-16T23:59:59-06:00\""))
        assertEquals(50, coupon.usageLimit)
    }

    @Test
    fun `2x1 no manda valor`() = runTest {
        enqueue(201, couponJson)

        repository.create("n1", newCoupon(CouponType.TWO_FOR_ONE, 5_000))

        assertFalse(server.takeRequest(5, TimeUnit.SECONDS)!!.body!!.utf8().contains("valor"))
    }

    @Test
    fun `pausar usa If-Match y 409 con canjes es conflicto`() = runTest {
        enqueue(200, couponJson.replace("activo", "pausado"))
        enqueue(409, """{"codigo":"con_canjes","mensaje":"con canjes","campos":[],"traza_id":"t"}""")

        repository.setActive("n1", sampleCoupon(version = 7), active = false)
        val again = repository.setActive("n1", sampleCoupon(version = 7), active = true)

        val request = server.takeRequest(5, TimeUnit.SECONDS)!!
        assertEquals("PATCH", request.method)
        assertEquals("\"7\"", request.headers["If-Match"])
        assertEquals("""{"estado":"pausado"}""", request.body!!.utf8())
        assertTrue((again as Result.Failure).error is AppError.Conflict)
    }

    @Test
    fun `guardar el cupo conserva los demas campos y manda If-Match`() = runTest {
        enqueue(
            200,
            """{"items":[{"id":"n1","version":3,"reservas_config":{"acepta_reservas":true,"capacidad_por_horario":12,
            "duracion_turno_min":60,"anticipo":{"tipo":"fijo","valor":0},"politica_cancelacion":"flexible",
            "confirmacion":"automatica","permite_cambios":true}}]}"""
        )
        enqueue(
            200,
            """{"reservas_config":{"capacidad_por_horario":20,"duracion_turno_min":45},"version":4}"""
        )
        enqueue(422, """{"codigo":"cobros_no_activos","mensaje":"activa tus cobros","campos":[],"traza_id":"t"}""")

        val config = (repository.capacity("n1") as Result.Success).data
        val saved = (repository.saveCapacity("n1", CapacityConfig(20, 45, config.version)) as Result.Success).data
        val refused = repository.saveCapacity("n1", saved)

        server.takeRequest(5, TimeUnit.SECONDS)
        val put = server.takeRequest(5, TimeUnit.SECONDS)!!
        val body = put.body!!.utf8()
        assertEquals("PUT", put.method)
        assertEquals("\"3\"", put.headers["If-Match"])
        assertTrue(body.contains("\"capacidad_por_horario\":20"))
        assertTrue(body.contains("\"duracion_turno_min\":45"))
        assertTrue(body.contains("\"politica_cancelacion\":\"flexible\""))
        assertTrue(body.contains("\"acepta_reservas\":true"))
        assertEquals(4L, saved.version)
        assertTrue((refused as Result.Failure).error is AppError.Validation)
    }

    /** nv-61: recién aprobado, sin `reservas_config`; el primer guardado manda los tres campos y las activa. */
    @Test
    fun `sin reservas configuradas el primer guardado las activa con cupo y turno`() = runTest {
        enqueue(200, """{"items":[{"id":"n1","version":3}]}""")
        enqueue(
            200,
            """{"reservas_config":{"acepta_reservas":true,"capacidad_por_horario":10,""" +
                """"duracion_turno_min":60},"version":4}"""
        )

        val config = (repository.capacity("n1") as Result.Success).data
        assertEquals(CapacityConfig(0, 0, 3, configured = false), config)
        val saved = (repository.saveCapacity("n1", config.copy(capacity = 10, turnMinutes = 60)) as Result.Success).data

        server.takeRequest(5, TimeUnit.SECONDS)
        val body = server.takeRequest(5, TimeUnit.SECONDS)!!.body!!.utf8()
        assertTrue(body, body.contains("\"acepta_reservas\":true"))
        assertTrue(body.contains("\"capacidad_por_horario\":10"))
        assertTrue(body.contains("\"duracion_turno_min\":60"))
        // D-61b: el PUT exige la configuración completa; la primera vez van valores neutros.
        assertTrue(body, body.contains("\"anticipo\":{\"tipo\":\"fijo\",\"valor\":0}"))
        assertTrue(body.contains("\"politica_cancelacion\":\"flexible\""))
        assertTrue(body.contains("\"confirmacion\":\"automatica\""))
        assertTrue(body.contains("\"permite_cambios\":true"))
        assertTrue(saved.configured)
        assertEquals(4L, saved.version)
    }

    @Test
    fun `con las reservas apagadas guardar el cupo no las enciende`() = runTest {
        enqueue(
            200,
            """{"items":[{"id":"n1","version":3,"reservas_config":{"acepta_reservas":false,"capacidad_por_horario":12,
            "duracion_turno_min":60}}]}"""
        )
        enqueue(200, """{"reservas_config":{"acepta_reservas":false,"capacidad_por_horario":15},"version":4}""")

        val config = (repository.capacity("n1") as Result.Success).data
        repository.saveCapacity("n1", config.copy(capacity = 15))

        server.takeRequest(5, TimeUnit.SECONDS)
        val body = server.takeRequest(5, TimeUnit.SECONDS)!!.body!!.utf8()
        assertTrue(body, body.contains("\"acepta_reservas\":false"))
    }

    /**
     * nv-66: el anticipo de 55 va por persona; la app lo maneja en centavos y la API en pesos (D-66c:
     * `CalcularAnticipo` multiplica `valor` por 100). Apagado, fijo en 0. Se lee de `reservas_config`.
     */
    @Test
    fun `el anticipo va por persona en pesos y apagado va fijo en 0`() = runTest {
        enqueue(
            200,
            """{"items":[{"id":"n1","version":3,"reservas_config":{"acepta_reservas":true,"capacidad_por_horario":12,
            "duracion_turno_min":60,"anticipo":{"tipo":"por_persona","valor":30}}}]}"""
        )
        enqueue(200, """{"version":4}""")
        enqueue(200, """{"version":5}""")

        val config = (repository.capacity("n1") as Result.Success).data
        assertEquals(3_000L, config.depositPerPerson)
        val saved = (repository.saveCapacity("n1", config.copy(depositPerPerson = 4_000)) as Result.Success).data
        assertEquals(4_000L, saved.depositPerPerson)
        repository.saveCapacity("n1", saved.copy(depositPerPerson = 0))

        server.takeRequest(5, TimeUnit.SECONDS)
        val on = server.takeRequest(5, TimeUnit.SECONDS)!!.body!!.utf8()
        val off = server.takeRequest(5, TimeUnit.SECONDS)!!.body!!.utf8()
        assertTrue(on, on.contains("\"anticipo\":{\"tipo\":\"por_persona\",\"valor\":40}"))
        assertTrue(off, off.contains("\"anticipo\":{\"tipo\":\"fijo\",\"valor\":0}"))
    }

    @Test
    fun `un anticipo fijo o en porcentaje no se lee como por persona`() = runTest {
        enqueue(
            200,
            """{"items":[{"id":"n1","version":3,"reservas_config":{"capacidad_por_horario":12,
            "duracion_turno_min":60,"anticipo":{"tipo":"porcentaje","valor":20}}}]}"""
        )

        assertEquals(0L, (repository.capacity("n1") as Result.Success).data.depositPerPerson)
    }

    /** nv-67 (D-67b): la API manda el turno en UTC; 55 lo muestra en la hora de la Ciudad de México. */
    @Test
    fun `los turnos de disponibilidad salen en HH mm de la Ciudad de Mexico`() = runTest {
        enqueue(
            200,
            """{"horarios":[{"hora":"2026-12-02T00:00:00Z","disponible":true,"lugares_libres":10},
            {"hora":"13:00","disponible":false,"lugares_libres":0}]}"""
        )

        val slots = (repository.availability("n1", LocalDate.of(2026, 12, 1)) as Result.Success).data

        assertEquals(listOf("18:00", "13:00"), slots.map { it.hour })
        assertEquals(10, slots.first().free)
    }

    /** nv-72: verde (200), repetido y rojo (409 con `motivo`, no el error estándar). El código no sale en el log. */
    @Test
    fun `canjear manda el codigo en mayusculas y lee verde, repetido y rojo`() = runTest {
        enqueue(200, """{"valido":true,"cupon":$couponJson}""")
        enqueue(200, """{"valido":true,"repetido":true}""")
        enqueue(409, """{"valido":false,"motivo":"fuera_de_horario"}""")

        val ok = (repository.redeem("n1", " 7kq2mx ") as Result.Success).data
        val again = (repository.redeem("n1", "7KQ2MX") as Result.Success).data
        val red = (repository.redeem("n1", "7KQ2MX") as Result.Success).data

        val request = server.takeRequest(5, TimeUnit.SECONDS)!!
        assertEquals("/negocios/n1/cupones/validar", request.url.encodedPath)
        assertEquals("""{"codigo":"7KQ2MX"}""", request.body!!.utf8())
        assertEquals("Café secreto", (ok as CouponRedemption.Accepted).coupon?.title)
        assertTrue((again as CouponRedemption.Accepted).repeated)
        assertEquals(RedemptionRejection.OUT_OF_HOURS, (red as CouponRedemption.Rejected).reason)
        logs.forEach { assertFalse(it, it.contains("7KQ2MX")) }
    }

    @Test
    fun `un 409 sin motivo y un 403 son errores`() = runTest {
        enqueue(409, """{"codigo":"conflicto","mensaje":"x","campos":[],"traza_id":"t"}""")
        enqueue(403, """{"codigo":"sin_permiso","mensaje":"x","campos":[],"traza_id":"t"}""")

        val conflict = repository.redeem("n1", "7KQ2MX")
        val forbidden = repository.redeem("n1", "7KQ2MX")

        // `{codigo, mensaje}` se lee como rojo sin motivo conocido; el 403 sigue siendo error.
        assertEquals(
            RedemptionRejection.OTHER,
            ((conflict as Result.Success).data as CouponRedemption.Rejected).reason
        )
        assertTrue((forbidden as Result.Failure).error is AppError.Forbidden)
    }

    @Test
    fun `estadisticas lee los dias y los totales`() = runTest {
        enqueue(
            200,
            """{"cupon_id":"c9","dias":[{"dia":"2026-12-01","vistas":12,"guardados":3,"canjes":2},
            {"dia":"mal","vistas":1}],"totales":{"dia":"","vistas":12,"guardados":3,"canjes":2}}"""
        )

        val stats = (repository.stats("n1", "c9") as Result.Success).data

        assertEquals("/negocios/n1/cupones/c9/estadisticas", server.takeRequest(5, TimeUnit.SECONDS)!!.url.encodedPath)
        assertEquals(listOf(LocalDate.of(2026, 12, 1)), stats.days.map { it.day })
        assertEquals(2, stats.redemptions)
    }

    @Test
    fun `borrar usa DELETE con If-Match y 409 con canjes es conflicto`() = runTest {
        server.enqueue(MockResponse.Builder().code(204).build())
        enqueue(409, """{"codigo":"conflicto","mensaje":"con_canjes: ya tiene canjes","campos":[],"traza_id":"t"}""")

        val deleted = repository.delete("n1", sampleCoupon("c9", version = 4))
        val refused = repository.delete("n1", sampleCoupon("c9", version = 4))

        val request = server.takeRequest(5, TimeUnit.SECONDS)!!
        assertEquals("DELETE", request.method)
        assertEquals("/negocios/n1/cupones/c9", request.url.encodedPath)
        assertEquals("\"4\"", request.headers["If-Match"])
        assertTrue(deleted is Result.Success)
        assertTrue((refused as Result.Failure).error is AppError.Conflict)
    }

    @Test
    fun `si el negocio ya no esta en mios es NotFound`() = runTest {
        enqueue(200, """{"items":[]}""")

        assertTrue((repository.capacity("n1") as Result.Failure).error is AppError.NotFound)
    }

    @Test
    fun `el titulo y las condiciones del cupon no salen en el log`() = runTest {
        enqueue(201, couponJson)

        repository.create("n1", newCoupon(CouponType.AMOUNT, 5_000))

        server.takeRequest(5, TimeUnit.SECONDS)
        assertTrue(logs.isNotEmpty())
        logs.forEach { assertFalse(it.contains("Café secreto")) }
    }
}
