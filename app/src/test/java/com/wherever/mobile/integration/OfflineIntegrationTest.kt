package com.wherever.mobile.integration

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.security.SessionTokens
import com.wherever.mobile.feature.offline.data.OfflineApi
import com.wherever.mobile.feature.offline.data.OfflineRepositoryImpl
import com.wherever.mobile.feature.offline.data.SyncStateEntity
import com.wherever.mobile.feature.offline.domain.OfflineActionStatus
import com.wherever.mobile.feature.reservations.domain.ReservationStatus
import com.wherever.mobile.testing.FakeOfflineDao
import com.wherever.mobile.testing.FakeTokenStore
import com.wherever.mobile.testing.RealNetwork
import com.wherever.mobile.testing.reply
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout

internal const val RESERVATION_CODE = "K7M2P9"

internal fun offlinePlan(id: String = "p1", name: String = "Tarde de tacos", version: Int = 3, stops: Int = 2) =
    """{"id":"$id","nombre":"$name","fecha":"2026-11-18","personas":2,"presupuesto":600,"movilidad":"a_pie",""" +
        """"paradas":[{"id":"s1","negocio_id":"n1","llega":"2026-11-18T22:00:00Z","minutos":60,"precio":80}""" +
        (
            if (stops >
                1
            ) {
                """,""" + """{"id":"s2","negocio_id":"n2","llega":"2026-11-18T23:15:00Z","minutos":45,"precio":120}"""
            } else {
                ""
            }
            ) +
        """],"traslados":[],"costo_total":400,"costo_por_persona":200,"version":$version,"visibilidad":"privado"}"""

/** Forma de `GET /planes/{id}/paquete-offline` (backend nv-47), con una reserva confirmada. */
internal fun offlinePackage(id: String = "p1") =
    """{"plan":${offlinePlan(id)},"lugares":[{"id":"n1","nombre":"Tacos El Güero","categoria":"restaurante",""" +
        """"nivel_precio":1,"fotos":[{"url":"https://img.test/1.jpg","orden":0}],"horarios":[],""" +
        """"servicios":["wifi"]},{"id":"n2","nombre":"Café Andrade","categoria":"cafe","nivel_precio":2}],""" +
        """"reservas":[{"id":"r1","codigo":"$RESERVATION_CODE","negocio_id":"n1","parada_id":"s1",""" +
        """"fecha_hora":"2026-11-18T22:00:00Z","personas":2,"estado":"confirmada"}],""" +
        """"generado_en":"2026-11-18T17:00:00Z","version":3,"sync_seq":6}"""

/** nv-81 (Data): paquete sin conexión, cola de acciones y cambios con la cadena de red real. */
class OfflineIntegrationTest {
    @get:Rule
    val timeout: Timeout = Timeout.seconds(20)

