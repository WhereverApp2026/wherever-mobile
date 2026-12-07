package com.wherever.mobile.feature.offline.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.InfoBanner
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.WhereverTextLink
import com.wherever.mobile.feature.offline.domain.OfflineAction
import com.wherever.mobile.feature.offline.domain.OfflineActionStatus
import com.wherever.mobile.feature.offline.domain.OfflineActionType

/** 89_SinConexion: «Datos guardados» con la hora, los cambios por enviar y «Reintentar». */
@Composable
fun SavedDataBanner(savedAt: String, pending: Int, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        val saved = stringResource(R.string.offline_saved_at, savedAt)
        val text = if (pending > 0) {
            saved + "\n" + pluralStringResource(R.plurals.offline_pending, pending, pending)
        } else {
            saved
        }
        InfoBanner(text, icon = ImageVector.vectorResource(R.drawable.ic_wifi_off), tag = "offline_saved")
        WhereverTextLink(
            stringResource(R.string.common_retry),
            onRetry,
            modifier = Modifier.testTag("offline_retry")
        )
    }
}

/** Una acción hecha sin red que el servidor no aplicó: conflicto o rechazo, con «Entendido». */
@Composable
fun OfflineIssueBanner(action: OfflineAction, onDismiss: (String) -> Unit, modifier: Modifier = Modifier) {
    val name = stringResource(
        when (action.type) {
            OfflineActionType.RENAME -> R.string.offline_action_rename
            OfflineActionType.REMOVE_STOP -> R.string.offline_action_remove_stop
        }
    )
    val text = when {
        action.status == OfflineActionStatus.CONFLICT -> stringResource(R.string.offline_conflict, name)
        action.message.isNullOrBlank() -> stringResource(R.string.offline_rejected, name)
        else -> stringResource(R.string.offline_rejected_reason, name, action.message)
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        InfoBanner(
            text,
            container = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            tag = "offline_issue"
        )
        WhereverTextLink(
            stringResource(R.string.offline_dismiss),
            { onDismiss(action.clientId) },
            modifier = Modifier.testTag("offline_issue_dismiss")
        )
    }
}
