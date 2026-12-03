package com.wherever.mobile.feature.settings.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ConfirmDialog
import com.wherever.mobile.core.designsystem.ErrorBanner
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.FormScreen
import com.wherever.mobile.core.designsystem.LoadingState
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.SurfaceCard
import com.wherever.mobile.core.designsystem.ToggleRow
import com.wherever.mobile.core.designsystem.TopTitleRow
import com.wherever.mobile.core.designsystem.WhereverTextLink
import com.wherever.mobile.core.designsystem.WhereverTheme

/** 121 «Avisos por canal y teléfono» (specs/nv-90). */
@Composable
fun NotificationChannelsRoute(onBack: () -> Unit, viewModel: NotificationChannelsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    NotificationChannelsContent(
        state,
        NotificationChannelsActions(
            onBack = onBack,
            onRetry = viewModel::load,
            onPlansAndFriends = viewModel::setPlansAndFriends,
            onReminders = viewModel::setReminders,
            onEmailPromotions = viewModel::setEmailPromotions,
            onRemovePhone = viewModel::askRemovePhone
        )
    )
    if (state.confirmRemovePhone) {
        ConfirmDialog(
            title = stringResource(R.string.channels_phone_remove_title),
            message = stringResource(R.string.channels_phone_remove_body),
            confirmText = stringResource(R.string.channels_phone_remove),
            onConfirm = viewModel::removePhone,
            onDismiss = viewModel::dismissRemovePhone
        )
    }
}

@Composable
internal fun NotificationChannelsContent(state: NotificationChannelsUiState, actions: NotificationChannelsActions) {
    FormScreen {
        TopTitleRow(stringResource(R.string.channels_title), actions.onBack)
        val channels = state.channels
        when {
            channels != null -> {
                (state.error ?: state.loadError)?.let { ErrorBanner(it.asString()) }
                ChannelToggles(channels, enabled = !state.saving, actions)
                PhoneCard(channels.foundByPhone, enabled = !state.saving, actions.onRemovePhone)
            }
            state.loadError != null -> ErrorState(state.loadError.asString(), actions.onRetry)
            else -> LoadingState()
        }
    }
}

@Composable
private fun ChannelToggles(channels: NotificationChannels, enabled: Boolean, actions: NotificationChannelsActions) {
    Text(stringResource(R.string.channels_push), style = MaterialTheme.typography.titleMedium)
    SurfaceCard {
        ToggleRow(
            title = stringResource(R.string.channels_social),
            subtitle = stringResource(R.string.channels_social_detail),
            checked = channels.plansAndFriends,
            onCheckedChange = actions.onPlansAndFriends,
            enabled = enabled,
            tag = "channels_social"
        )
        ToggleRow(
            title = stringResource(R.string.channels_reminders),
            subtitle = stringResource(R.string.channels_reminders_detail),
            checked = channels.reminders,
            onCheckedChange = actions.onReminders,
            enabled = enabled,
            tag = "channels_reminders"
        )
    }
    Text(
        stringResource(R.string.channels_reservations_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(stringResource(R.string.channels_email), style = MaterialTheme.typography.titleMedium)
    SurfaceCard {
        ToggleRow(
            title = stringResource(R.string.channels_promotions),
            subtitle = stringResource(R.string.channels_promotions_detail),
            checked = channels.emailPromotions,
            onCheckedChange = actions.onEmailPromotions,
            enabled = enabled,
            tag = "channels_promotions"
        )
    }
}

@Composable
private fun PhoneCard(foundByPhone: Boolean, enabled: Boolean, onRemove: () -> Unit) {
    Text(stringResource(R.string.channels_phone), style = MaterialTheme.typography.titleMedium)
    SurfaceCard(modifier = Modifier.testTag("channels_phone")) {
        Column(modifier = Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(
                stringResource(if (foundByPhone) R.string.channels_phone_on else R.string.channels_phone_off),
                style = MaterialTheme.typography.bodyLarge
            )
            if (foundByPhone) {
                WhereverTextLink(
                    stringResource(R.string.channels_phone_remove),
                    onClick = onRemove,
                    enabled = enabled,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun NotificationChannelsPreview() {
    WhereverTheme {
        NotificationChannelsContent(
            NotificationChannelsUiState(
                NotificationChannels(
                    plansAndFriends = true,
                    reminders = true,
                    emailPromotions = false,
                    foundByPhone = true
                )
            ),
            NotificationChannelsActions()
        )
    }
}
