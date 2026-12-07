package com.wherever.mobile.feature.feed.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.RouteBlue
import com.wherever.mobile.core.designsystem.ScreenPadding
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.SurfaceCard
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.feature.groups.domain.PendingVote
import com.wherever.mobile.feature.groups.ui.closesInText

/** «Falta tu voto» arriba de 11_InicioAmigos: una tarjeta por votación abierta sin mi voto (specs/nv-76). */
internal fun LazyListScope.pendingVoteItems(votes: List<PendingVoteItem>, onVote: (String) -> Unit) {
    votes.forEach { item ->
        item(key = "pending_vote_${item.vote.id}") {
            PendingVoteCard(item, onVote, Modifier.padding(horizontal = ScreenPadding))
        }
    }
}

@Composable
private fun PendingVoteCard(item: PendingVoteItem, onVote: (String) -> Unit, modifier: Modifier = Modifier) {
    val group = item.vote.groupName.ifBlank { stringResource(R.string.vote_pending_group_fallback) }
    SurfaceCard(
        modifier = modifier
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.vote_pending_open)) {
                onVote(item.vote.groupId)
            }
            .testTag("pending_vote_${item.vote.id}")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(Spacing.L)) {
            Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = RouteBlue,
                modifier = Modifier.size(Sizes.IconL)
            )
            Spacer(Modifier.width(Spacing.M))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.vote_pending_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    item.minutesLeft?.let { stringResource(R.string.vote_pending_line, group, closesInText(it)) }
                        ?: group,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

internal val PREVIEW_PENDING_VOTES = listOf(
    PendingVoteItem(PendingVote("v1", "g1", "Cumple de Ana", "2026-12-05T20:00:00Z"), minutesLeft = 95),
    PendingVoteItem(PendingVote("v2", "g2", "Viernes de tacos", "2026-12-07T20:00:00Z"), minutesLeft = 2_880)
)

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun PendingVotesPreview() {
    WhereverTheme {
        LazyColumn(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            pendingVoteItems(PREVIEW_PENDING_VOTES) {}
        }
    }
}
