package com.wherever.mobile.security

import com.wherever.mobile.core.network.RedactedLoggingInterceptor
import com.wherever.mobile.feature.plans.data.SharedPlansApi
import com.wherever.mobile.feature.plans.data.SharedPlansRepositoryImpl
import com.wherever.mobile.testing.testRetrofit
import java.io.File
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** nv-75 (seguridad): el código de un enlace de plan da acceso al grupo; no va en la ruta ni en los logs. */
class SharedPlanSecurityTest {
    private val server = MockWebServer()
    private val logs = mutableListOf<String>()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.close()

    @Test
    fun `el codigo del enlace no aparece en los logs ni en la ruta`() = runTest {
        server.enqueue(MockResponse.Builder().code(200).body("""{"nombre":"Plan","fecha":"2026-12-12"}""").build())
        server.enqueue(MockResponse.Builder().code(200).body("""{"id":"g1"}""").build())
        val client = OkHttpClient.Builder().addInterceptor(RedactedLoggingInterceptor { logs += it }).build()
        val repository = SharedPlansRepositoryImpl(
            testRetrofit(server.url("/"), client).create(SharedPlansApi::class.java)
        )

        repository.open(CODE)
        repository.join(CODE)

        assertTrue("se registraron las llamadas", logs.any { "compartidos" in it } && logs.any { "unirse" in it })
        logs.forEach { assertFalse(it, CODE in it) }
        repeat(2) { assertFalse(CODE in server.takeRequest().url.toString()) }
    }

    @Test
    fun `los enlaces no piden verificacion y el filtro https se limita a la ruta del plan`() {
        val manifest = listOf("src/main/AndroidManifest.xml", "app/src/main/AndroidManifest.xml")
            .map(::File)
            .first { it.isFile }
            .readText()
        assertFalse("App Links verificados quedan fuera de nv-75", "android:autoVerify=\"true\"" in manifest)
        assertTrue(manifest.contains("android:autoVerify=\"false\""))
        assertTrue(manifest.contains("android:path=\"/plan\""))
        assertFalse(manifest.contains("android:pathPrefix"))
    }

    private companion object {
        const val CODE = "Xk3J9qLm2Vt8RbN4pQw7Zc"
    }
}
