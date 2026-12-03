package com.wherever.mobile.feature.directchat.ui

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.directchat.domain.ConversationSummary
import com.wherever.mobile.feature.directchat.domain.LastMessage
import com.wherever.mobile.testing.FakeDirectChatRepository
import com.wherever.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

fun sampleConversation(id: String, otherId: String?, unread: Int = 0) = ConversationSummary(
    id = id,
    otherId = otherId,
    otherName = otherId?.let { "Persona $it" },
    otherPhoto = null,
    last = LastMessage("hola", fromOther = true, deleted = false, sentAt = "2026-12-02T19:00:00Z"),
    unread = unread
)

/** nv-93 (Unit): «Mensajes» y el número del botón de Inicio. */
@OptIn(ExperimentalCoroutinesApi::class)
class MessagesViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private lateinit var chats: FakeDirectChatRepository

    @Before
    fun setUp() {
        chats = FakeDirectChatRepository()
    }

    @Test
    fun `carga las conversaciones en el orden del servidor`() = runTest {
        chats.conversationsResult =
            Result.Success(listOf(sampleConversation("c1", "u2", 2), sampleConversation("c2", "u3")))
        val vm = MessagesViewModel(chats)
        vm.load()
        advanceUntilIdle()

        val state = vm.state.value
        assertFalse(state.loading)
        assertEquals(listOf("c1", "c2"), state.items.map { it.id })
        assertFalse(state.empty)
    }

    @Test
    fun `sin conversaciones queda vacio`() = runTest {
        val vm = MessagesViewModel(chats)
        vm.load()
        advanceUntilIdle()

        assertTrue(vm.state.value.empty)
    }

    @Test
    fun `el error sin datos muestra reintento y reintentar carga`() = runTest {
        chats.conversationsResult = Result.Failure(AppError.Network)
        val vm = MessagesViewModel(chats)
        vm.load()
        advanceUntilIdle()
        assertNotNull(vm.state.value.loadError)

        chats.conversationsResult = Result.Success(listOf(sampleConversation("c1", "u2")))
        vm.load()
        advanceUntilIdle()
        assertNull(vm.state.value.loadError)
        assertEquals(1, vm.state.value.items.size)
    }

    @Test
    fun `al volver sin red se queda la lista que ya tenia`() = runTest {
        chats.conversationsResult = Result.Success(listOf(sampleConversation("c1", "u2")))
        val vm = MessagesViewModel(chats)
        vm.load()
        advanceUntilIdle()

        chats.conversationsResult = Result.Failure(AppError.Network)
        vm.load()
        advanceUntilIdle()
        assertNull(vm.state.value.loadError)
        assertEquals(1, vm.state.value.items.size)
    }

    @Test
    fun `tocar una conversacion abre el chat con esa persona`() = runTest {
        val vm = MessagesViewModel(chats)
        vm.open(sampleConversation("c1", "u2"))

        assertEquals(OpenChat("u2", "Persona u2"), vm.open.first())
    }

    @Test
    fun `una cuenta que ya no esta activa no abre nada`() = runTest {
        val vm = MessagesViewModel(chats)
        vm.open(sampleConversation("c9", null))

        assertNull(withTimeoutOrNull(100) { vm.open.first() })
    }

    @Test
    fun `el boton de Inicio suma los no leidos y sin red se queda el ultimo`() = runTest {
        chats.conversationsResult =
            Result.Success(listOf(sampleConversation("c1", "u2", 2), sampleConversation("c2", "u3", 3)))
        val badge = UnreadMessagesViewModel(chats)
        badge.refresh()
        advanceUntilIdle()
        assertEquals(5, badge.count.value)

        chats.conversationsResult = Result.Failure(AppError.Network)
        badge.refresh()
        advanceUntilIdle()
        assertEquals(5, badge.count.value)
    }
}
