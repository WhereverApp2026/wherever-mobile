package com.wherever.mobile.feature.friends.ui

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ErrorBanner
import com.wherever.mobile.core.designsystem.FormScreen
import com.wherever.mobile.core.designsystem.Gold
import com.wherever.mobile.core.designsystem.InlineProgress
import com.wherever.mobile.core.designsystem.SegmentedControl
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.SurfaceCard
import com.wherever.mobile.core.designsystem.WhereverTextLink
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.feature.feed.domain.Moment
import com.wherever.mobile.feature.feed.domain.MomentAuthor
import com.wherever.mobile.feature.friends.domain.PersonBadge
import com.wherever.mobile.feature.friends.domain.PersonCounters
import com.wherever.mobile.feature.friends.domain.PersonPlan
import com.wherever.mobile.feature.friends.domain.PersonPlanStop
import com.wherever.mobile.feature.friends.domain.PersonReview
import com.wherever.mobile.feature.profile.ui.ProfileGrid
import com.wherever.mobile.feature.profile.ui.ProfileTile

/** Planes, amigos y reseñas de 26_PerfilAmigo; «—» si su privacidad no deja ver el número. */
@Composable
internal fun PersonCountersRow(counters: PersonCounters) {
    SurfaceCard(modifier = Modifier.testTag("person_counters")) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.M)) {
            Counter(counters.plans, stringResource(R.string.profile_count_plans), Modifier.weight(1f))
            Counter(counters.friends, stringResource(R.string.profile_count_friends), Modifier.weight(1f))
            Counter(counters.reviews, stringResource(R.string.profile_count_reviews), Modifier.weight(1f))
        }
    }
}

@Composable
private fun Counter(value: Int?, label: String, modifier: Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(
            value?.toString() ?: stringResource(R.string.profile_count_unknown),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun PersonTabsSection(state: PersonTabsUiState, actions: PersonTabsActions) {
    SegmentedControl(
        options = listOf(
            stringResource(R.string.person_tab_moments),
            stringResource(R.string.profile_tab_plans),
            stringResource(R.string.person_tab_reviews)
        ),
        selectedIndex = state.tab.ordinal,
        onSelect = { actions.onTab(PersonTab.entries[it]) },
        modifier = Modifier.testTag("person_tabs")
    )
    if (state.isPrivate(state.tab)) {
        PrivateTab(state)
        return
    }
    when (state.tab) {
        PersonTab.MOMENTS -> TabBody(state.moments, R.string.person_empty_moments, actions) { items ->
            ProfileGrid(items.map { ProfileTile(it.id, it.text.orEmpty(), it.imageUrl) }) { actions.onMoment(it.id) }
        }
        PersonTab.PLANS -> TabBody(state.plans, R.string.person_empty_plans, actions) { items ->
            items.forEach { PlanCard(it, actions.onPlan) }
        }
        PersonTab.REVIEWS -> TabBody(state.reviews, R.string.person_empty_reviews, actions) { items ->
            items.forEach { ReviewCard(it, actions.onPlace) }
        }
    }
}

@Composable
private fun <T> TabBody(
    page: TabPage<T>,
    empty: Int,
    actions: PersonTabsActions,
    content: @Composable (List<T>) -> Unit
) {
    when {
        page.loading || !page.loaded && page.error == null -> Progress()
        page.error != null && page.items.isEmpty() -> Retry(page.error.asString(), actions.onRetry)
        page.items.isEmpty() -> Hint(stringResource(empty), "person_tab_empty")
        else -> {
            content(page.items)
            page.error?.let { ErrorBanner(it.asString()) }
            if (page.cursor != null) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                    WhereverTextLink(
                        stringResource(R.string.person_more),
                        onClick = actions.onMore,
                        enabled = !page.loadingMore,
                        modifier = Modifier.testTag("person_more")
                    )
                }
            }
        }
    }
}

