package com.wherever.mobile.feature.groups.ui

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ChipGroup
import com.wherever.mobile.core.designsystem.ErrorBanner
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.FormScreen
import com.wherever.mobile.core.designsystem.LoadingState
import com.wherever.mobile.core.designsystem.Radius
import com.wherever.mobile.core.designsystem.SelectChip
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.StatusPill
import com.wherever.mobile.core.designsystem.Strokes
import com.wherever.mobile.core.designsystem.TopTitleRow
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.feature.plans.domain.Alternative
import com.wherever.mobile.feature.plans.domain.Mobility
import com.wherever.mobile.feature.plans.domain.Plan
import com.wherever.mobile.feature.plans.domain.PlanStop
import com.wherever.mobile.feature.plans.ui.PlaceAvatar
import com.wherever.mobile.feature.plans.ui.priceText

/** «Proponer votación» desde 48_Votar, solo para quien organiza (specs/nv-76). */
@Composable
fun CreateVoteRoute(onBack: () -> Unit, onCreated: () -> Unit, viewModel: CreateVoteViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.created.collect { onCreated() } }
    CreateVoteContent(
        state,
        CreateVoteActions(
            onBack = onBack,
            onRetry = viewModel::load,
            onStop = viewModel::selectStop,
            onToggle = viewModel::toggle,
            onDeadline = viewModel::selectDeadline,
            onSend = viewModel::send
        )
    )
}

@Composable
internal fun CreateVoteContent(state: CreateVoteUiState, actions: CreateVoteActions) {
    FormScreen {
        TopTitleRow(stringResource(R.string.vote_create_title), actions.onBack)
        when {
            state.loading -> LoadingState()
            state.loadError != null -> ErrorState(state.loadError.asString(), actions.onRetry)
            state.notOrganizer -> Hint(stringResource(R.string.vote_create_not_organizer), "vote_create_not_organizer")
            state.stops.isEmpty() -> Hint(stringResource(R.string.vote_create_no_stops), "vote_create_no_stops")
            else -> CreateVoteForm(state, actions)
        }
    }
}

@Composable
private fun CreateVoteForm(state: CreateVoteUiState, actions: CreateVoteActions) {
    state.error?.let { ErrorBanner(it.asString()) }
    SectionTitle(stringResource(R.string.vote_create_stop))
    ChipGroup {
        state.stops.forEachIndexed { index, stop ->
            SelectChip(
                text = stringResource(R.string.vote_create_stop_chip, index + 1, stop.name),
                selected = stop.id == state.stopId,
                onClick = { actions.onStop(stop.id) },
                tag = "vote_create_stop_${stop.id}"
            )
        }
    }
    val stop = state.stop
    if (stop == null) {
        Hint(stringResource(R.string.vote_create_pick_stop), "vote_create_pick_stop")
        return
    }
    SectionTitle(stringResource(R.string.vote_create_places))
    Hint(stringResource(R.string.vote_create_places_hint), "vote_create_places_hint")
    CurrentPlaceRow(stop)
    when {
        state.loadingAlternatives -> LoadingState()
        state.alternativesError != null -> ErrorState(state.alternativesError.asString(), { actions.onStop(stop.id) })
        state.alternatives.isEmpty() ->
            Hint(stringResource(R.string.vote_create_no_alternatives), "vote_create_no_alternatives")
        else -> state.alternatives.forEach { alt ->
            ProposalRow(
                alt = alt,
                checked = alt.placeId in state.picked,
                enabled = alt.placeId in state.picked || state.picked.size < VOTE_MAX_PROPOSALS,
                onToggle = { actions.onToggle(alt.placeId) }
            )
        }
    }
    SectionTitle(stringResource(R.string.vote_create_deadline))
    ChipGroup {
        VoteDeadline.entries.forEach { deadline ->
            SelectChip(
                text = stringResource(deadline.label()),
                selected = deadline == state.deadline,
                onClick = { actions.onDeadline(deadline) },
                tag = "vote_deadline_${deadline.name.lowercase()}"
            )
        }
    }
    WhereverPrimaryButton(
        text = stringResource(R.string.vote_create_send),
        onClick = actions.onSend,
        enabled = state.canSend,
        loading = state.sending,
        tag = "vote_create_send"
    )
}

