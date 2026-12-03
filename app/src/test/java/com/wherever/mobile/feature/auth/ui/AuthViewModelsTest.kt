package com.wherever.mobile.feature.auth.ui

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.FieldError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.feature.auth.domain.PostAuthDestination
import com.wherever.mobile.testing.FakeAuthRepository
import com.wherever.mobile.testing.FakeProfileRepository
import com.wherever.mobile.testing.MainDispatcherRule
import com.wherever.mobile.testing.TEST_PASSWORD
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelsTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = FakeAuthRepository()
    private val clock = Clock.fixed(Instant.parse("2026-11-04T12:00:00Z"), ZoneOffset.UTC)

    // Login

    private fun filledLogin() = LoginViewModel(repository).apply {
        onEmailChange("ana@ejemplo.com")
        onPasswordChange(TEST_PASSWORD)
    }

    @Test
    fun `login exitoso emite el destino y borra la contrasena`() = runTest {
        val viewModel = filledLogin()
        repository.loginResult = Result.Success(PostAuthDestination.TASTES)

        viewModel.destinations.test {
            viewModel.submit()
            assertTrue(viewModel.state.value.submitting)
            assertEquals(PostAuthDestination.TASTES, awaitItem())
        }
        assertEquals("", viewModel.state.value.password)
        assertFalse(viewModel.state.value.submitting)
    }

    @Test
    fun `login 401 muestra el mensaje de la API`() = runTest {
        val viewModel = filledLogin()
        repository.loginResult = Result.Failure(AppError.Unauthorized("correo o contraseña incorrectos"))

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(UiText.Plain("Correo o contraseña incorrectos"), viewModel.state.value.error)
    }

    @Test
    fun `login 423 avisa del bloqueo de 15 minutos`() = runTest {
        val viewModel = filledLogin()
        repository.loginResult = Result.Failure(AppError.Locked("bloqueado"))

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.login_error_locked), viewModel.state.value.error)
    }

    @Test
    fun `login 429 respeta Retry-After y vuelve a habilitar el boton`() = runTest {
        val viewModel = filledLogin()
        repository.loginResult = Result.Failure(AppError.RateLimited(30))

        viewModel.submit()
        runCurrent()
        assertEquals(30L, viewModel.state.value.retryAfterSeconds)
        assertFalse(viewModel.state.value.canSubmit)

        advanceTimeBy(10_000)
        runCurrent()
        assertEquals(20L, viewModel.state.value.retryAfterSeconds)

        advanceUntilIdle()
        assertEquals(0L, viewModel.state.value.retryAfterSeconds)
        assertTrue(viewModel.state.value.canSubmit)
    }

    @Test
    fun `login 422 muestra el error bajo su campo`() = runTest {
        val viewModel = filledLogin()
        repository.loginResult = Result.Failure(
            AppError.Validation(listOf(FieldError("correo", "no es un correo válido")))
        )

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(UiText.Plain("No es un correo válido"), viewModel.state.value.emailError)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `login sin red usa texto propio`() = runTest {
        val viewModel = filledLogin()
        repository.loginResult = Result.Failure(AppError.Network)

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.error_network), viewModel.state.value.error)
    }

    @Test
    fun `login no envia con correo invalido`() = runTest {
        val viewModel = LoginViewModel(repository).apply {
            onEmailChange("malo")
            onPasswordChange(TEST_PASSWORD)
            onEmailBlur()
        }
        assertFalse(viewModel.state.value.canSubmit)
        assertEquals(UiText.Res(R.string.validation_email), viewModel.state.value.emailError)
    }

    // Registro

    private fun filledRegister() = RegisterViewModel(repository, clock).apply {
        onNameChange("Ana López")
        onBirthDateChange(LocalDate.of(1999, 4, 12))
        onEmailChange("ana@ejemplo.com")
        onPasswordChange(TEST_PASSWORD)
        onTermsChange(true)
    }

    @Test
    fun `registro valida en vivo nombre, edad y contrasena`() = runTest {
        val viewModel = RegisterViewModel(repository, clock)

        viewModel.onNameChange("A")
        assertEquals(UiText.Res(R.string.validation_name), viewModel.state.value.nameError)
        viewModel.onNameChange("Ana")
        assertNull(viewModel.state.value.nameError)

        viewModel.onBirthDateChange(LocalDate.of(2010, 1, 1))
        assertEquals(UiText.Res(R.string.validation_adult), viewModel.state.value.birthDateError)

        viewModel.onPasswordChange("corta")
        assertEquals(UiText.Res(R.string.validation_password), viewModel.state.value.passwordError)
    }

    @Test
    fun `registro distingue fecha futura, demasiado vieja y menor de edad`() = runTest {
        val viewModel = filledRegister()

        viewModel.onBirthDateChange(LocalDate.of(2026, 11, 5))
        assertEquals(UiText.Res(R.string.validation_birth_date_future), viewModel.state.value.birthDateError)
        assertFalse(viewModel.state.value.canSubmit)

        viewModel.onBirthDateChange(LocalDate.of(1925, 11, 4))
        assertEquals(UiText.Res(R.string.validation_birth_date_too_old), viewModel.state.value.birthDateError)
        assertFalse(viewModel.state.value.canSubmit)

        viewModel.onBirthDateChange(LocalDate.of(2008, 11, 5))
        assertEquals(UiText.Res(R.string.validation_adult), viewModel.state.value.birthDateError)
        assertFalse(viewModel.state.value.canSubmit)

        viewModel.onBirthDateChange(LocalDate.of(2008, 11, 4))
        assertNull(viewModel.state.value.birthDateError)
        assertTrue(viewModel.state.value.canSubmit)
    }

    @Test
    fun `registro toma hoy en la zona del reloj, no en UTC`() = runTest {
        val mexico = ZoneId.of("America/Mexico_City")
        // 23:30 del 12 en México = 05:30 del 13 en UTC.
        val viewModel = RegisterViewModel(repository, Clock.fixed(Instant.parse("2026-11-13T05:30:00Z"), mexico))

        assertEquals(LocalDate.of(2026, 11, 12), viewModel.state.value.today)
        viewModel.onBirthDateChange(LocalDate.of(2026, 11, 13))
        assertEquals(UiText.Res(R.string.validation_birth_date_future), viewModel.state.value.birthDateError)
    }

    @Test
    fun `registro no envia una fecha futura`() = runTest {
        val viewModel = filledRegister()
        viewModel.onBirthDateChange(LocalDate.of(2027, 1, 1))

        viewModel.submit()
        advanceUntilIdle()

        assertTrue(repository.registrations.isEmpty())
    }

    @Test
    fun `registro exige aceptar terminos`() = runTest {
        val viewModel = filledRegister()
        assertTrue(viewModel.state.value.canSubmit)
        viewModel.onTermsChange(false)
        assertFalse(viewModel.state.value.canSubmit)
    }

    @Test
    fun `correo se comprueba al salir del campo`() = runTest {
        val viewModel = filledRegister()
        repository.emailAvailable = Result.Success(false)

        viewModel.onEmailBlur()
        advanceUntilIdle()

        assertEquals(listOf("ana@ejemplo.com"), repository.emailChecks)
        assertEquals(EmailCheck.TAKEN, viewModel.state.value.emailCheck)
        assertEquals(UiText.Res(R.string.register_error_email_taken), viewModel.state.value.emailError)
        assertFalse(viewModel.state.value.canSubmit)
    }

    @Test
    fun `correo invalido no llama a la API`() = runTest {
        val viewModel = RegisterViewModel(repository, clock)
        viewModel.onEmailChange("malo")

        viewModel.onEmailBlur()
        advanceUntilIdle()

        assertTrue(repository.emailChecks.isEmpty())
        assertEquals(UiText.Res(R.string.validation_email), viewModel.state.value.emailError)
    }

    @Test
    fun `registro exitoso manda la fecha en formato ISO`() = runTest {
        val viewModel = filledRegister()

        viewModel.registered.test {
            viewModel.submit()
            awaitItem()
        }

        assertEquals("1999-04-12", repository.registrations.single().birthDate)
    }

    @Test
    fun `registro 409 marca el correo como ocupado`() = runTest {
        val viewModel = filledRegister()
        repository.registerResult = Result.Failure(AppError.Conflict("ya existe"))

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.register_error_email_taken), viewModel.state.value.emailError)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `registro 422 reparte los errores por campo`() = runTest {
        val viewModel = filledRegister()
        repository.registerResult = Result.Failure(
            AppError.Validation(listOf(FieldError("fecha_nacimiento", "debes ser mayor")))
        )

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(UiText.Plain("Debes ser mayor"), viewModel.state.value.birthDateError)
    }

    // Recuperar

    @Test
    fun `recuperar emite el correo tras el 202`() = runTest {
        val viewModel = RecoverViewModel(repository).apply { onEmailChange(" ana@ejemplo.com ") }

        viewModel.sent.test {
            viewModel.submit()
            assertEquals("ana@ejemplo.com", awaitItem())
        }
    }

    @Test
    fun `recuperar 429 respeta Retry-After`() = runTest {
        val viewModel = RecoverViewModel(repository).apply { onEmailChange("ana@ejemplo.com") }
        repository.recoverResult = Result.Failure(AppError.RateLimited(12))

        viewModel.submit()
        runCurrent()

        assertEquals(12L, viewModel.state.value.retryAfterSeconds)
    }

    // 04_RevisaCorreo: verificar con código (nv-58)

    private fun checkEmail() = CheckEmailViewModel(
        SavedStateHandle(mapOf("email" to "osmar@correo.com")),
        repository,
        FakeProfileRepository()
    )

    @Test
    fun `verificar con 6 digitos manda el codigo y avisa`() = runTest {
        val viewModel = checkEmail()
        assertEquals("os•••@correo.com", viewModel.state.value.maskedEmail)
        viewModel.onCodeChange("12 34-5a6789")
        assertEquals("123456", viewModel.state.value.code)

        viewModel.verified.test {
            viewModel.verify()
            awaitItem()
        }
        assertEquals(listOf("123456"), repository.verifyCalls)
        assertTrue(viewModel.state.value.verified)
        assertFalse(viewModel.state.value.canResend)
    }

    @Test
    fun `verificar no sale con menos de 6 digitos`() = runTest {
        val viewModel = checkEmail()
        viewModel.onCodeChange("12345")
        viewModel.verify()
        runCurrent()

        assertFalse(viewModel.state.value.canVerify)
        assertTrue(repository.verifyCalls.isEmpty())
    }

    @Test
    fun `codigo incorrecto 400 lo limpia y avisa`() = runTest {
        val viewModel = checkEmail()
        repository.verifyResult = Result.Failure(AppError.Unknown("código inválido"))
        viewModel.onCodeChange("111111")
        viewModel.verify()
        runCurrent()

        assertEquals("", viewModel.state.value.code)
        assertEquals(UiText.Res(R.string.code_invalid), viewModel.state.value.codeError)
        assertFalse(viewModel.state.value.locked)
    }

    @Test
    fun `423 bloquea hasta pedir otro codigo`() = runTest {
        val viewModel = checkEmail()
        repository.verifyResult = Result.Failure(AppError.Locked())
        viewModel.onCodeChange("111111")
        viewModel.verify()
        runCurrent()
        assertEquals(UiText.Res(R.string.code_locked), viewModel.state.value.codeError)
        viewModel.onCodeChange("222222")
        assertFalse(viewModel.state.value.canVerify)

        viewModel.resend()
        runCurrent()

        assertEquals(1, repository.resendCalls)
        assertFalse(viewModel.state.value.locked)
        assertTrue(viewModel.state.value.resent)
        assertEquals(60L, viewModel.state.value.secondsLeft)
    }

    @Test
    fun `al abrir no manda codigo y puede reenviar de inmediato`() = runTest {
        val viewModel = checkEmail()
        runCurrent()
        assertEquals(0, repository.resendCalls)
        assertTrue(viewModel.state.value.canResend)
    }

    @Test
    fun `reenviar 429 usa el tiempo de Retry-After`() = runTest {
        val viewModel = checkEmail()
        repository.resendResult = Result.Failure(AppError.RateLimited(7_200))

        viewModel.resend()
        runCurrent()

        assertEquals(7_200L, viewModel.state.value.secondsLeft)
        assertFalse(viewModel.state.value.canResend)
    }

    @Test
    fun `sin red al verificar conserva el codigo`() = runTest {
        val viewModel = checkEmail()
        repository.verifyResult = Result.Failure(AppError.Network)
        viewModel.onCodeChange("123456")
        viewModel.verify()
        runCurrent()

        assertEquals("123456", viewModel.state.value.code)
        assertEquals(null, viewModel.state.value.codeError)
        assertNotNull(viewModel.state.value.error)
    }
}
