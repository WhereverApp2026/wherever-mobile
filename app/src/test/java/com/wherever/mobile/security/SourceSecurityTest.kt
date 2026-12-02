package com.wherever.mobile.security

import com.wherever.mobile.navigation.CheckEmailRoute
import com.wherever.mobile.navigation.NewPasswordRoute
import com.wherever.mobile.navigation.PaymentRoute
import com.wherever.mobile.navigation.PlanBookingRoute
import com.wherever.mobile.navigation.TastesRoute
import java.io.File
import java.lang.reflect.Modifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Código fuente sin secretos ni fugas (constitución §6, `docs/masvs-checklist.md` STORAGE, CODE y NETWORK).
 * Complementa a `scripts/critic-guardrails.sh` y gitleaks en CI.
 */
class SourceSecurityTest {
    private val sources: List<File> by lazy {
        File("src/main").walkTopDown().filter { it.isFile && it.extension in setOf("kt", "xml") }.toList()
    }

    private fun offenders(pattern: Regex, files: List<File> = sources, codeOnly: Boolean = false): List<String> =
        files.flatMap { file ->
            file.readLines().mapIndexedNotNull { index, line ->
                val comment = line.trimStart().let { it.startsWith("//") || it.startsWith("*") || it.startsWith("/*") }
                "${file.path}:${index + 1}".takeIf { pattern.containsMatchIn(line) && !(codeOnly && comment) }
            }
        }

    @Test
    fun `sin llaves ni credenciales en el codigo`() {
        val secret = Regex(
            """AIza[0-9A-Za-z_\-]{30,}|ghp_[0-9A-Za-z]{30,}|AKIA[0-9A-Z]{16}|-----BEGIN [A-Z ]*PRIVATE KEY|""" +
                """(pk|sk|rk)_(test|live)_[0-9A-Za-z]{10,}|whsec_[0-9A-Za-z]{10,}|""" +
                """(?i)(password|api_?key|secret)\s*=\s*"[^"]{6,}""""
        )
        assertEquals(emptyList<String>(), offenders(secret))
    }

    @Test
    fun `sin URLs http en claro ni URL base fija`() {
        assertEquals(emptyList<String>(), offenders(Regex("""http://(?!schemas\.android\.com)""")))
        assertEquals(emptyList<String>(), offenders(Regex("""sslip\.io|https://[\w.-]+/api/v1""")))
    }

    @Test
    fun `los tokens solo se guardan cifrados en core security`() {
        val prefsUsers = sources.filter { it.readText().contains("getSharedPreferences") }
        // nv-47: AndroidLocationProvider guarda cuántas veces se negó el permiso (un entero, sin datos personales).
        // E-05: AppLock guarda si el desbloqueo con huella está encendido (un booleano).
        assertEquals(
            listOf("AndroidLocationProvider.kt", "AppLock.kt", "SharedOnboardingPreferences.kt"),
            prefsUsers.map { it.name }.sorted()
        )
        assertEquals(
            "SharedPreferences solo guarda marcas booleanas",
            emptyList<String>(),
            offenders(Regex("""putString|putStringSet|(?i)token"""), prefsUsers, codeOnly = true)
        )
        val wiring = File("src/main/java/com/wherever/mobile/core/di/SecurityModule.kt").readText()
        assertTrue(
            "El TokenStore cifra con Keystore",
            wiring.contains("EncryptedTokensSerializer(KeystoreTokenCipher())")
        )
    }

    @Test
    fun `no se escribe en logs fuera del interceptor redactado`() {
        val logCalls = offenders(Regex("""\bLog\.[vdiwe]\(|println\(|printStackTrace\("""))
        assertEquals(
            listOf("NetworkModule.kt"),
            logCalls.map { File(it.substringBeforeLast(':')).name }.distinct()
        )
    }

    @Test
    fun `las rutas de navegacion no llevan tokens ni contrasenas`() {
        val routeFields = listOf(CheckEmailRoute::class.java, NewPasswordRoute::class.java, TastesRoute::class.java)
            .flatMap { route -> route.declaredFields.filterNot { it.isSynthetic }.map { it.name.lowercase() } }
        val sensitive = Regex("token|password|contrasena|refresh|secret|code|codigo")
        assertTrue(routeFields.isNotEmpty())
        assertEquals(emptyList<String>(), routeFields.filter { sensitive.containsMatchIn(it) && it != "companion" })
        val routes = File("src/main/java/com/wherever/mobile/navigation/Routes.kt").readText()
        assertTrue("Ninguna ruta declara un token", !Regex("(?i)val \\w*(token|password)").containsMatchIn(routes))
    }

