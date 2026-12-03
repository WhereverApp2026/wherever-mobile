package com.wherever.mobile.feature.groups.ui

import android.content.res.Configuration
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ConfirmDialog
import com.wherever.mobile.core.designsystem.ErrorBanner
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.FormScreen
import com.wherever.mobile.core.designsystem.InfoBanner
import com.wherever.mobile.core.designsystem.LabeledTextField
import com.wherever.mobile.core.designsystem.LoadingState
import com.wherever.mobile.core.designsystem.TopTitleRow
import com.wherever.mobile.core.designsystem.WhereverOutlinedButton
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverTextLink
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.feature.groups.domain.GroupMember

data class GroupAdminNavigation(
    val onBack: () -> Unit = {},
    /** 43_CrearGrupo en modo invitar: plan y grupo. */
    val onInvite: (planId: String, groupId: String) -> Unit = { _, _ -> },
    val onGone: () -> Unit = {}
)

internal data class GroupAdminActions(
    val onRetry: () -> Unit = {},
    val onName: (String) -> Unit = {},
    val onSaveName: () -> Unit = {},
    val onRemove: (GroupMember) -> Unit = {},
    val onDelete: () -> Unit = {}
)

/** 119 «Administrar grupo» (specs/nv-88): solo el organizador; a los demás los regresa a 46_Grupo. */
@Composable
fun GroupAdminRoute(navigation: GroupAdminNavigation, viewModel: GroupDetailViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.load()
        onPauseOrDispose { }
    }
    LaunchedEffect(state.gone) { if (state.gone) navigation.onGone() }
    val notOrganizer = state.group?.iAmOrganizer == false
    LaunchedEffect(notOrganizer) { if (notOrganizer) navigation.onBack() }
    if (!notOrganizer) {
        GroupAdminContent(
            state = state,
            navigation = navigation,
            actions = GroupAdminActions(
                onRetry = viewModel::load,
                onName = viewModel::onName,
                onSaveName = viewModel::saveName,
                onRemove = viewModel::askRemove,
                onDelete = viewModel::askDelete
            )
        )
    }
    state.confirmRemove?.let { member ->
        ConfirmDialog(
            title = stringResource(R.string.group_detail_remove_title, member.name),
            message = stringResource(R.string.group_detail_remove_body),
            confirmText = stringResource(R.string.group_detail_remove),
            onConfirm = viewModel::remove,
            onDismiss = viewModel::dismissConfirm
        )
    }
    if (state.confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.group_admin_delete_title),
            message = stringResource(R.string.group_admin_delete_body),
            confirmText = stringResource(R.string.group_admin_delete),
            onConfirm = viewModel::delete,
            onDismiss = viewModel::dismissConfirm
        )
    }
}

@Composable
internal fun GroupAdminContent(
    state: GroupDetailUiState,
    navigation: GroupAdminNavigation,
    actions: GroupAdminActions
) {
    val group = state.group
    if (group == null) {
        FormScreen {
            TopTitleRow(stringResource(R.string.group_admin_title), navigation.onBack)
            if (state.loadError != null) {
                ErrorState(state.loadError.asString(), actions.onRetry)
            } else {
                LoadingState()
            }
        }
        return
    }
    FormScreen(
        footer = {
            WhereverTextLink(
                stringResource(R.string.group_admin_delete),
                onClick = actions.onDelete,
                enabled = !state.busy,
                color = MaterialTheme.colorScheme.error
            )
        }
    ) {
        TopTitleRow(stringResource(R.string.group_admin_title), navigation.onBack)
        Text(
            stringResource(R.string.group_admin_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        state.message?.let { InfoBanner(it.asString(), icon = Icons.Outlined.Check, tag = "group_admin_message") }
        state.error?.let { ErrorBanner(it.asString()) }
        val name = state.nameDraft ?: group.name.orEmpty()
        LabeledTextField(
            label = stringResource(R.string.group_detail_name),
            value = name,
            onValueChange = actions.onName,
            placeholder = stringResource(R.string.group_detail_name_hint),
            supporting = stringResource(R.string.group_detail_name_count, name.length, MAX_GROUP_NAME),
            modifier = Modifier.testTag("group_admin_name")
        )
        if (state.nameDraft != null) {
            WhereverPrimaryButton(
                text = stringResource(R.string.common_save),
                onClick = actions.onSaveName,
                enabled = state.canSaveName,
                loading = state.busy,
                tag = "group_admin_save"
            )
        }
        Text(
            pluralStringResource(R.plurals.groups_people, state.members.size, state.members.size),
            style = MaterialTheme.typography.titleMedium
        )
        state.members.forEach { member ->
            MemberRow(member, canRemove = !member.organizer && !state.busy, actions.onRemove)
        }
        WhereverOutlinedButton(
            text = stringResource(R.string.group_admin_add),
            onClick = { navigation.onInvite(group.planId, group.id) },
            enabled = !state.busy,
            tag = "group_admin_add"
        )
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun GroupAdminPreview() {
    WhereverTheme {
        GroupAdminContent(
            GroupDetailUiState(loading = false, group = PREVIEW_GROUPS.first().copy(iAmOrganizer = true)),
            GroupAdminNavigation(),
            GroupAdminActions()
        )
    }
}
