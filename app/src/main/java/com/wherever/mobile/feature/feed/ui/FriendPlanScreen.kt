package com.wherever.mobile.feature.feed.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.FormScreen
import com.wherever.mobile.core.designsystem.InfoBanner
import com.wherever.mobile.core.designsystem.LoadingState
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.SurfaceCard
import com.wherever.mobile.core.designsystem.TopTitleRow
import com.wherever.mobile.core.designsystem.WhereverBottomSheet
import com.wherever.mobile.core.designsystem.WhereverDialog
import com.wherever.mobile.core.designsystem.WhereverOutlinedButton
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverSnackbarHost
import com.wherever.mobile.core.designsystem.WhereverTextButton
import com.wherever.mobile.core.designsystem.WhereverTextLink
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.feature.plans.domain.Mobility
import com.wherever.mobile.feature.plans.domain.Plan
import com.wherever.mobile.feature.plans.domain.PlanStop
import com.wherever.mobile.feature.plans.ui.CostSummary
import com.wherever.mobile.feature.plans.ui.Timeline

data class FriendPlanNavigation(
    val onBack: () -> Unit,
    val onMyCopy: (String) -> Unit,
    /** Perfil de quien comentó o reaccionó (specs/nv-74). */
    val onPerson: (String) -> Unit = {}
)

data class FriendPlanActions(
    val onRetry: () -> Unit,
    val onAskJoin: () -> Unit,
    val onJoin: () -> Unit,
    val onDismissJoin: () -> Unit,
    val onCopy: () -> Unit,
    val onAskLeave: () -> Unit = {},
    val onLeave: () -> Unit = {},
    val onDismissLeave: () -> Unit = {}
)

/** 29_PlanAmigo, la hoja 14_MeApunto, «Ya no voy» y lo social del plan (specs/nv-74). */
@Composable
fun FriendPlanRoute(
    navigation: FriendPlanNavigation,
    viewModel: FriendPlanViewModel = hiltViewModel(),
    socialViewModel: PlanSocialViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val social by socialViewModel.state.collectAsStateWithLifecycle()
    val socialActions = socialViewModel.actions(navigation.onPerson)
    val snackbar = remember { SnackbarHostState() }
    val message = state.message?.asString()
    LaunchedEffect(viewModel) { viewModel.copied.collect(navigation.onMyCopy) }
    LaunchedEffect(message) {
        if (message != null) {
            snackbar.showSnackbar(message)
            viewModel.messageShown()
        }
    }
    Scaffold(snackbarHost = { WhereverSnackbarHost(snackbar) }) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            FriendPlanContent(
                state,
                navigation.onBack,
                FriendPlanActions(
                    viewModel::load,
                    viewModel::askJoin,
                    viewModel::join,
                    viewModel::dismissJoin,
                    viewModel::copy,
                    onAskLeave = viewModel::askLeave,
                    onLeave = viewModel::leave,
                    onDismissLeave = viewModel::dismissLeave
                ),
                social = { plan ->
                    PlanSocialSection(
                        social,
                        plan.comments,
                        socialActions,
                        socialViewModel::onDraft,
                        socialViewModel::send
                    )
                }
            )
        }
    }
    social.sheet?.let { ReactionsBottomSheet(it, socialActions) }
}

@Composable
internal fun FriendPlanContent(
    state: FriendPlanUiState,
    onBack: () -> Unit,
    actions: FriendPlanActions,
    social: @Composable (Plan) -> Unit = {}
) {
    val plan = state.plan
    when {
        state.loading && plan == null -> LoadingState()
        plan == null -> FormScreen {
            TopTitleRow(stringResource(R.string.feed_friend_plan_title), onBack)
            ErrorState(
                message = (state.error ?: UiText.Res(R.string.error_unknown)).asString(),
                onRetry = actions.onRetry,
                modifier = Modifier.testTag("friend_plan_error")
            )
        }
        else -> {
            FormScreen(
                footer = {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.fillMaxWidth()) {
                        if (state.joined) {
                            // Ya voy: «Ya no voy» con confirmación (specs/nv-74).
                            WhereverOutlinedButton(
                                text = stringResource(R.string.feed_leave),
                                onClick = actions.onAskLeave,
                                enabled = !state.leaving,
                                modifier = Modifier.fillMaxWidth(),
                                tag = "friend_plan_leave"
                            )
                        } else {
                            WhereverPrimaryButton(
                                text = stringResource(R.string.feed_join),
                                onClick = actions.onAskJoin,
                                icon = Icons.Outlined.Add,
                                modifier = Modifier.fillMaxWidth(),
                                tag = "friend_plan_join"
                            )
                        }
                        WhereverOutlinedButton(
                            text = stringResource(R.string.feed_make_mine),
                            onClick = actions.onCopy,
                            enabled = !state.copying,
                            icon = Icons.Outlined.Edit,
                            modifier = Modifier.fillMaxWidth(),
                            tag = "friend_plan_copy"
                        )
                    }
                }
            ) {
                TopTitleRow(plan.name, onBack)
                Text(
                    stringResource(R.string.feed_plan_date, plan.date),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("friend_plan_summary")
                )
                Timeline(plan.stops, plan.transfers, plan.mobility)
                CostSummary(plan.totalCost, plan.costPerPerson, plan.people)
                social(plan)
            }
            if (state.confirmJoin) JoinSheet(plan, state.joining, actions)
            if (state.confirmLeave) LeaveDialog(plan, state.leaving, actions)
        }
    }
}

