package com.wherever.mobile.feature.auth.ui

import app.cash.turbine.test
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.FieldError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.feature.auth.domain.GoogleSignInConfig
import com.wherever.mobile.feature.auth.domain.GoogleSignInResult
import com.wherever.mobile.feature.auth.domain.GoogleSignup
import com.wherever.mobile.feature.auth.domain.PostAuthDestination
import com.wherever.mobile.testing.FakeAuthRepository
import com.wherever.mobile.testing.MainDispatcherRule
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** specs/nv-70 §6 Unit: cuenta existente, cuenta nueva, cancelación y errores de Google y de la API. */
@OptIn(ExperimentalCoroutinesApi::class)
class GoogleSignInViewModelTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = FakeAuthRepository()
    private val clock = Clock.fixed(Instant.parse("2026-12-02T12:00:00Z"), ZoneOffset.UTC)
    private val adult = LocalDate.parse("1999-04-12")

    private fun viewModel(clientId: String = CLIENT_ID) = GoogleSignInViewModel(
        repository,
        GoogleSignInConfig(clientId),
        clock
    )

    private fun respond(vararg results: Result<GoogleSignInResult>) {
        repository.googleResults.clear()
        repository.googleResults.addAll(results)
    }

    @Test
    fun `cuenta existente abre el selector con el ID web y entra directo`() = runTest {
        val vm = viewModel()
        respond(Result.Success(GoogleSignInResult.SignedIn(PostAuthDestination.HOME)))

        vm.events.test {
            vm.onGoogleClick()
            assertEquals(GoogleSignInEvent.OpenPicker(CLIENT_ID), awaitItem())
            assertTrue(vm.state.value.submitting)

            vm.onPickerResult(GooglePickerResult.Token(ID_TOKEN))
            assertEquals(GoogleSignInEvent.SignedIn(PostAuthDestination.HOME), awaitItem())
        }
        assertEquals(listOf(ID_TOKEN to null), repository.googleCalls)
        assertFalse(vm.state.value.submitting)
        assertNull(vm.state.value.signup)
        assertNull(vm.state.value.error)
    }

    @Test
    fun `cuenta nueva pide fecha y terminos y reenvia el mismo token`() = runTest {
        val vm = viewModel()
        respond(
            Result.Success(GoogleSignInResult.NeedsSignup),
            Result.Success(GoogleSignInResult.SignedIn(PostAuthDestination.TASTES))
        )
        vm.onGoogleClick()
        vm.onPickerResult(GooglePickerResult.Token(ID_TOKEN))
        advanceUntilIdle()

        val form = requireNotNull(vm.state.value.signup)
        assertFalse(form.canSubmit)

        vm.onSignupBirthDate(adult)
        assertFalse("Sin términos no se puede crear", vm.state.value.signup!!.canSubmit)
        vm.onSignupTerms(true)
        assertTrue(vm.state.value.signup!!.canSubmit)

        vm.events.test {
            vm.submitSignup()
            // El primer evento fue OpenPicker; luego entra.
            assertEquals(GoogleSignInEvent.OpenPicker(CLIENT_ID), awaitItem())
            assertEquals(GoogleSignInEvent.SignedIn(PostAuthDestination.TASTES), awaitItem())
        }
        assertEquals(
            listOf(ID_TOKEN to null, ID_TOKEN to GoogleSignup("1999-04-12", acceptsTerms = true)),
            repository.googleCalls
        )
        assertNull(vm.state.value.signup)
    }

    @Test
    fun `menor de 18 no puede crear la cuenta`() = runTest {
        val vm = viewModel()
        respond(Result.Success(GoogleSignInResult.NeedsSignup))
        vm.onGoogleClick()
        vm.onPickerResult(GooglePickerResult.Token(ID_TOKEN))
        advanceUntilIdle()

        vm.onSignupBirthDate(LocalDate.parse("2010-01-01"))
        vm.onSignupTerms(true)

        val form = vm.state.value.signup!!
        assertEquals(UiText.Res(R.string.validation_adult), form.birthDateError)
        assertFalse(form.canSubmit)
        vm.submitSignup()
        advanceUntilIdle()
        assertEquals(1, repository.googleCalls.size)
    }

    @Test
    fun `la edad que rechaza la API se muestra en la hoja`() = runTest {
        val vm = viewModel()
        respond(
            Result.Success(GoogleSignInResult.NeedsSignup),
            Result.Failure(
                AppError.Validation(
                    listOf(FieldError("fecha_nacimiento", "debes tener 18 años o más")),
                    "datos inválidos"
                )
            )
        )
        vm.onGoogleClick()
        vm.onPickerResult(GooglePickerResult.Token(ID_TOKEN))
        advanceUntilIdle()
        vm.onSignupBirthDate(adult)
        vm.onSignupTerms(true)
        vm.submitSignup()
        advanceUntilIdle()

        val form = requireNotNull(vm.state.value.signup)
        assertEquals(UiText.Plain("Debes tener 18 años o más"), form.birthDateError)
        assertFalse(form.submitting)
    }

    @Test
    fun `cerrar la hoja de registro deja la pantalla sin error ni token`() = runTest {
        val vm = viewModel()
        respond(Result.Success(GoogleSignInResult.NeedsSignup))
        vm.onGoogleClick()
        vm.onPickerResult(GooglePickerResult.Token(ID_TOKEN))
        advanceUntilIdle()

        vm.dismissSignup()
        vm.submitSignup()
        advanceUntilIdle()

        assertNull(vm.state.value.signup)
        assertNull(vm.state.value.error)
        assertFalse(vm.state.value.submitting)
        assertEquals("No reenvía tras cerrar la hoja", 1, repository.googleCalls.size)
    }

    @Test
    fun `cancelar el selector no muestra error ni llama a la API`() = runTest {
        val vm = viewModel()
        vm.onGoogleClick()
        vm.onPickerResult(GooglePickerResult.Cancelled)
        advanceUntilIdle()

        assertFalse(vm.state.value.submitting)
        assertNull(vm.state.value.error)
        assertTrue(repository.googleCalls.isEmpty())
    }

    @Test
    fun `errores de Google tienen su propio texto`() = runTest {
        val vm = viewModel()
        vm.onGoogleClick()
        vm.onPickerResult(GooglePickerResult.NoAccount)
        assertEquals(UiText.Res(R.string.auth_google_error_no_account), vm.state.value.error)

        vm.onGoogleClick()
        assertNull("Un intento nuevo limpia el error", vm.state.value.error)
        vm.onPickerResult(GooglePickerResult.Failed)
        assertEquals(UiText.Res(R.string.auth_google_error_failed), vm.state.value.error)
        assertFalse(vm.state.value.submitting)
        assertTrue(repository.googleCalls.isEmpty())
    }

    @Test
    fun `errores de la API`() = runTest {
        val cases = listOf(
            AppError.Unauthorized("credenciales inválidas") to UiText.Res(R.string.auth_google_error_rejected),
            AppError.Conflict("cuenta_vinculada") to UiText.Res(R.string.auth_google_error_linked),
            AppError.Network to UiText.Res(R.string.error_network),
            AppError.Server("inicio con Google no disponible") to UiText.Plain("Inicio con Google no disponible")
        )
        cases.forEach { (error, expected) ->
            val vm = viewModel()
            respond(Result.Failure(error))
            vm.onGoogleClick()
            vm.onPickerResult(GooglePickerResult.Token(ID_TOKEN))
            advanceUntilIdle()

            assertEquals(error.toString(), expected, vm.state.value.error)
            assertFalse(vm.state.value.submitting)
        }
    }

    @Test
    fun `sin red al crear la cuenta se reintenta desde la hoja`() = runTest {
        val vm = viewModel()
        respond(
            Result.Success(GoogleSignInResult.NeedsSignup),
            Result.Failure(AppError.Network),
            Result.Success(GoogleSignInResult.SignedIn(PostAuthDestination.TASTES))
        )
        vm.onGoogleClick()
        vm.onPickerResult(GooglePickerResult.Token(ID_TOKEN))
        advanceUntilIdle()
        vm.onSignupBirthDate(adult)
        vm.onSignupTerms(true)
        vm.submitSignup()
        advanceUntilIdle()

        val form = requireNotNull(vm.state.value.signup)
        assertEquals(UiText.Res(R.string.error_network), form.error)
        assertTrue(form.canSubmit)

        vm.submitSignup()
        advanceUntilIdle()
        assertNull(vm.state.value.signup)
        assertEquals(3, repository.googleCalls.size)
    }

    @Test
    fun `token vencido al crear la cuenta cierra la hoja`() = runTest {
        val vm = viewModel()
        respond(Result.Success(GoogleSignInResult.NeedsSignup), Result.Failure(AppError.Unauthorized()))
        vm.onGoogleClick()
        vm.onPickerResult(GooglePickerResult.Token(ID_TOKEN))
        advanceUntilIdle()
        vm.onSignupBirthDate(adult)
        vm.onSignupTerms(true)
        vm.submitSignup()
        advanceUntilIdle()

        assertNull(vm.state.value.signup)
        assertEquals(UiText.Res(R.string.auth_google_error_rejected), vm.state.value.error)
    }

    @Test
    fun `sin ID de cliente avisa que no esta disponible y no abre el selector`() = runTest {
        val vm = viewModel(clientId = "")
        assertFalse(vm.state.value.available)

        vm.events.test {
            vm.onGoogleClick()
            expectNoEvents()
        }
        assertEquals(UiText.Res(R.string.auth_google_unavailable), vm.state.value.error)
        assertFalse(vm.state.value.submitting)
    }

    @Test
    fun `un segundo toque mientras se envia no abre otro selector`() = runTest {
        val vm = viewModel()
        vm.events.test {
            vm.onGoogleClick()
            vm.onGoogleClick()
            assertEquals(GoogleSignInEvent.OpenPicker(CLIENT_ID), awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `el token no aparece en el estado ni en el toString del resultado`() {
        assertFalse(GooglePickerResult.Token(ID_TOKEN).toString().contains(ID_TOKEN))
        assertFalse(viewModel().state.value.toString().contains(ID_TOKEN))
    }

    private companion object {
        const val CLIENT_ID = "123-abc.apps.googleusercontent.com"
        const val ID_TOKEN = "id-token-de-prueba"
    }
}
