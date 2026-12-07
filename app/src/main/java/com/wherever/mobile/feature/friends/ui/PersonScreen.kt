package com.wherever.mobile.feature.friends.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.BackCircleButton
import com.wherever.mobile.core.designsystem.ConfirmDialog
import com.wherever.mobile.core.designsystem.ErrorBanner
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.FormScreen
import com.wherever.mobile.core.designsystem.GenericAvatar
import com.wherever.mobile.core.designsystem.LoadingState
import com.wherever.mobile.core.designsystem.NavRow
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.ToggleRow
import com.wherever.mobile.core.designsystem.WhereverBottomSheet
import com.wherever.mobile.core.designsystem.WhereverOutlinedButton
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.feature.friends.domain.PersonDetail
import com.wherever.mobile.feature.friends.domain.Relation
import com.wherever.mobile.feature.profile.ui.ProfileAvatar

/** 26_PerfilAmigo con la hoja 27_AmigoOpc (US-233, US-238). */
@Composable
fun PersonRoute(
    onBack: () -> Unit,
    onBlocked: () -> Unit,
    onInvitePlan: (id: String, name: String) -> Unit = { _, _ -> },
    onMessage: (id: String, name: String) -> Unit = { _, _ -> },
    content: PersonContentNavigation = PersonContentNavigation(),
    viewModel: PersonViewModel = hiltViewModel(),
    tabsViewModel: PersonTabsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val tabs by tabsViewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.blocked) { if (state.blocked) onBlocked() }
    val detail = state.detail
    // Las pestañas esperan al perfil: con su privacidad cerrada no se pide ninguna lista (specs/nv-77).
    LaunchedEffect(detail?.counters) { detail?.let { tabsViewModel.start(it.counters) } }
    val tabActions = PersonTabsActions(
        onTab = tabsViewModel::select,
        onRetry = tabsViewModel::retry,
        onMore = tabsViewModel::loadMore,
        onMoment = content.onMoment,
        onPlan = content.onPlan,
        onPlace = content.onPlace,
        onBadges = tabsViewModel::openBadges
    )
    val loadError = state.loadError
    when {
        state.loading -> LoadingState()
        state.notFound -> PersonNotFound(onBack)
        detail == null && loadError != null -> FormScreen {
            BackCircleButton(onClick = onBack)
            ErrorState(loadError.asString(), viewModel::load)
        }
        detail != null -> PersonContent(
            detail,
            state,
            viewModel,
            onBack,
            PersonLinks(
                onInvitePlan = { onInvitePlan(detail.person.id, detail.person.name.substringBefore(' ')) },
                onMessage = { onMessage(detail.person.id, detail.person.name) }
            ),
            tabs = {
                PersonCountersRow(detail.counters)
                PersonBadgeRow(detail.highlightedBadges, detail.badgesTotal, tabActions.onBadges)
                PersonTabsSection(tabs, tabActions)
            }
        )
    }
    if (tabs.badgesOpen) PersonBadgesSheet(tabs, tabsViewModel::loadBadges, tabsViewModel::closeBadges)
    if (state.options && detail != null) {
        FriendOptionsSheet(
            detail = detail,
            working = state.working,
            error = state.error?.asString(),
            actions = FriendOptionsActions(
                onMute = viewModel::setMuted,
                onRemove = viewModel::askRemove,
                onBlock = viewModel::askBlock,
                onDismiss = viewModel::closeOptions
            )
        )
    }
    when (state.confirm) {
        PersonConfirm.REMOVE -> ConfirmDialog(
            title = stringResource(R.string.friends_remove_title, detail?.person?.name.orEmpty()),
            message = stringResource(R.string.friends_remove_message),
            confirmText = stringResource(R.string.friends_remove),
            onConfirm = viewModel::confirm,
            onDismiss = viewModel::dismissConfirm
        )
        PersonConfirm.BLOCK -> ConfirmDialog(
            title = stringResource(R.string.friends_block_title, detail?.person?.name.orEmpty()),
            message = stringResource(R.string.friends_block_message),
            confirmText = stringResource(R.string.friends_block),
            onConfirm = viewModel::confirm,
            onDismiss = viewModel::dismissConfirm
        )
        null -> Unit
    }
}

