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
import com.wherever.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** NuevaContrasena con el código del correo (specs/nv-58, backend nv-94). */
@OptIn(ExperimentalCoroutinesApi::class)
class NewPasswordViewModelTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    private val auth = FakeAuthRepository()

    private fun newPassword() = NewPasswordViewModel(SavedStateHandle(mapOf("email" to "osmar@correo.com")), auth)

    private fun NewPasswordViewModel.fill(code: String = "123456", password: String = "Viajar2026") {
        onCodeChange(code)
        onPasswordChange(password)
        onConfirmChange(password)
    }

    @Test
    fun `codigo y contrasena validos restablecen y entran a su destino`() = runTest {
        auth.resetResult = Result.Success(PostAuthDestination.TASTES)
        val viewModel = newPassword()
        assertEquals("os•••@correo.com", viewModel.state.value.maskedEmail)
        viewModel.fill()

        viewModel.done.test {
            viewModel.submit()
            assertEquals(PostAuthDestination.TASTES, awaitItem())
        }
        assertEquals(listOf(Triple("osmar@correo.com", "123456", "Viajar2026")), auth.resetCalls)
    }

    @Test
    fun `sin 6 digitos o sin confirmar no se puede guardar`() = runTest {
        val viewModel = newPassword()
        viewModel.fill(code = "12345")
        assertFalse(viewModel.state.value.canSubmit)

        viewModel.onCodeChange("1234567")
        assertEquals("123456", viewModel.state.value.code)
        viewModel.onConfirmChange("Otra2026")
        assertFalse(viewModel.state.value.canSubmit)
        viewModel.submit()
        runCurrent()
        assertTrue(auth.resetCalls.isEmpty())
    }

    @Test
    fun `400 limpia el codigo y conserva la contrasena`() = runTest {
        auth.resetResult = Result.Failure(AppError.Unknown("código inválido"))
        val viewModel = newPassword()
        viewModel.fill()
        viewModel.submit()
        runCurrent()

        assertEquals("", viewModel.state.value.code)
        assertEquals("Viajar2026", viewModel.state.value.password)
        assertEquals(UiText.Res(R.string.code_invalid), viewModel.state.value.codeError)
        assertFalse(viewModel.state.value.locked)
    }

    @Test
    fun `423 bloquea hasta reenviar y reenviar desbloquea`() = runTest {
        auth.resetResult = Result.Failure(AppError.Locked())
        val viewModel = newPassword()
        viewModel.fill()
        viewModel.submit()
        runCurrent()
        assertEquals(UiText.Res(R.string.code_locked), viewModel.state.value.codeError)
        viewModel.onCodeChange("654321")
        assertFalse(viewModel.state.value.canSubmit)

        advanceTimeBy(60_000)
        runCurrent()
        viewModel.resend()
        runCurrent()

        assertEquals(listOf("osmar@correo.com"), auth.recoverCalls)
        assertFalse(viewModel.state.value.locked)
        assertTrue(viewModel.state.value.resent)
        assertEquals(60L, viewModel.state.value.secondsLeft)
    }

    @Test
    fun `422 de la contrasena va a su campo`() = runTest {
        auth.resetResult = Result.Failure(
            AppError.Validation(listOf(FieldError("password_nuevo", "debe tener letra y número")))
        )
        val viewModel = newPassword()
        viewModel.fill()
        viewModel.submit()
        runCurrent()

        assertEquals(UiText.Plain("Debe tener letra y número"), viewModel.state.value.passwordError)
        assertEquals("123456", viewModel.state.value.code)
        assertNull(viewModel.state.value.codeError)
    }

    @Test
    fun `arranca con 60 segundos porque recuperar ya mando el codigo`() = runTest {
        val viewModel = newPassword()
        runCurrent()
        assertEquals(60L, viewModel.state.value.secondsLeft)
        viewModel.resend()
        runCurrent()
        assertTrue(auth.recoverCalls.isEmpty())
    }

    @Test
    fun `reenviar 429 usa Retry-After`() = runTest {
        val viewModel = newPassword()
        advanceTimeBy(60_000)
        runCurrent()
        auth.recoverResult = Result.Failure(AppError.RateLimited(90))
        viewModel.resend()
        runCurrent()

        assertEquals(90L, viewModel.state.value.secondsLeft)
    }

    @Test
    fun `solo deja digitos en el codigo`() {
        assertEquals("123456", sanitizeCode(" 12-34 56 78"))
        assertEquals("", sanitizeCode("abc"))
        assertEquals(CodeProblem.INVALID, AppError.Unknown().codeProblem())
        assertEquals(CodeProblem.INVALID, AppError.Validation(listOf(FieldError("codigo", "x"))).codeProblem())
        assertEquals(CodeProblem.LOCKED, AppError.Locked().codeProblem())
        assertNull(AppError.Network.codeProblem())
        assertNull(AppError.Validation(listOf(FieldError("password_nuevo", "x"))).codeProblem())
    }
}
