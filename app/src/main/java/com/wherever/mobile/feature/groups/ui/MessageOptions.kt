@file:Suppress("MatchingDeclarationName") // Hoja 118 y lo que recibe.

package com.wherever.mobile.feature.groups.ui

import android.content.ClipData
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.WhereverBottomSheet
import com.wherever.mobile.core.designsystem.WhereverTextLink
import com.wherever.mobile.feature.groups.domain.REACTION_EMOJIS
import com.wherever.mobile.feature.groups.domain.Reaction
import kotlinx.coroutines.launch

/** Lo que 118 necesita del mensaje tocado, sea del grupo o directo. */
data class MessageOptionsTarget(val text: String, val mine: Boolean, val reactions: List<Reaction>)

/** Mantener presionada la burbuja abre 118; `null` = el mensaje no tiene opciones (borrado o sin enviar). */
@Composable
fun Modifier.messageOptions(onOpen: (() -> Unit)?): Modifier = if (onOpen == null) {
    this
} else {
    combinedClickable(
        onClick = {},
        onLongClick = onOpen,
        onLongClickLabel = stringResource(R.string.message_options_open)
    )
}

/** 118 «Opciones de un mensaje» (specs/nv-87): reacciones, copiar y, en los propios, borrar. */
@Composable
fun MessageOptionsSheet(
    target: MessageOptionsTarget,
    onReact: (String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val label = stringResource(R.string.message_options_copy)
    WhereverBottomSheet(onDismissRequest = onDismiss, tag = "message_options") {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            REACTION_EMOJIS.forEach { emoji ->
                val chosen = target.reactions.any { it.mine && it.emoji == emoji }
                val description = stringResource(R.string.message_options_react, emoji)
                Surface(
                    shape = CircleShape,
                    color = if (chosen) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier
                        .testTag("react_$emoji")
                        .semantics {
                            contentDescription = description
                            selected = chosen
                        }
                        .clickable(role = Role.Button) {
                            onReact(emoji)
                            onDismiss()
                        }
                ) {
                    Text(emoji, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(Spacing.S))
                }
            }
        }
        WhereverTextLink(
            label,
            onClick = {
                scope.launch {
                    clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(label, target.text)))
                    onDismiss()
                }
            },
            modifier = Modifier.testTag("message_copy")
        )
        if (target.mine) {
            WhereverTextLink(
                stringResource(R.string.message_options_delete),
                onClick = {
                    onDelete()
                    onDismiss()
                },
                modifier = Modifier.testTag("message_delete"),
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

/** Reacciones con su total debajo de la burbuja. */
@Composable
fun ReactionsRow(reactions: List<Reaction>) {
    if (reactions.isEmpty()) return
    Text(
        reactions.joinToString("  ") { "${it.emoji} ${it.total}" },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Spacing.XS).testTag("message_reactions")
    )
}
