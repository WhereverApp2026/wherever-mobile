package com.wherever.mobile.security

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.feature.directchat.data.ConversationDto
import com.wherever.mobile.feature.directchat.data.DirectPersonDto
import com.wherever.mobile.feature.directchat.data.LastMessageDto
import com.wherever.mobile.feature.directchat.data.toSummary
import com.wherever.mobile.feature.directchat.domain.ConversationSummary
import com.wherever.mobile.feature.directchat.domain.LastMessage
import com.wherever.mobile.feature.directchat.ui.MessagesActions
import com.wherever.mobile.feature.directchat.ui.MessagesContent
import com.wherever.mobile.feature.directchat.ui.MessagesUiState
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * nv-93 (Security): «Mensajes» no enseña lo borrado ni a una cuenta que ya no está activa, y esa fila no abre
 * ningún chat.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class MessagesSecurityTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `un mensaje borrado no conserva texto aunque el servidor mande alguno`() {
        val summary = ConversationDto(
            id = "c1",
            other = DirectPersonDto("u2", "Mariana"),
            lastMessage = LastMessageDto("secreto", "u2", deleted = true, createdAt = "2026-12-02T19:00:00Z")
        ).toSummary()

        assertEquals("", summary.last!!.text)
    }

    @Test
    fun `una cuenta borrada no tiene id ni foto y no se abre`() {
        val summary = ConversationDto(
            id = "c2",
            other = DirectPersonDto(null, "Usuario de Wherever", "https://cdn/f.jpg"),
            lastMessage = LastMessageDto("hola", null, createdAt = "2026-12-02T19:00:00Z")
        ).toSummary()

        assertNull(summary.otherId)
        assertNull(summary.otherPhoto)
        assertFalse("sin id no puede ser de la otra persona ni abrirse", summary.last!!.fromOther)
        assertFalse(summary.canOpen)
    }

    @Test
    fun `la fila de una cuenta borrada no se puede tocar ni ensena el ultimo mensaje`() {
        val opened = mutableListOf<String>()
        val items = listOf(
            ConversationSummary(
                "c1",
                "u2",
                "Mariana",
                null,
                LastMessage("hola", fromOther = true, deleted = false, sentAt = "2026-12-02T19:00:00Z"),
                unread = 1
            ),
            ConversationSummary(
                "c2",
                null,
                null,
                null,
                LastMessage("Nos vemos", fromOther = false, deleted = false, sentAt = "2026-11-20T12:00:00Z"),
                unread = 0
            )
        )
        compose.setContent {
            WhereverTheme {
                MessagesContent(
                    MessagesUiState(items, loading = false),
                    ZoneOffset.UTC,
                    MessagesActions({}, { opened += it.id }, {}, {})
                )
            }
        }

        compose.onNodeWithTag("conversation_c1").assertHasClickAction()
        compose.onNodeWithText("Cuenta eliminada").assertExists()
        compose.onNodeWithText("Tú: Nos vemos").assertDoesNotExist()
        compose.onNodeWithText("Nos vemos", substring = true).assertDoesNotExist()
        compose.onNodeWithTag("conversation_c2").assertHasNoClickAction()
    }
}
