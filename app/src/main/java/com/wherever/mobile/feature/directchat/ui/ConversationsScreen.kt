package com.wherever.mobile.feature.directchat.ui

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ErrorBanner
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.ListSkeleton
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.StatusPill
import com.wherever.mobile.core.designsystem.SurfaceCard
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.feature.directchat.domain.Conversation
import com.wherever.mobile.feature.directchat.domain.ConversationSummary
import com.wherever.mobile.feature.feed.ui.relativeTime
import com.wherever.mobile.feature.profile.ui.ProfileAvatar
import java.time.Instant

/** Pestaña «Mensajes» de 44_MisGrupos (specs/nv-87). */
@Composable
fun ConversationsTab(
    onOpen: (personId: String, name: String) -> Unit,
    viewModel: ConversationsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.load()
        onPauseOrDispose { }
    }
    ConversationsContent(state, Instant.now(), viewModel::load, onOpen)
}

@Composable
internal fun ConversationsContent(
    state: ConversationsUiState,
    now: Instant,
    onRetry: () -> Unit,
    onOpen: (personId: String, name: String) -> Unit
) {
    when {
        state.loading -> ListSkeleton()
        state.error != null && state.conversations.isEmpty() -> ErrorState(state.error.asString(), onRetry)
        state.conversations.isEmpty() -> Text(
            stringResource(R.string.conversations_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = Spacing.XXL).testTag("conversations_empty")
        )
        else -> LazyColumn(
            verticalArrangement = Arrangement.spacedBy(Spacing.M),
            modifier = Modifier.fillMaxWidth().testTag("conversations_list")
        ) {
            state.error?.let { item { ErrorBanner(it.asString()) } }
            items(state.conversations, key = { it.conversation.id }) { ConversationRow(it, now, onOpen) }
        }
    }
}

@Composable
private fun ConversationRow(item: ConversationSummary, now: Instant, onOpen: (personId: String, name: String) -> Unit) {
    // Sin `otro` la cuenta ya no está activa: no hay a quién abrirle el chat.
    val otherId = item.conversation.otherId
    val name = item.conversation.otherName ?: stringResource(R.string.group_detail_unknown_member)
    SurfaceCard(modifier = Modifier.testTag("conversation_${item.conversation.id}")) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.M),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = otherId != null) { otherId?.let { onOpen(it, name) } }
                .padding(Spacing.L)
        ) {
            ProfileAvatar(name, item.conversation.otherPhoto, size = Sizes.AvatarList)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (item.lastDeleted) stringResource(R.string.groups_chat_deleted) else item.lastText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                relativeTime(item.lastAt, now)?.let {
                    Text(
                        it.asString(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (item.unread > 0) {
                    StatusPill(pluralStringResource(R.plurals.conversations_unread, item.unread, item.unread))
                }
            }
        }
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun ConversationsPreview() {
    fun row(id: String, name: String, text: String, unread: Int) = ConversationSummary(
        Conversation(id, "u$id", name, null),
        lastText = text,
        lastDeleted = false,
        lastAt = "2026-11-20T17:5$id:00Z",
        unread = unread
    )
    WhereverTheme {
        ConversationsContent(
            ConversationsUiState(
                loading = false,
                conversations = listOf(
                    row("2", "Mariana López", "¿Qué hacemos el viernes?", unread = 2),
                    row("1", "Diego Reséndiz", "¡Va!", unread = 0)
                )
            ),
            now = Instant.parse("2026-11-20T18:00:00Z"),
            onRetry = {},
            onOpen = { _, _ -> }
        )
    }
}
