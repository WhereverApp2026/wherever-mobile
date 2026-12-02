package com.wherever.mobile.feature.directchat.ui

import androidx.lifecycle.SavedStateHandle
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.PageResult
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.directchat.domain.Conversation
import com.wherever.mobile.feature.directchat.domain.ConversationSummary
import com.wherever.mobile.feature.groups.domain.Reaction
import com.wherever.mobile.feature.groups.ui.GroupChatViewModel
import com.wherever.mobile.testing.FakeDirectChatRepository
import com.wherever.mobile.testing.FakeGroupsRepository
import com.wherever.mobile.testing.FakePlansRepository
import com.wherever.mobile.testing.FakeProfileRepository
import com.wherever.mobile.testing.MainDispatcherRule
import com.wherever.mobile.testing.sampleDirect
import com.wherever.mobile.testing.sampleMessage
import com.wherever.mobile.testing.sampleProfile
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** nv-87 (Unit): lista de conversaciones y 118 «Opciones de un mensaje» en los dos chats. */
@OptIn(ExperimentalCoroutinesApi::class)
class MessageOptionsViewModelsTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val chats = FakeDirectChatRepository()
    private val groups = FakeGroupsRepository()
    private val clock = Clock.fixed(Instant.parse("2026-11-24T18:30:00Z"), ZoneOffset.UTC)
    private val mine = sampleDirect("m1", "yo", "2026-11-24T18:00:00Z")
    private val theirs = sampleDirect("m2", "u2", "2026-11-24T18:01:00Z")

    private fun direct(): DirectChatViewModel {
        chats.pageResult = Result.Success(PageResult(listOf(theirs, mine), null))
        return DirectChatViewModel(SavedStateHandle(mapOf("personId" to "u2", "personName" to "M")), chats, clock)
    }

    @Test
    fun `la lista trae los no leidos y un error se puede reintentar`() = runTest {
        chats.conversationsResult = Result.Failure(AppError.Network)
        val vm = ConversationsViewModel(chats)
        vm.load()
        advanceUntilIdle()
        assertNotNull(vm.state.value.error)

        val row = ConversationSummary(Conversation("c1", "u2", "Mariana", null), "Hola", false, "", unread = 2)
        chats.conversationsResult = Result.Success(listOf(row))
        vm.load()
        advanceUntilIdle()
        assertEquals(2, vm.state.value.conversations.single().unread)
        assertEquals(null, vm.state.value.error)
    }

    @Test
    fun `directo, reaccionar la pone y tocarla otra vez la quita`() = runTest {
        val vm = direct()
        advanceUntilIdle()
        val reacted = theirs.copy(reactions = listOf(Reaction("👍", 1, mine = true)))
        chats.reactResult = Result.Success(reacted)
        vm.react(theirs, "👍")
        advanceUntilIdle()
        assertEquals(reacted.reactions, vm.state.value.messages.first { it.id == "m2" }.reactions)
        vm.react(reacted, "👍")
        advanceUntilIdle()
        assertTrue("react:m2:👍" in chats.calls)
        assertTrue("react:m2:null" in chats.calls)
    }

    @Test
    fun `directo, borra lo mio sin dejar el texto y nunca lo ajeno`() = runTest {
        val vm = direct()
        advanceUntilIdle()
        vm.deleteMessage(theirs)
        advanceUntilIdle()
        assertTrue(chats.calls.none { it.startsWith("delete") })

        vm.deleteMessage(mine)
        advanceUntilIdle()
        val deleted = vm.state.value.messages.first { it.id == "m1" }
        assertTrue(deleted.deleted)
        assertEquals("", deleted.text)
    }

    @Test
    fun `grupo, reacciona y borra solo lo mio`() = runTest {
        val profile = sampleProfile()
        val vm = GroupChatViewModel(
            SavedStateHandle(mapOf("id" to "g1")),
            groups,
            FakePlansRepository(),
            FakeProfileRepository(profile)
        )
        advanceUntilIdle()
        vm.react(sampleMessage("1"), "🎉")
        vm.deleteMessage(sampleMessage("1", author = "otra"))
        vm.deleteMessage(sampleMessage("2", author = profile.id))
        advanceUntilIdle()
        assertTrue("react:1:🎉" in groups.calls)
        assertFalse("deleteMessage:1" in groups.calls)
        assertTrue("deleteMessage:2" in groups.calls)

        groups.actionResult = Result.Failure(AppError.NotFound())
        vm.react(sampleMessage("1"), "🎉")
        advanceUntilIdle()
        assertNotNull(vm.state.value.error)
    }
}