    @Test
    fun `la llave de Stripe sale de BuildConfig, solo de prueba, y el client_secret no viaja en la ruta`() {
        // specs/nv-68 §5: ninguna llave de Stripe escrita en el repo; `pk_live` queda fuera hasta su revisión.
        val config = listOf("build.gradle.kts", "../gradle.properties", "../local.properties.example").map(::File)
        val stripeKey = Regex("""(pk|sk|rk)_(test|live)_[0-9A-Za-z]{10,}""")
        assertEquals(emptyList<String>(), offenders(stripeKey, config))
        val gradle = File("build.gradle.kts").readText()
        assertTrue("Solo se aceptan llaves pk_test_", gradle.contains("Regex(\"pk_test_[0-9A-Za-z]+\")"))
        val module = File("src/main/java/com/wherever/mobile/feature/reservations/data/di/ReservationsModule.kt")
        assertTrue(module.readText().contains("PaymentsConfig(BuildConfig.STRIPE_PUBLISHABLE_KEY)"))
        val fields = PaymentRoute::class.java.declaredFields
            .filterNot { it.isSynthetic || Modifier.isStatic(it.modifiers) }
        assertEquals(listOf("reservationId"), fields.map { it.name })
        // El `client_secret` solo se lee en la capa de datos y en la pasarela; nunca en Room ni en preferencias.
        val secretUsers = sources.filter { it.readText().contains("clientSecret") }.map { it.name }.sorted()
        assertEquals(
            listOf(
                "PaymentScreen.kt",
                "PaymentViewModel.kt",
                "Payments.kt",
                "ReservationsApi.kt",
                "ReservationsRepositoryImpl.kt"
            ),
            secretUsers
        )
    }

    @Test
    fun `reservar el plan manda una llave nueva por intento y su ruta no lleva datos de reservas`() {
        // specs/nv-69 §5: `Idempotency-Key` nuevo en cada intento; la ruta solo lleva el plan.
        val fields = PlanBookingRoute::class.java.declaredFields
            .filterNot { it.isSynthetic || Modifier.isStatic(it.modifiers) }
        assertEquals(listOf("id", "book"), fields.map { it.name })
        val viewModel = File("src/main/java/com/wherever/mobile/feature/plans/ui/PlanBookingViewModel.kt").readText()
        assertTrue(viewModel.contains("bookings.book(planId, UUID.randomUUID().toString())"))
        assertTrue(!viewModel.contains("private var key") && !viewModel.contains("idempotencyKey ="))
    }

    @Test
    fun `el id_token de Google no se guarda ni se registra y el ID de cliente sale de BuildConfig`() {
        // specs/nv-70 §5: el token va del selector al ViewModel (en memoria) y de ahí a `POST /auth/google`.
        val tokenUsers = sources.filter { Regex("""(?i)id_?token""").containsMatchIn(it.readText()) }
        assertEquals(
            listOf(
                "AuthApi.kt",
                "AuthRepository.kt",
                "AuthRepositoryImpl.kt",
                "GoogleCredentialPicker.kt",
                "GooglePickerResult.kt",
                // Solo pasa el resultado del selector al ViewModel (`pickGoogleIdToken`).
                "GoogleSignIn.kt",
                "GoogleSignInViewModel.kt"
            ),
            tokenUsers.map { it.name }.sorted()
        )
        assertEquals(
            "Ningún archivo con el token escribe en logs, Room, preferencias ni el TokenStore",
            emptyList<String>(),
            offenders(
                Regex(
                    """\bLog\.|println\(|Timber|@Entity|@Dao|SharedPreferences|DataStore|""" +
                        """tokenStore\.save\(.*idToken"""
                ),
                tokenUsers,
                codeOnly = true
            )
        )
        val viewModel = tokenUsers.single { it.name == "GoogleSignInViewModel.kt" }.readText()
        assertTrue("El token es privado del ViewModel", viewModel.contains("private var idToken: String?"))
        val state = viewModel.substringAfter("data class GoogleSignInUiState(")
            .substringBefore("sealed interface GoogleSignInEvent")
        assertTrue("El estado de la pantalla no lleva el token", !state.contains("idToken"))
        // El ID de cliente web no se escribe en el repo: llega por `local.properties` o variable de entorno.
        val config = listOf("build.gradle.kts", "../gradle.properties", "../local.properties.example").map(::File)
        val clientId = Regex("""[0-9]+-[0-9a-z]{20,}\.apps\.googleusercontent\.com""")
        assertEquals(emptyList<String>(), offenders(clientId, config))
        assertEquals(emptyList<String>(), offenders(Regex("""\.apps\.googleusercontent\.com"""), sources))
        val module = File("src/main/java/com/wherever/mobile/feature/auth/data/di/AuthModule.kt").readText()
        assertTrue(module.contains("GoogleSignInConfig(BuildConfig.GOOGLE_WEB_CLIENT_ID)"))
    }
}
