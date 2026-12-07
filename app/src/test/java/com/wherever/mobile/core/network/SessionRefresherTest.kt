package com.wherever.mobile.core.network

import app.cash.turbine.test
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.DispatcherProvider
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.security.SessionTokens
import com.wherever.mobile.testing.FakeTokenStore
import com.wherever.mobile.testing.testRetrofit
import java.util.Base64
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** nv-100: renovar la sesión fuera del `Authenticator`, con el mismo candado (D-100a). */
@OptIn(ExperimentalCoroutinesApi::class)
class SessionRefresherTest {
    private val server = MockWebServer()
    private val tokenStore = FakeTokenStore(SessionTokens("viejo", "refresh-viejo", "2026-12-04T16:30:00Z"))
    private val events = SessionEvents()
    private val dispatcher = UnconfinedTestDispatcher()
    private val dispatchers = object : DispatcherProvider {
        override val io: CoroutineContext = dispatcher
    }
    private lateinit var renewer: TokenSessionRenewer

    /** Token como el del backend tras `POST /negocios`: el claim `roles` ya trae `comerciante`. */
    private val merchantToken: String = Base64.getUrlEncoder().withoutPadding().let { encoder ->
        val header = encoder.encodeToString("""{"alg":"HS256"}""".toByteArray())
        val payload = encoder.encodeToString("""{"sub":"u1","roles":["consumidor","comerciante"]}""".toByteArray())
        "$header.$payload.firma"
    }

    private val refreshed
        get() = """
            {"access_token":"$merchantToken","refresh_token":"refresh-nuevo","expira_en":"2026-12-04T16:45:00Z",
            "usuario":{"id":"u1","nombre":"Ana","correo":"ana@ejemplo.com","roles":["consumidor","comerciante"]}}
        """.trimIndent()

    @Before
    fun setUp() {
        server.start()
        renewer = renewerFor(testRetrofit(server.url("/api/v1/")).create(RefreshApi::class.java))
    }

    @After
    fun tearDown() = server.close()

    private fun renewerFor(api: RefreshApi): TokenSessionRenewer {
        val refresher = SessionRefresher(tokenStore, api, events)
        return TokenSessionRenewer(refresher, dispatchers)
    }

    private fun status(code: Int, body: String = "") {
        server.enqueue(MockResponse.Builder().code(code).body(body).build())
    }

    @Test
    fun `renueva aunque el token siga vigente y guarda el refresh rotado con el rol nuevo`() = runTest(dispatcher) {
        status(200, refreshed)

        assertEquals(Result.Success(Unit), renewer.renew())

        val request = server.takeRequest()
        assertEquals("/api/v1/auth/refresh", request.url.encodedPath)
        assertEquals("""{"refresh_token":"refresh-viejo"}""", request.body?.utf8())
        assertEquals("refresh-nuevo", tokenStore.tokens?.refreshToken)
        assertEquals(merchantToken, tokenStore.tokens?.accessToken)
    }

    @Test
    fun `sin red es falla de red y la sesion se conserva`() = runTest(dispatcher) {
        val unreachable = testRetrofit("http://127.0.0.1:1/api/v1/".toHttpUrl()).create(RefreshApi::class.java)

        assertEquals(Result.Failure(AppError.Network), renewerFor(unreachable).renew())
        assertEquals("refresh-viejo", tokenStore.tokens?.refreshToken)
    }

    @Test
    fun `con 503 falla y conserva la sesion`() = runTest(dispatcher) {
        status(503)

        assertEquals(Result.Failure(AppError.Server()), renewer.renew())
        assertEquals("refresh-viejo", tokenStore.tokens?.refreshToken)
    }

    @Test
    fun `refresh rechazado cierra la sesion y avisa`() = runTest(dispatcher) {
        events.sessionExpired.test {
            status(401, """{"codigo":"no_autenticado","mensaje":"x","campos":[]}""")

            assertEquals(Result.Failure(AppError.Server()), renewer.renew())

            assertNull(tokenStore.tokens)
            awaitItem()
        }
    }

    @Test
    fun `sin sesion no llama a la API`() = runTest(dispatcher) {
        tokenStore.tokens = null

        assertEquals(Result.Failure(AppError.Server()), renewer.renew())
        assertEquals(0, server.requestCount)
    }
}