    private val server = MockWebServer()
    private val dao = FakeOfflineDao()
    private var scheduled = 0
    private lateinit var repository: OfflineRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val network = RealNetwork(server, FakeTokenStore(SessionTokens("vigente", "r", "2026-11-19T15:00:00Z")))
        repository = OfflineRepositoryImpl(
            network.retrofit.create(OfflineApi::class.java),
            dao,
            Clock.fixed(Instant.parse("2026-11-18T18:00:00Z"), ZoneOffset.UTC)
        ) { scheduled++ }
    }

    @After
    fun tearDown() = server.close()

    private fun RecordedRequest.json(): JsonObject = Json.parseToJsonElement(body!!.utf8()).jsonObject

    private suspend fun storePackage(id: String = "p1") {
        server.reply(200, offlinePackage(id), "ETag" to "\"3-6\"")
        assertTrue(repository.savePackage(id) is Result.Success)
        server.takeRequest()
    }

    @Test
    fun `el paquete se guarda con su ETag y se lee sin red`() = runTest {
        server.reply(200, offlinePackage(), "ETag" to "\"3-6\"")
        server.reply(304)

        assertTrue(repository.savePackage("p1") is Result.Success)
        assertTrue(repository.savePackage("p1") is Result.Success)

        val first = server.takeRequest()
        assertEquals("/api/v1/planes/p1/paquete-offline", first.url.encodedPath)
        assertNull(first.headers["If-None-Match"])
        assertEquals("\"3-6\"", server.takeRequest().headers["If-None-Match"])

        val saved = repository.savedPlan("p1")!!
        assertEquals("Tarde de tacos", saved.plan.name)
        assertEquals(listOf("Tacos El Güero", "Café Andrade"), saved.plan.stops.map { it.name })
        assertEquals("https://img.test/1.jpg", saved.plan.stops.first().photoUrl)
        assertEquals(Instant.parse("2026-11-18T18:00:00Z"), saved.savedAt)

        val reservation = repository.savedReservation("r1")!!
        assertEquals(RESERVATION_CODE, reservation.reservation.code)
        assertEquals(ReservationStatus.CONFIRMED, reservation.reservation.status)
        assertEquals("Tacos El Güero", reservation.placeName)
        assertFalse(reservation.reservation.canCancel || reservation.reservation.canChange)
        assertNull(repository.savedReservation("otra"))
    }

    @Test
    fun `fuera de la ventana de hoy y manana no guarda nada`() = runTest {
        server.reply(422, """{"codigo":"fuera_de_ventana","mensaje":"Solo planes de hoy o mañana","campos":[]}""")

        val result = repository.savePackage("p1")

        assertTrue((result as Result.Failure).error is AppError.Validation)
        assertTrue(dao.packages.isEmpty())
    }

    @Test
    fun `lo hecho sin red se encola y se manda en orden con la version que devuelve cada accion`() = runTest {
        storePackage()
        val plan = repository.savedPlan("p1")!!.plan

        val renamed = repository.rename(plan, "Cena tranquila")
        repository.removeStop(renamed, "s2")

        assertEquals(2, scheduled)
        assertEquals(listOf("plan.editar", "parada.quitar"), dao.allActions.map { it.type })
        assertEquals("Cena tranquila", repository.savedPlan("p1")!!.plan.name)
        assertEquals(1, repository.savedPlan("p1")!!.plan.stops.size)
        val (rename, remove) = dao.allActions

        server.reply(
            200,
            """{"resultados":[{"id_cliente":"${rename.clientId}","resultado":"aplicada","plan_id":"p1",""" +
                """"plan":${offlinePlan(name = "Cena tranquila", version = 4)}}]}"""
        )
        server.reply(
            200,
            """{"resultados":[{"id_cliente":"${remove.clientId}","resultado":"aplicada","plan_id":"p1",""" +
                """"plan":${offlinePlan(name = "Cena tranquila", version = 5, stops = 1)}}]}"""
        )
        server.reply(200, """{"planes":[],"borrados":[],"siguiente":"cur1","hay_mas":false}""")

        assertTrue(repository.sync() is Result.Success)

        val first = server.takeRequest()
        assertEquals("/api/v1/sync/pendientes", first.url.encodedPath)
        val sentRename = first.json()["acciones"]!!.jsonArray.single().jsonObject
        assertEquals(rename.clientId, sentRename["id_cliente"]!!.jsonPrimitive.content)
        assertEquals("plan.editar", sentRename["tipo"]!!.jsonPrimitive.content)
        assertEquals(3, sentRename["version"]!!.jsonPrimitive.int)
        assertEquals("Cena tranquila", sentRename["datos"]!!.jsonObject["nombre"]!!.jsonPrimitive.content)

        val sentRemove = server.takeRequest().json()["acciones"]!!.jsonArray.single().jsonObject
        assertEquals("parada.quitar", sentRemove["tipo"]!!.jsonPrimitive.content)
        assertEquals("s2", sentRemove["parada_id"]!!.jsonPrimitive.content)
        assertEquals(4, sentRemove["version"]!!.jsonPrimitive.int)

        val changes = server.takeRequest()
        assertEquals("/api/v1/sync/cambios", changes.url.encodedPath)
        assertNull(changes.url.queryParameter("desde"))
        assertEquals("100", changes.url.queryParameter("limite"))

        assertTrue(dao.allActions.isEmpty())
        assertEquals("cur1", dao.state?.cursor)
        assertEquals(5, repository.savedPlan("p1")!!.plan.version)
    }

    @Test
    fun `conflicto deja la copia del servidor y rechazo guarda el motivo`() = runTest {
        storePackage()
        val plan = repository.savedPlan("p1")!!.plan
        repository.rename(plan, "Mi nombre")
        repository.removeStop(plan, "s2")
        repository.rename(plan.copy(id = "p2"), "Otro plan con un nombre larguísimo")
        val (rename, remove, other) = dao.allActions

        server.reply(
            200,
            """{"resultados":[{"id_cliente":"${rename.clientId}","resultado":"conflicto","plan_id":"p1",""" +
                """"plan":${offlinePlan(name = "Nombre desde la web", version = 7)}},""" +
                """{"id_cliente":"${other.clientId}","resultado":"rechazada",""" +
                """"error":{"codigo":"validacion","mensaje":"El nombre es muy largo","campos":[]}}]}"""
        )
        server.reply(200, """{"planes":[],"borrados":[],"siguiente":"cur1","hay_mas":false}""")

        assertTrue(repository.sync() is Result.Success)

        val sent = server.takeRequest().json()["acciones"]!!.jsonArray.map {
            it.jsonObject["id_cliente"]!!.jsonPrimitive.content
        }
        assertEquals(listOf(rename.clientId, other.clientId), sent)
        val byId = dao.allActions.associateBy { it.clientId }
        assertEquals(OfflineActionStatus.CONFLICT.name, byId.getValue(rename.clientId).status)
        assertEquals(OfflineActionStatus.CONFLICT.name, byId.getValue(remove.clientId).status)
        assertEquals(OfflineActionStatus.REJECTED.name, byId.getValue(other.clientId).status)
        assertEquals("El nombre es muy largo", byId.getValue(other.clientId).message)
        assertEquals("Nombre desde la web", repository.savedPlan("p1")!!.plan.name)
    }

    @Test
    fun `al volver la red los cambios actualizan lo guardado y un cursor viejo pide la descarga completa`() = runTest {
        storePackage("p1")
        storePackage("p2")
        dao.saveState(SyncStateEntity(cursor = "viejo"))
        server.reply(410, """{"codigo":"requiere_completa","mensaje":"Pide todo de nuevo","campos":[]}""")
        server.reply(
            200,
            """{"planes":[${offlinePlan(name = "Renombrado en la web", version = 9)}],"borrados":[],""" +
                """"siguiente":"c1","hay_mas":true}"""
        )
        server.reply(
            200,
            """{"planes":[],"borrados":[{"tipo":"plan","id":"p2"}],"siguiente":"c2","hay_mas":false}"""
        )

        assertTrue(repository.sync() is Result.Success)

        assertEquals("viejo", server.takeRequest().url.queryParameter("desde"))
        assertNull(server.takeRequest().url.queryParameter("desde"))
        assertEquals("c1", server.takeRequest().url.queryParameter("desde"))
        assertEquals("c2", dao.state?.cursor)
        assertEquals("Renombrado en la web", repository.savedPlan("p1")!!.plan.name)
        assertNull(repository.savedPlan("p2"))
    }

    @Test
    fun `sin paquetes ni pendientes no se llama a la red y sin red la cola espera`() = runTest {
        assertTrue(repository.sync() is Result.Success)
        assertEquals(0, server.requestCount)

        storePackage()
        repository.rename(repository.savedPlan("p1")!!.plan, "Cena")
        server.close()

        val result = repository.sync()

        assertTrue((result as Result.Failure).error is AppError.Network)
        assertEquals(OfflineActionStatus.PENDING.name, dao.allActions.single().status)
    }
}