/** Perfil de una cuenta borrada o de un id que no existe: el mismo 404 (backend nv-104, specs/nv-92 D-92f). */
@Composable
internal fun PersonNotFound(onBack: () -> Unit) {
    FormScreen {
        BackCircleButton(onClick = onBack)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.L),
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.XXL).testTag("person_not_found")
        ) {
            GenericAvatar(size = Sizes.AvatarL)
            Text(
                stringResource(R.string.friends_person_not_found),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Text(
                stringResource(R.string.friends_person_not_found_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            WhereverOutlinedButton(text = stringResource(R.string.common_back), onClick = onBack)
        }
    }
}

@Preview
@Composable
internal fun PersonNotFoundPreview() {
    WhereverTheme { PersonNotFound(onBack = {}) }
}

@Composable
private fun PersonContent(
    detail: PersonDetail,
    state: PersonUiState,
    viewModel: PersonViewModel,
    onBack: () -> Unit,
    links: PersonLinks,
    /** Contadores, insignias y pestañas (specs/nv-77). */
    tabs: @Composable () -> Unit
) {
    FormScreen(footer = { Actions(detail.relation, state, viewModel, links) }) {
        BackCircleButton(onClick = onBack)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
            modifier = Modifier.fillMaxWidth()
        ) {
            ProfileAvatar(detail.person.name, detail.person.photoUrl, size = Sizes.AvatarXL)
            Text(
                detail.person.name,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.testTag("person_name")
            )
            detail.person.username?.let {
                Text(
                    stringResource(R.string.friends_username_at, it),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                relationLabel(detail.relation),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("person_relation")
            )
            FriendFacts(detail)
            detail.description?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("person_bio")
                )
            }
        }
        state.error?.let { ErrorBanner(it.asString()) }
        tabs()
    }
}

/** A dónde llevan las pestañas de 26_PerfilAmigo (specs/nv-77). */
data class PersonContentNavigation(
    val onMoment: (String) -> Unit = {},
    val onPlan: (String) -> Unit = {},
    val onPlace: (String) -> Unit = {}
)

@Composable
private fun FriendFacts(detail: PersonDetail) {
    detail.level?.let { Text(stringResource(R.string.friends_level, it)) }
    detail.mutualFriends?.let {
        Text(
            pluralStringResource(R.plurals.friends_mutual, it, it),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    detail.mutualGroups?.takeIf { it > 0 }?.let {
        Text(
            pluralStringResource(R.plurals.friends_mutual_groups, it, it),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Actions(relation: Relation, state: PersonUiState, viewModel: PersonViewModel, links: PersonLinks) {
    val working = state.working
    val hasFriendship = state.friendshipId != null
    when (relation) {
        Relation.NONE -> WhereverPrimaryButton(
            stringResource(R.string.friends_add_person),
            viewModel::add,
            loading = working,
            tag = "person_add"
        )
        Relation.REQUEST_SENT -> WhereverOutlinedButton(
            stringResource(R.string.friends_cancel_request),
            viewModel::cancelRequest,
            enabled = !working && hasFriendship,
            tag = "person_cancel"
        )
        Relation.REQUEST_RECEIVED -> {
            WhereverPrimaryButton(
                stringResource(R.string.friends_accept),
                viewModel::accept,
                enabled = hasFriendship,
                loading = working,
                tag = "person_accept"
            )
            WhereverOutlinedButton(
                stringResource(R.string.friends_reject),
                viewModel::reject,
                enabled = !working && hasFriendship,
                tag = "person_reject"
            )
        }
        Relation.FRIEND -> {
            // ChatAmigo e InvitarPlan (specs/nv-25).
            WhereverPrimaryButton(
                stringResource(R.string.person_message),
                links.onMessage,
                enabled = !working,
                tag = "person_message"
            )
            WhereverOutlinedButton(
                stringResource(R.string.person_invite_plan),
                links.onInvitePlan,
                enabled = !working,
                tag = "person_invite_plan"
            )
            WhereverOutlinedButton(
                stringResource(R.string.friends_options_button),
                viewModel::openOptions,
                enabled = !working && hasFriendship,
                icon = Icons.Outlined.Check,
                tag = "person_options"
            )
        }
    }
}

/** Salidas del perfil de un amigo: ChatAmigo e InvitarPlan. */
private data class PersonLinks(val onInvitePlan: () -> Unit, val onMessage: () -> Unit)

/** 27_AmigoOpc: Silenciar, Eliminar de mis amigos y Bloquear. Invitar a un plan va en el perfil (InvitarPlan). */
@Composable
internal fun FriendOptionsSheet(detail: PersonDetail, working: Boolean, error: String?, actions: FriendOptionsActions) {
    WhereverBottomSheet(onDismissRequest = actions.onDismiss, tag = "person_options_sheet") {
        FriendOptionsContent(detail, working, error, actions)
    }
}

/** Contenido de 27_AmigoOpc, aparte de la hoja para probarlo sin la ventana modal. */
@Composable
internal fun FriendOptionsContent(
    detail: PersonDetail,
    working: Boolean,
    error: String?,
    actions: FriendOptionsActions
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        Text(detail.person.name, style = MaterialTheme.typography.titleLarge)
        ToggleRow(
            title = stringResource(R.string.friends_mute),
            subtitle = stringResource(R.string.friends_mute_hint),
            checked = detail.muted,
            onCheckedChange = actions.onMute,
            enabled = !working,
            tag = "person_mute"
        )
        NavRow(
            title = stringResource(R.string.friends_remove),
            onClick = actions.onRemove,
            titleColor = MaterialTheme.colorScheme.error,
            tag = "person_remove"
        )
        NavRow(
            title = stringResource(R.string.friends_block),
            onClick = actions.onBlock,
            titleColor = MaterialTheme.colorScheme.error,
            tag = "person_block"
        )
        error?.let { ErrorBanner(it) }
    }
}
