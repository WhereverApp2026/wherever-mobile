package com.wherever.mobile.feature.profile.ui

import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.FieldError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.feature.account.domain.AccountRepository
import com.wherever.mobile.feature.account.domain.DialCode
import com.wherever.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** nv-80 (Unit): fila y hoja de teléfono de 84_DatosPers. */
class PhoneViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakePhoneRepository()

    private fun TestScope.vm(): PhoneViewModel = PhoneViewModel(repository).also { advanceUntilIdle() }

    @Test
    fun `lee si hay telefono y sin red queda sin saber`() = runTest(mainDispatcher.dispatcher) {
        repository.registered = Result.Success(true)
        assertEquals(true, vm().state.value.registered)

        repository.registered = Result.Failure(AppError.Network)
        assertNull(vm().state.value.registered)
    }

    @Test
    fun `guarda en E164 con la lada elegida y cierra la hoja`() = runTest(mainDispatcher.dispatcher) {
        val vm = vm()
        vm.open()
        vm.onDialCode(DialCode.US)
        vm.onNumber("202-555-0123")
        vm.save()
        advanceUntilIdle()

        assertEquals(listOf("+12025550123"), repository.sent)
        val state = vm.state.value
        assertFalse(state.open)
        assertEquals(true, state.registered)
        assertTrue(state.justSaved)
        assertEquals("", state.number)
    }

    @Test
    fun `numero invalido no llama a la API`() = runTest(mainDispatcher.dispatcher) {
        val vm = vm()
        vm.open()
        vm.onNumber("773")
        vm.save()
        advanceUntilIdle()

        assertTrue(repository.sent.isEmpty())
        assertEquals(UiText.Res(R.string.phone_invalid), vm.state.value.error)
        assertTrue(vm.state.value.open)
    }

    @Test
    fun `repetido 409 muestra el texto de la API y sin texto el propio`() = runTest(mainDispatcher.dispatcher) {
        repository.result = Result.Failure(AppError.Conflict("el teléfono ya está registrado en otra cuenta"))
        val vm = vm()
        vm.open()
        vm.onNumber("7730000000")
        vm.save()
        advanceUntilIdle()
        assertEquals(UiText.Plain("El teléfono ya está registrado en otra cuenta"), vm.state.value.error)
        assertTrue(vm.state.value.open)

        repository.result = Result.Failure(AppError.Conflict())
        vm.save()
        advanceUntilIdle()
        assertEquals(UiText.Res(R.string.phone_taken), vm.state.value.error)
    }

    @Test
    fun `invalido 422 muestra el mensaje del campo telefono`() = runTest(mainDispatcher.dispatcher) {
        repository.result = Result.Failure(
            AppError.Validation(fields = listOf(FieldError("telefono", "debe estar en formato internacional")))
        )
        val vm = vm()
        vm.open()
        vm.onNumber("7730000000")
        vm.save()
        advanceUntilIdle()

        assertEquals(UiText.Plain("Debe estar en formato internacional"), vm.state.value.error)
    }

    @Test
    fun `reabrir empieza vacio y escribir borra el error`() = runTest(mainDispatcher.dispatcher) {
        val vm = vm()
        vm.open()
        vm.onNumber("773")
        vm.save()
        vm.onNumber("7730")
        assertNull(vm.state.value.error)

        vm.dismiss()
        vm.open()
        assertEquals("", vm.state.value.number)
        assertTrue(vm.state.value.open)
    }

    private class FakePhoneRepository : AccountRepository {
        var registered: Result<Boolean> = Result.Success(false)
        var result: Result<Unit> = Result.Success(Unit)
        val sent = mutableListOf<String>()

        override suspend fun changePhone(e164: String): Result<Unit> {
            sent += e164
            return result
        }

        override suspend fun phoneRegistered(): Result<Boolean> = registered

        override suspend fun changePassword(current: String, new: String): Result<Unit> = Result.Success(Unit)

        override suspend fun changeEmail(newEmail: String, password: String): Result<Unit> = Result.Success(Unit)

        override suspend fun requestDataExport(): Result<Unit> = Result.Success(Unit)

        override suspend fun clearHistory(): Result<Unit> = Result.Success(Unit)
    }
}
