package com.wherever.mobile.integration

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.places.data.PlacesApi
import com.wherever.mobile.feature.plans.data.PlanBookingRepositoryImpl
import com.wherever.mobile.feature.plans.data.PlansApi
import com.wherever.mobile.feature.plans.data.PlansRepositoryImpl
import com.wherever.mobile.feature.plans.domain.PlanBooking
import com.wherever.mobile.feature.plans.domain.StopBookingStatus
import com.wherever.mobile.feature.reservations.data.ReservationsApi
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

/**
 * nv-69 (Data): `POST /planes/{id}/reservas` contra MockWebServer. Las respuestas siguen los `json:` de
 * wherever-backend `internal/reservas/dto.go` (PlanResponse, PlanResultado y ReservaResponse).
 */
class PlanBookingIntegrationTest {
    @get:Rule
    val timeout: Timeout = Timeout.seconds(20)

    private val server = MockWebServer()
    private lateinit var repository: PlanBookingRepositoryImpl
    private lateinit var plans: PlansRepositoryImpl

    private fun reservation(id: String, stop: String, status: String, deposit: Long) =
        """{"id":"$id","codigo":"K7M2P9","negocio_id":"n-$stop","plan_id":"plan1","parada_id":"$stop",""" +
            """"fecha_hora":"2026-12-05T22:00:00Z","personas":4,"estado":"$status",""" +
            """"anticipo":{"monto_centavos":$deposit,"tipo":"fijo"},""" +
            """"politica_cancelacion":{"tipo":"flexible","horas_limite":2,"porcentaje_antes":100,""" +
            """"porcentaje_despues":0},"reembolso_centavos":0,"puede_cambiar":true,"puede_cancelar":true,""" +
            """"version":1,"creado_en":"2026-12-02T18:00:00Z"}"""

    private val mixed = "{\"resultados\":[" +
        """{"parada_id":"s1","negocio_id":"n-s1","estado":"reservada",""" +
        """"reserva":${reservation("r1", "s1", "pendiente", 0)}},""" +
        """{"parada_id":"s2","negocio_id":"n-s2","estado":"pendiente",""" +
        """"reserva":${reservation("r2", "s2", "bloqueada", 15000)}},""" +
        """{"parada_id":"s3","negocio_id":"n-s3","estado":"no_acepta_reservas"},""" +
        """{"parada_id":"s4","negocio_id":"n-s4","estado":"no_reservada","motivo":"demasiados_apartados"}""" +
        """],"anticipo_total":15000,"requieren_pago":1}"""

    @Before
    fun setUp() {
        server.start()
        val retrofit = testRetrofit(server.url("/api/v1/"))
        repository = PlanBookingRepositoryImpl(
            retrofit.create(PlansApi::class.java),
            retrofit.create(ReservationsApi::class.java)
        )
        plans = PlansRepositoryImpl(retrofit.create(PlansApi::class.java), retrofit.create(PlacesApi::class.java))
    }

    @After
    fun tearDown() = server.close()

    private suspend fun book(key: String = "llave-1", people: Int? = null, note: String? = null): PlanBooking =
        (repository.book("plan1", key, people, note) as Result.Success).data

    @Test
    fun `manda Idempotency-Key y cuerpo vacio para usar las personas del plan`() = runTest {
        server.reply(200, mixed)

        book()

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/planes/plan1/reservas", request.url.encodedPath)
        assertEquals("llave-1", request.headers["Idempotency-Key"])
        assertEquals("{}", request.body?.utf8())
    }

    @Test
    fun `con personas y nota las manda y recorta la nota`() = runTest {
        server.reply(200, mixed)

        book(people = 3, note = "  mesa junto a la ventana  ")

        assertEquals(
            """{"personas":3,"nota":"mesa junto a la ventana"}""",
            server.takeRequest().body?.utf8()
        )
    }

    @Test
    fun `lee el resultado por parada, el anticipo y el motivo`() = runTest {
        server.reply(200, mixed)

        val booking = book()

        assertEquals(
            listOf(
                StopBookingStatus.BOOKED,
                StopBookingStatus.AWAITING_DEPOSIT,
                StopBookingStatus.NOT_ACCEPTED,
                StopBookingStatus.FAILED
            ),
            booking.stops.map { it.status }
        )
        assertEquals("r2", booking.stops[1].reservation?.id)
        assertTrue(booking.stops[1].needsDeposit)
        assertFalse(booking.stops[0].needsDeposit)
        assertEquals("demasiados_apartados", booking.stops[3].reason)
        assertEquals(15_000L, booking.depositTotalCents)
        assertEquals(1, booking.toPay)
    }

