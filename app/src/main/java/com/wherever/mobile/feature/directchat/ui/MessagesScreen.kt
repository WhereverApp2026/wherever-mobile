package com.wherever.mobile.feature.directchat.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Badge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.GenericAvatar
import com.wherever.mobile.core.designsystem.ListSkeleton
import com.wherever.mobile.core.designsystem.ScreenPadding
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.Sunset
import com.wherever.mobile.core.designsystem.SurfaceCard
import com.wherever.mobile.core.designsystem.TopTitleRow
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverTextLink
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.core.ui.formatDateTime
import com.wherever.mobile.feature.directchat.domain.ConversationSummary
import com.wherever.mobile.feature.directchat.domain.LastMessage
import com.wherever.mobile.feature.profile.ui.ProfileAvatar
import java.time.ZoneId
import java.time.ZoneOffset

private const val MAX_BADGE = 99

/** «Mensajes» (specs/nv-93): conversaciones con amigos; se llega desde el botón de Inicio. */
@Composable
fun MessagesRoute(
    onBack: () -> Unit,
    onOpen: (OpenChat) -> Unit,
    onFriends: () -> Unit,
    viewModel: MessagesViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.open.collect(onOpen) }
    LifecycleResumeEffect(viewModel) {
        viewModel.load()
        onPauseOrDispose { }
    }
    MessagesContent(
        state = state,
        zone = remember { ZoneId.systemDefault() },
        actions = MessagesActions(onBack, viewModel::open, onFriends, viewModel::load)
    )
}

internal data class MessagesActions(
    val onBack: () -> Unit,
    val onOpen: (ConversationSummary) -> Unit,
    val onFriends: () -> Unit,
    val onRetry: () -> Unit
)

@Composable
internal fun MessagesContent(state: MessagesUiState, zone: ZoneId, actions: MessagesActions) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(ScreenPadding)) {
            TopTitleRow(stringResource(R.string.messages_title), actions.onBack, Modifier.weight(1f))
            WhereverTextLink(
                stringResource(R.string.messages_friends),
                actions.onFriends,
                Modifier.testTag("messages_friends")
            )
        }
        val loadError = state.loadError
        when {
            state.loading -> ListSkeleton()
            loadError != null -> ErrorState(loadError.asString(), actions.onRetry)
            state.empty -> EmptyMessages(actions.onFriends)
            else -> LazyColumn(
                contentPadding = PaddingValues(ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(Spacing.M),
                modifier = Modifier.testTag("messages_list")
            ) {
                items(state.items, key = { it.id }) { conversation ->
                    ConversationRow(conversation, zone) { actions.onOpen(conversation) }
                }
            }
        }
    }
}

@Composable
private fun ConversationRow(conversation: ConversationSummary, zone: ZoneId, onClick: () -> Unit) {
    val name = conversation.otherName ?: stringResource(R.string.messages_deleted_account)
    val unread = conversation.unread > 0
    SurfaceCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.S),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("conversation_${conversation.id}")
                .let { if (conversation.canOpen) it.clickable(onClick = onClick) else it }
                .padding(Spacing.M)
        ) {
            if (conversation.canOpen) {
                ProfileAvatar(name, conversation.otherPhoto, size = Sizes.AvatarList)
            } else {
                GenericAvatar(Sizes.AvatarList)
            }
            Column(modifier = Modifier.weight(1f).padding(start = Spacing.XS)) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (conversation.canOpen) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("conversation_name")
                )
                // De una cuenta que ya no está activa no se enseña lo último que se dijo.
                conversation.last?.takeIf { conversation.canOpen }?.let { last ->
                    Text(
                        preview(last),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (unread) FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (last.deleted) FontStyle.Italic else FontStyle.Normal,
                        color = if (unread) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("conversation_preview")
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                conversation.last?.let {
                    Text(
                        formatDateTime(it.sentAt, zone),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (unread) {
                    Badge(
                        containerColor = Sunset,
                        contentColor = Color.White,
                        modifier = Modifier.testTag("conversation_unread")
                    ) {
                        Text(if (conversation.unread > MAX_BADGE) "$MAX_BADGE+" else conversation.unread.toString())
                    }
                }
            }
        }
    }
}

@Composable
private fun preview(last: LastMessage): String = when {
    last.deleted -> stringResource(R.string.messages_deleted_message)
    last.fromOther -> last.text
    else -> stringResource(R.string.messages_mine, last.text)
}

@Composable
private fun EmptyMessages(onFriends: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.L),
        modifier = Modifier.padding(ScreenPadding).testTag("messages_empty")
    ) {
        Text(stringResource(R.string.messages_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        WhereverPrimaryButton(
            stringResource(R.string.messages_see_friends),
            onFriends,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

internal val PREVIEW_CONVERSATIONS = listOf(
    ConversationSummary(
        "c1",
        "u2",
        "Mariana López",
        null,
        LastMessage("¿Vamos a los tacos el viernes?", fromOther = true, deleted = false, "2026-12-02T19:40:00Z"),
        unread = 2
    ),
    ConversationSummary(
        "c2",
        "u3",
        "Jorge Rodríguez",
        null,
        LastMessage("Ya reservé para las 8", fromOther = false, deleted = false, "2026-12-01T22:10:00Z"),
        unread = 0
    ),
    ConversationSummary(
        "c3",
        "u4",
        "Paola Sánchez",
        null,
        LastMessage("", fromOther = true, deleted = true, "2026-11-29T17:05:00Z"),
        unread = 0
    ),
    ConversationSummary(
        "c4",
        null,
        "Usuario de Wherever",
        null,
        LastMessage("Nos vemos", fromOther = false, deleted = false, "2026-11-20T12:00:00Z"),
        unread = 0
    )
)

private val PREVIEW_ACTIONS = MessagesActions({}, {}, {}, {})

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun MessagesPreview() {
    WhereverTheme {
        MessagesContent(MessagesUiState(PREVIEW_CONVERSATIONS, loading = false), ZoneOffset.UTC, PREVIEW_ACTIONS)
    }
}

@Preview
@Composable
internal fun MessagesEmptyPreview() {
    WhereverTheme {
        MessagesContent(MessagesUiState(loading = false), ZoneOffset.UTC, PREVIEW_ACTIONS)
    }
}
