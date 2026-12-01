package com.wherever.mobile.integration

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.auth.data.AuthApi
import com.wherever.mobile.feature.auth.data.AuthRepositoryImpl
import com.wherever.mobile.feature.auth.domain.DeviceInfo
import com.wherever.mobile.feature.auth.domain.OnboardingPreferences
import com.wherever.mobile.feature.auth.domain.PostAuthDestination
import com.wherever.mobile.feature.profile.data.ProfileRepositoryImpl
import com.wherever.mobile.feature.profile.data.UsersApi
import com.wherever.mobile.testing.ApiDoc
import com.wherever.mobile.testing.FakeDeviceRegistration
import com.wherever.mobile.testing.FakeTokenStore
import com.wherever.mobile.testing.FakeUserProfileDao
import com.wherever.mobile.testing.RealNetwork
import com.wherever.mobile.testing.reply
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

/** nv-58: restablecer la contraseña y verificar el correo con el código de 6 dígitos, contra MockWebServer. */
class EmailCodesIntegrationTest {
    @get:Rule
    val timeout: Timeout = Timeout.seconds(20)

    private val server = MockWebServer()
    private val tokenStore = FakeTokenStore()
    private val dao = FakeUserProfileDao()
    private lateinit var repository: AuthRepositoryImpl

    private val onboarding = object : OnboardingPreferences {
        override fun isTastesSkipped(userId: String) = true

        override fun markTastesSkipped(userId: String) = Unit

        override fun clear() = Unit
    }

    @Before
    fun setUp() {
        server.start()
        val network = RealNetwork(server, tokenStore)
        repository = AuthRepositoryImpl(
            api = network.retrofit.create(AuthApi::class.java),
            tokenStore = tokenStore,
            profileRepository = ProfileRepositoryImpl(network.retrofit.create(UsersApi::class.java), dao),
            profileDao = dao,
            onboarding = onboarding,
            deviceInfo = { DeviceInfo("Pixel 8", "Android 15", "0.1.0") },
            deviceRegistration = FakeDeviceRegistration(tokenStore)
        )
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun `restablecer 200 manda correo codigo y contrasena, guarda la sesion y entra`() = runTest {
        server.reply(200, ApiDoc.response("POST /api/v1/auth/login", 200))
        server.reply(200, ApiDoc.response("GET /api/v1/usuarios/yo", 200), "ETag" to "\"3\"")

        val result = repository.resetPassword(" osmar@correo.com ", "123456", "Nueva4567")

        assertEquals(Result.Success(PostAuthDestination.HOME), result)
        val request = server.takeRequest()
        assertEquals("/api/v1/auth/restablecer", request.url.encodedPath)
        val body = request.body!!.utf8()
        assertTrue(body.contains("\"correo\":\"osmar@correo.com\""))
        assertTrue(body.contains("\"codigo\":\"123456\""))
        assertTrue(body.contains("\"password_nuevo\":\"Nueva4567\""))
        assertTrue(body.contains("\"dispositivo\""))
        assertFalse(body.contains("\"token\""))
        assertEquals(null, request.headers["Authorization"])
        assertTrue(tokenStore.tokens != null)
    }

    @Test
    fun `restablecer con codigo malo 400 no guarda sesion y es codigo no valido`() = runTest {
        server.reply(400, ApiDoc.error(400, "código inválido o vencido"))

        val error = (repository.resetPassword("osmar@correo.com", "000000", "Nueva4567") as Result.Failure).error

        assertTrue(error is AppError.Unknown)
        assertNull(tokenStore.tokens)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `restablecer 423 es bloqueado`() = runTest {
        server.reply(423, ApiDoc.error(423, "demasiados intentos"))

        val error = (repository.resetPassword("osmar@correo.com", "000000", "Nueva4567") as Result.Failure).error

        assertTrue(error is AppError.Locked)
        assertNull(tokenStore.tokens)
    }

    @Test
    fun `verificar correo manda solo el codigo y sin sesion no pide el perfil`() = runTest {
        server.reply(200, """{"correo_verificado":true}""")

        assertEquals(Result.Success(Unit), repository.verifyEmail("654321"))

        val request = server.takeRequest()
        assertEquals("/api/v1/auth/verificar-correo", request.url.encodedPath)
        assertEquals("""{"codigo":"654321"}""", request.body?.utf8())
        assertEquals(1, server.requestCount)
    }
}
