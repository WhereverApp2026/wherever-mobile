package com.wherever.mobile.feature.feed.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.SurfaceCard
import com.wherever.mobile.core.designsystem.WhereverOutlinedButton
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.core.ui.formatTime
import com.wherever.mobile.feature.feed.domain.FriendPlanAuthor
import com.wherever.mobile.feature.feed.domain.FriendPlanPost
import com.wherever.mobile.feature.feed.domain.FriendPlanStop
import com.wherever.mobile.feature.profile.ui.ProfileAvatar
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

private val SPANISH = Locale.forLanguageTag("es-MX")
private val PLAN_DAY = DateTimeFormatter.ofPattern("EEE d 'de' MMM", SPANISH)

/** «sáb 6 de dic.» en la zona del teléfono; si no se puede leer, la fecha tal cual. */
internal fun friendPlanDay(iso: String, zone: ZoneId = ZoneId.systemDefault()): String = try {
    PLAN_DAY.format(Instant.parse(iso).atZone(zone))
} catch (_: DateTimeParseException) {
    iso
}

/**
 * Publicación de plan de 11_InicioAmigos: autor, nombre, día, paradas con hora, costo, apuntados,
 * Me apunto (abre 29_PlanAmigo con 14_MeApunto) y Hacer mi versión (copia para mañana).
 */
@Composable
internal fun FriendPlanPostCard(
    plan: FriendPlanPost,
    copying: Boolean,
    actions: FriendsFeedActions,
    modifier: Modifier = Modifier
) {
    val author = plan.author.name ?: plan.author.username ?: stringResource(R.string.feed_a_friend)
    val zone = ZoneId.systemDefault()
    SurfaceCard(modifier = modifier.testTag("plan_post_${plan.id}")) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
            modifier = Modifier.fillMaxWidth().clickable { actions.onPlan(plan.id) }.padding(Spacing.L)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { actions.onPerson(plan.author.id) }
            ) {
                ProfileAvatar(author, plan.author.photoUrl, Sizes.AvatarS)
                Column(modifier = Modifier.padding(start = Spacing.S)) {
                    Text(
                        stringResource(R.string.feed_plan_post_author, author),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        friendPlanDay(plan.date, zone),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(plan.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            plan.stops.forEachIndexed { index, stop -> StopLine(index, stop, zone) }
            Text(
                listOfNotNull(
                    stringResource(R.string.feed_plan_cost, plan.costPerPerson).takeIf { plan.costPerPerson > 0 },
                    pluralStringResource(R.plurals.feed_plan_joined, plan.joinedTotal, plan.joinedTotal)
                        .takeIf { plan.joinedTotal > 0 },
                    // Me gusta y comentarios del plan (specs/nv-74).
                    pluralStringResource(R.plurals.moment_likes, plan.likes, plan.likes).takeIf { plan.likes > 0 },
                    pluralStringResource(R.plurals.moment_comments, plan.comments, plan.comments)
                        .takeIf { plan.comments > 0 }
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("plan_post_meta_${plan.id}")
            )
        }
        // Apilados como en 29_PlanAmigo: lado a lado «Hacer mi versión» se cortaba.
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
            modifier = Modifier.fillMaxWidth().padding(start = Spacing.L, end = Spacing.L, bottom = Spacing.L)
        ) {
            if (plan.joinedByMe) {
                WhereverOutlinedButton(
                    text = stringResource(R.string.feed_joined_short),
                    onClick = { actions.onPlan(plan.id) },
                    tag = "plan_post_joined_${plan.id}",
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                WhereverPrimaryButton(
                    text = stringResource(R.string.feed_join),
                    onClick = { actions.onJoinPlan(plan.id) },
                    tag = "plan_post_join_${plan.id}",
                    modifier = Modifier.fillMaxWidth()
                )
            }
            WhereverOutlinedButton(
                text = stringResource(R.string.feed_make_mine),
                onClick = { actions.onCopyPlan(plan.id) },
                enabled = !copying,
                tag = "plan_post_copy_${plan.id}",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun StopLine(index: Int, stop: FriendPlanStop, zone: ZoneId) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
        Text(
            formatTime(stop.time, zone),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(STOP_TIME_WIDTH)
        )
        Text(
            stop.placeName ?: stringResource(R.string.feed_plan_stop, index + 1),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private val STOP_TIME_WIDTH = Spacing.XXL * 2

internal val PREVIEW_FRIEND_PLAN = FriendPlanPost(
    id = "pl1",
    name = "Domingo de jardín",
    date = "2026-12-07T06:00:00Z",
    author = FriendPlanAuthor("u1", "Mariana López", "mariana", null),
    stops = listOf(
        FriendPlanStop("2026-12-07T16:00:00Z", "p1", "Café Raíz"),
        FriendPlanStop("2026-12-07T19:00:00Z", "p2", "Jardín del Cerro")
    ),
    costPerPerson = 320,
    joinedTotal = 2,
    joinedFriends = emptyList(),
    likes = 0,
    comments = 0,
    joinedByMe = false
)

private val PREVIEW_FEED_ACTIONS = FriendsFeedActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {})

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun FriendPlanPostPreview() {
    WhereverTheme {
        Column(Modifier.background(MaterialTheme.colorScheme.background).padding(Spacing.L)) {
            FriendPlanPostCard(PREVIEW_FRIEND_PLAN, copying = false, actions = PREVIEW_FEED_ACTIONS)
        }
    }
}
