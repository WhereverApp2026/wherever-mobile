package com.wherever.mobile.security

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.network.ApiJson
import com.wherever.mobile.feature.directchat.data.DirectPersonDto
import com.wherever.mobile.feature.groups.data.MessageDto
import com.wherever.mobile.feature.groups.data.toEntity
import com.wherever.mobile.feature.groups.data.toMessage
import com.wherever.mobile.feature.settings.ui.DeleteAccountViewModel
import com.wherever.mobile.testing.FakeAuthRepository
import com.wherever.mobile.testing.FakeProfileRepository
import com.wherever.mobile.testing.MainDispatcherRule
import com.wherever.mobile.testing.sampleProfile
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** nv-92 (Security): cuenta borrada al momento (backend nv-104) y autores anónimos sin id navegable. */
@OptIn(ExperimentalCoroutinesApi::class)
class DeletedAccountSecurityTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    @Test
    fun `la ruta retirada cancelar-eliminacion no queda en el codigo`() {
        val offenders = File("src/main").walkTopDown()
            .filter { it.isFile && it.extension in setOf("kt", "xml") }
            .filter { it.readText().contains("cancelar-eliminacion") }
            .map { it.path }
            .toList()
        assertEquals(emptyList<String>(), offenders)
    }

    @Test
    fun `tras el 204 se borran tokens y datos locales y con 409 no`() = runTest {
        val auth = FakeAuthRepository()
        val profiles = FakeProfileRepository(sampleProfile())
        val viewModel = DeleteAccountViewModel(profiles, auth).apply { onConfirmationChange("ELIMINAR") }

        profiles.deleteResult = Result.Failure(AppError.Conflict("reservas_futuras"))
        viewModel.delete()
        advanceUntilIdle()
        assertEquals(0, auth.clearCalls)

        profiles.deleteResult = Result.Success(Unit)
        viewModel.delete()
        advanceUntilIdle()
        assertEquals(1, auth.clearCalls)
    }

    @Test
    fun `el autor anonimo no trae id ni foto que abran o muestren a la persona`() {
        val message = ApiJson.decodeFromString<MessageDto>(
            """{"id":"m1","autor":{"nombre":"Usuario de Wherever"},"tipo":"texto","texto":"",""" +
                """"eliminado":true,"creado_en":"2026-12-02T18:00:00Z"}"""
        ).toEntity("g1").toMessage()
        assertNull(message.authorId)
        assertNull(message.authorPhoto)
        assertTrue(message.anonymous)

        val other = ApiJson.decodeFromString<DirectPersonDto>("""{"nombre":"Usuario de Wherever"}""")
        assertNull(other.id)
        assertNull(other.photoUrl)
    }
}