/** «¿Ya no vas?»: salir del grupo del plan (specs/nv-74). */
@Composable
private fun LeaveDialog(plan: Plan, leaving: Boolean, actions: FriendPlanActions) {
    WhereverDialog(
        onDismissRequest = actions.onDismissLeave,
        title = { Text(stringResource(R.string.feed_leave_title, plan.name)) },
        text = { Text(stringResource(R.string.feed_leave_body)) },
        confirmButton = {
            WhereverTextButton(
                onClick = actions.onLeave,
                enabled = !leaving,
                modifier = Modifier.testTag("leave_confirm")
            ) {
                Text(stringResource(R.string.feed_leave))
            }
        },
        dismissButton = {
            WhereverTextButton(onClick = actions.onDismissLeave) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}

/** 14_MeApunto: la API apunta al plan completo (no por paradas), así que la hoja confirma el plan entero. */
@Composable
private fun JoinSheet(plan: Plan, joining: Boolean, actions: FriendPlanActions) {
    WhereverBottomSheet(onDismissRequest = actions.onDismissJoin, tag = "join_sheet") {
        Text(
            stringResource(R.string.feed_join_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        SurfaceCard {
            Text(
                plan.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth().padding(Spacing.L)
            )
            Text(
                pluralStringResource(R.plurals.feed_join_stops, plan.stops.size, plan.stops.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.L).padding(bottom = Spacing.L)
            )
        }
        InfoBanner(stringResource(R.string.feed_join_info))
        WhereverPrimaryButton(
            text = stringResource(R.string.feed_join_confirm),
            onClick = actions.onJoin,
            loading = joining,
            tag = "join_confirm"
        )
        WhereverTextLink(
            stringResource(R.string.feed_not_now),
            onClick = actions.onDismissJoin,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun FriendPlanPreview() {
    WhereverTheme {
        FriendPlanContent(
            FriendPlanUiState(loading = false, plan = PREVIEW_PLAN),
            onBack = {},
            actions = FriendPlanActions({}, {}, {}, {}, {})
        )
    }
}

/** 29_PlanAmigo de quien ya va: «Ya no voy» y lo social del plan (specs/nv-74). */
@Preview
@Composable
internal fun FriendPlanGoingPreview() {
    WhereverTheme {
        FriendPlanContent(
            FriendPlanUiState(loading = false, plan = PREVIEW_PLAN.copy(likes = 3, comments = 2), joined = true),
            onBack = {},
            actions = FriendPlanActions({}, {}, {}, {}, {}),
            social = { plan ->
                PlanSocialSection(
                    MomentSocialUiState(
                        liked = true,
                        likes = plan.likes,
                        comments = PREVIEW_COMMENTS,
                        commentsLoading = false
                    ),
                    plan.comments,
                    MomentSocialActions(),
                    onDraft = {},
                    onSend = {}
                )
            }
        )
    }
}

private val PREVIEW_PLAN = Plan(
    id = "pl1",
    name = "Sábado de cafés",
    date = "2026-11-21",
    people = 4,
    budget = 500,
    mobility = Mobility.WALK,
    stops = listOf(
        previewStop("s1", "Café Raíz", "cafeteria", "2026-11-21T15:00:00Z"),
        previewStop("s2", "Jardín del Cerro", "entretenimiento", "2026-11-21T17:00:00Z"),
        previewStop("s3", "Fonda Doña Meche", "restaurante", "2026-11-21T20:00:00Z")
    ),
    transfers = emptyList(),
    totalCost = PREVIEW_TOTAL,
    costPerPerson = PREVIEW_PER_PERSON,
    isPublic = true,
    version = 1
)

private const val PREVIEW_TOTAL = 1680
private const val PREVIEW_PER_PERSON = 420
private const val PREVIEW_MINUTES = 90

private fun previewStop(id: String, name: String, category: String, arrives: String) = PlanStop(
    id = id,
    placeId = "p_$id",
    name = name,
    category = category,
    arrives = arrives,
    minutes = PREVIEW_MINUTES,
    price = 0
)