@Composable
private fun PrivateTab(state: PersonTabsUiState) {
    val text = when {
        state.counters.hidden -> R.string.person_private
        state.tab == PersonTab.PLANS -> R.string.person_private_plans
        else -> R.string.person_private_reviews
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
        modifier = Modifier.fillMaxWidth().padding(Spacing.L).testTag("person_private")
    ) {
        Icon(
            Icons.Outlined.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(Sizes.IconXL)
        )
        Text(
            stringResource(text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PlanCard(plan: PersonPlan, onOpen: (String) -> Unit) {
    SurfaceCard(
        modifier = Modifier
            .clickable(role = Role.Button) { onOpen(plan.id) }
            .testTag("person_plan_${plan.id}")
    ) {
        Column(modifier = Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Text(plan.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                plan.stops.mapNotNull { it.placeName }.joinToString(" · ")
                    .ifEmpty { pluralStringResource(R.plurals.person_plan_stops, plan.stops.size, plan.stops.size) },
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                stringResource(R.string.person_plan_cost, plan.costPerPerson),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ReviewCard(review: PersonReview, onPlace: (String) -> Unit) {
    SurfaceCard(
        modifier = Modifier
            .clickable(role = Role.Button, enabled = review.placeId.isNotBlank()) { onPlace(review.placeId) }
            .testTag("person_review_${review.id}")
    ) {
        Column(modifier = Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    review.placeName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Outlined.Star, contentDescription = null, tint = Gold, modifier = Modifier.size(Sizes.IconS))
                Text(
                    stringResource(R.string.person_review_rating, review.rating),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            review.comment?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            review.reply?.let {
                Text(
                    stringResource(R.string.person_review_reply, it),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun Progress() {
    Box(Modifier.fillMaxWidth().padding(Spacing.XL), contentAlignment = Alignment.Center) {
        InlineProgress(Modifier.size(Sizes.IconXL))
    }
}

@Composable
internal fun Retry(message: String, onRetry: () -> Unit) {
    ErrorBanner(message)
    WhereverTextLink(
        stringResource(R.string.common_retry),
        onClick = onRetry,
        modifier = Modifier.testTag("person_retry")
    )
}

@Composable
internal fun Hint(text: String, tag: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(Spacing.L).testTag(tag)
    )
}

private val PREVIEW_COUNTERS = PersonCounters(plans = 3, friends = 12, reviews = 2)

internal val PREVIEW_PERSON_BADGES = listOf(
    PersonBadge("resenista", "Reseñista", "2026-11-22T19:40:06Z"),
    PersonBadge("anfitrion_grupo", "Anfitrión de grupo", "2026-11-23T03:00:04Z"),
    PersonBadge("racha_3", "Racha de 3 semanas", "2026-12-02T04:34:43Z")
)

internal val PREVIEW_PERSON_TABS = PersonTabsUiState(
    started = true,
    counters = PREVIEW_COUNTERS,
    tab = PersonTab.PLANS,
    moments = TabPage(
        listOf(Moment("m1", MomentAuthor("u2", "qa_b", null), null, "Tacos al pastor", null, null, "", false)),
        loaded = true
    ),
    plans = TabPage(
        listOf(
            PersonPlan(
                "p1",
                "Domingo de jardín",
                people = 3,
                costPerPerson = 320,
                copies = 1,
                stops = listOf(PersonPlanStop("Restaurante Cafe Madero", null), PersonPlanStop("Jardín", null))
            )
        ),
        cursor = "c2",
        loaded = true
    ),
    reviews = TabPage(
        listOf(
            PersonReview(
                "r1",
                "n1",
                "Restaurante Cafe Madero",
                rating = 5,
                comment = "Muy buena comida y atención rápida.",
                createdAt = "2026-11-25T18:19:03Z",
                reply = "¡Gracias por venir!"
            )
        ),
        loaded = true
    )
)

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun PersonTabsPreview() {
    WhereverTheme {
        FormScreen {
            PersonCountersRow(PREVIEW_COUNTERS)
            PersonBadgeRow(PREVIEW_PERSON_BADGES.take(2), total = 3) {}
            PersonTabsSection(PREVIEW_PERSON_TABS, PersonTabsActions())
        }
    }
}

@Preview
@Composable
internal fun PersonReviewsPreview() {
    WhereverTheme {
        FormScreen { PersonTabsSection(PREVIEW_PERSON_TABS.copy(tab = PersonTab.REVIEWS), PersonTabsActions()) }
    }
}

@Preview
@Composable
internal fun PersonPrivatePreview() {
    WhereverTheme {
        FormScreen {
            PersonCountersRow(PersonCounters(null, null, null))
            PersonTabsSection(PersonTabsUiState(started = true), PersonTabsActions())
        }
    }
}