private fun VoteDeadline.label(): Int = when (this) {
    VoteDeadline.MINUTES_30 -> R.string.vote_deadline_30_minutes
    VoteDeadline.HOURS_2 -> R.string.vote_deadline_2_hours
    VoteDeadline.DAY_1 -> R.string.vote_deadline_1_day
    VoteDeadline.DAYS_3 -> R.string.vote_deadline_3_days
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

@Composable
private fun Hint(text: String, tag: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag(tag)
    )
}

@Composable
private fun CurrentPlaceRow(stop: PlanStop) {
    PlaceCard(selected = true, modifier = Modifier.testTag("vote_create_current")) {
        PlaceAvatar(stop.name, stop.photoUrl)
        Spacer(Modifier.width(Spacing.M))
        Text(stop.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        StatusPill(stringResource(R.string.vote_create_current))
    }
}

@Composable
private fun ProposalRow(alt: Alternative, checked: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    PlaceCard(
        selected = checked,
        modifier = Modifier
            .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = { onToggle() })
            .testTag("vote_create_option_${alt.placeId}")
    ) {
        PlaceAvatar(alt.name, alt.coverUrl)
        Spacer(Modifier.width(Spacing.M))
        Column(modifier = Modifier.weight(1f)) {
            Text(alt.name, style = MaterialTheme.typography.titleSmall)
            Text(
                if (alt.extraMinutes < 0) {
                    stringResource(R.string.plan_alternative_line_less, priceText(0, alt.priceLevel), -alt.extraMinutes)
                } else {
                    stringResource(R.string.plan_alternative_line, priceText(0, alt.priceLevel), alt.extraMinutes)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun PlaceCard(selected: Boolean, modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(Radius.Field),
        border = BorderStroke(
            if (selected) Strokes.Thin else Strokes.Hairline,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth().then(modifier)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(Spacing.M)) { content() }
    }
}

private val PREVIEW_PLAN = Plan(
    id = "p1",
    name = "Sábado de cafés",
    date = "2026-12-12T06:00:00Z",
    people = 4,
    budget = 1_500,
    mobility = Mobility.WALK,
    stops = listOf(
        PlanStop("s1", "n1", "Café Tacuba", "restaurante", "2026-12-12T22:00:00Z", minutes = 60, price = 180),
        PlanStop("s2", "n2", "Museo Soumaya", "museo", "2026-12-12T23:30:00Z", minutes = 90, price = 0)
    ),
    transfers = emptyList(),
    totalCost = 720,
    costPerPerson = 180,
    isPublic = false,
    version = 1
)

internal val PREVIEW_CREATE_VOTE = CreateVoteUiState(
    loading = false,
    plan = PREVIEW_PLAN,
    stopId = "s1",
    alternatives = listOf(
        Alternative("n3", "La Casa de Toño", "restaurante", distanceMeters = 400.0, extraMinutes = 5, priceLevel = 1),
        Alternative("n4", "El Cardenal", "restaurante", distanceMeters = 900.0, extraMinutes = 12, priceLevel = 2)
    ),
    picked = listOf("n3")
)

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun CreateVotePreview() {
    WhereverTheme { CreateVoteContent(PREVIEW_CREATE_VOTE, CreateVoteActions()) }
}

@Preview
@Composable
internal fun CreateVoteNoAlternativesPreview() {
    WhereverTheme {
        CreateVoteContent(
            PREVIEW_CREATE_VOTE.copy(alternatives = emptyList(), picked = emptyList()),
            CreateVoteActions()
        )
    }
}