    @Test
    fun `un reintento con ya_reservada conserva la reserva que se conocia`() = runTest {
        server.reply(200, mixed)
        book("llave-1")
        server.takeRequest()
        server.reply(
            200,
            """{"resultados":[{"parada_id":"s2","negocio_id":"n-s2","estado":"ya_reservada"},
            {"parada_id":"s3","negocio_id":"n-s3","estado":"sin_cupo"}],"anticipo_total":0,"requieren_pago":0}"""
        )

        val again = book("llave-2")

        assertEquals("llave-2", server.takeRequest().headers["Idempotency-Key"])
        assertEquals(StopBookingStatus.AWAITING_DEPOSIT, again.stops[0].status)
        assertEquals("r2", again.stops[0].reservation?.id)
        assertEquals(StopBookingStatus.FULL, again.stops[1].status)
        assertEquals(15_000L, again.depositTotalCents)
    }

    @Test
    fun `errores de la API llegan como AppError`() = runTest {
        server.reply(403, ApiDoc.error(403, "solo lectura"))
        assertTrue((repository.book("plan1", "k") as Result.Failure).error is AppError.Forbidden)
        server.reply(422, ApiDoc.error(422, "el plan ya pasó"))
        assertTrue(repository.book("plan1", "k") is Result.Failure)
    }

    @Test
    fun `el resumen sale de mis reservas proximas de ese plan`() = runTest {
        server.reply(
            200,
            """{"items":[${reservation("r9", "s1", "confirmada", 0)},""" +
                """${reservation("r8", "s2", "bloqueada", 9000)},""" +
                """${reservation("r7", "s3", "cancelada", 0).replace("plan1", "otro")}],"siguiente_cursor":null}"""
        )

        val summary = (repository.summary("plan1") as Result.Success).data!!

        val request = server.takeRequest()
        assertEquals("/api/v1/reservas", request.url.encodedPath)
        assertEquals("proximas", request.url.queryParameter("cuando"))
        assertEquals(listOf("s1", "s2"), summary.stops.map { it.stopId })
        assertEquals(StopBookingStatus.BOOKED, summary.stops[0].status)
        assertEquals(StopBookingStatus.AWAITING_DEPOSIT, summary.stops[1].status)
        assertEquals(9_000L, summary.depositTotalCents)
    }

    @Test
    fun `tras pagar, el resumen pone al dia la parada y sin red conserva lo ultimo`() = runTest {
        server.reply(200, mixed)
        book()
        server.takeRequest()
        server.reply(
            200,
            """{"items":[${reservation("r1", "s1", "confirmada", 0)},${reservation("r2", "s2", "pendiente", 15000)}]}"""
        )

        val paid = (repository.summary("plan1") as Result.Success).data!!

        assertEquals(StopBookingStatus.BOOKED, paid.stops[1].status)
        assertEquals(0, paid.toPay)
        // s3 y s4 no tenían reserva: siguen con su resultado.
        assertEquals(StopBookingStatus.NOT_ACCEPTED, paid.stops[2].status)

        server.close()
        val offline = (repository.summary("plan1") as Result.Success).data!!
        assertEquals(paid, offline)
    }

    @Test
    fun `sin reservas ni resultado no hay resumen`() = runTest {
        server.reply(200, """{"items":[]}""")
        assertNull((repository.summary("plan1") as Result.Success).data)
    }

    @Test
    fun `mi_permiso marca a quien no es dueno del plan`() = runTest {
        val plan = """{"id":"plan1","nombre":"Paseo","fecha":"2026-12-05T00:00:00Z","personas":4,"paradas":[],""" +
            """"traslados":[],"version":2"""
        server.reply(200, "$plan}")
        server.reply(200, "$plan,\"mi_permiso\":\"editar\"}")

        assertTrue((plans.get("plan1") as Result.Success).data.isOwner)
        assertFalse((plans.get("plan1") as Result.Success).data.isOwner)
    }
}
