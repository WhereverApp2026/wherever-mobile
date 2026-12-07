package com.wherever.mobile.feature.friends.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.Mint
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.Sunset
import com.wherever.mobile.core.designsystem.WhereverBottomSheet
import com.wherever.mobile.feature.friends.domain.PersonBadge

/** Insignias destacadas; tocarlas abre la lista completa de ganadas. Sin ninguna no se muestra la fila. */
@Composable
internal fun PersonBadgeRow(badges: List<PersonBadge>, total: Int, onOpen: () -> Unit) {
    if (badges.isEmpty()) return
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.person_badges_all), onClick = onOpen)
            .testTag("person_badges")
    ) {
        Text(
            pluralStringResource(R.plurals.person_badges_title, total, total),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            badges.forEachIndexed { index, badge ->
                BadgeChip(badge.name, if (index % 2 == 0) Sunset else Mint, Modifier.weight(1f, fill = false))
            }
            (total - badges.size).takeIf { it > 0 }?.let {
                Text(
                    stringResource(R.string.profile_badges_more, it),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun BadgeChip(name: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(start = Spacing.XS, end = Spacing.M, top = Spacing.XS, bottom = Spacing.XS)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(Sizes.IconL).clip(CircleShape).background(color)
        ) {
            Icon(
                painterResource(R.drawable.ic_wh_shield_check),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(Sizes.IconXS)
            )
        }
        Text(name, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Hoja con todas las insignias ganadas (`GET /personas/{id}/insignias`). */
@Composable
internal fun PersonBadgesSheet(state: PersonTabsUiState, onRetry: () -> Unit, onDismiss: () -> Unit) {
    WhereverBottomSheet(onDismissRequest = onDismiss, tag = "person_badges_sheet") {
        PersonBadgesContent(state, onRetry)
    }
}

@Composable
internal fun PersonBadgesContent(state: PersonTabsUiState, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        Text(stringResource(R.string.person_badges_all), style = MaterialTheme.typography.titleLarge)
        val badges = state.badges
        when {
            state.badgesLoading -> Progress()
            state.badgesError != null && badges == null -> Retry(state.badgesError.asString(), onRetry)
            badges.isNullOrEmpty() -> Hint(stringResource(R.string.person_badges_empty), "person_badges_empty")
            else -> badges.forEachIndexed { index, badge ->
                BadgeChip(badge.name, if (index % 2 == 0) Sunset else Mint)
            }
        }
    }
}
