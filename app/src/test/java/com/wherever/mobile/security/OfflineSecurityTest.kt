package com.wherever.mobile.security

import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.security.SessionTokens
import com.wherever.mobile.feature.offline.data.OfflineApi
import com.wherever.mobile.feature.offline.data.OfflineCleaner
import com.wherever.mobile.feature.offline.data.OfflineRepositoryImpl
import com.wherever.mobile.feature.offline.data.SyncStateEntity
import com.wherever.mobile.integration.RESERVATION_CODE
import com.wherever.mobile.integration.offlinePackage
import com.wherever.mobile.testing.FakeOfflineDao
import com.wherever.mobile.testing.FakeTokenStore
import com.wherever.mobile.testing.RealNetwork
import com.wherever.mobile.testing.reply
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** nv-81 (Security): el código de la reserva no llega al registro y todo se borra al cerrar sesión. */
class OfflineSecurityTest {
    private val server = MockWebServer()
    private val dao = FakeOfflineDao()
    private lateinit var network: RealNetwork
    private lateinit var repository: OfflineRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        network = RealNetwork(server, FakeTokenStore(SessionTokens("vigente", "r", "2026-11-19T15:00:00Z")))
        repository = OfflineRepositoryImpl(
            network.retrofit.create(OfflineApi::class.java),
            dao,
            Clock.fixed(Instant.parse("2026-11-18T18:00:00Z"), ZoneOffset.UTC)
        ) {}
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun `el codigo de la reserva del paquete no aparece en el registro`() = runTest {
        server.reply(200, offlinePackage(), "ETag" to "\"3-6\"")

        assertTrue(repository.savePackage("p1") is Result.Success)

        assertTrue(network.logs.any { "paquete-offline" in it })
        assertFalse(network.logs.any { RESERVATION_CODE in it })
    }

    @Test
    fun `cerrar sesion borra paquetes, cola y cursor`() = runTest {
        server.reply(200, offlinePackage(), "ETag" to "\"3-6\"")
        repository.savePackage("p1")
        repository.rename(repository.savedPlan("p1")!!.plan, "Cena")
        dao.saveState(SyncStateEntity(cursor = "c1"))

        OfflineCleaner(dao).clear()

        assertNull(repository.savedPlan("p1"))
        assertNull(repository.savedReservation("r1"))
        assertTrue(dao.allActions.isEmpty())
        assertNull(dao.state)
    }
}
