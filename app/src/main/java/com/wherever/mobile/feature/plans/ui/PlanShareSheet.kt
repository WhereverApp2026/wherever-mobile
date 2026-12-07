package com.wherever.mobile.feature.plans.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ConfirmDialog
import com.wherever.mobile.core.designsystem.InlineProgress
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.SurfaceCard
import com.wherever.mobile.core.designsystem.WhereverBottomSheet
import com.wherever.mobile.core.designsystem.WhereverOutlinedButton
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.core.ui.formatDate
import com.wherever.mobile.feature.plans.domain.ShareLink
import java.time.ZoneId

/** 42_Compartir: el enlace del plan, compartirlo, copiarlo o dejar de compartirlo. */
@Composable
internal fun PlanShareSheet(sheet: ShareSheet, actions: PlanShareActions, zone: ZoneId) {
    WhereverBottomSheet(onDismissRequest = actions.onDismiss, tag = "plan_share_sheet") {
        PlanShareBody(sheet, actions, zone)
    }
    if (sheet.confirmStop) {
        ConfirmDialog(
            title = stringResource(R.string.plan_share_stop),
            message = stringResource(R.string.plan_share_stop_body),
            confirmText = stringResource(R.string.plan_share_stop),
            onConfirm = actions.onStop,
            onDismiss = actions.onCancelStop
        )
    }
}

@Composable
private fun PlanShareBody(sheet: ShareSheet, actions: PlanShareActions, zone: ZoneId) {
    Text(stringResource(R.string.plan_share_title), style = MaterialTheme.typography.headlineSmall)
    val link = sheet.link
    if (sheet.loading || link == null) {
        InlineProgress(Modifier.testTag("plan_share_loading"))
        return
    }
    Text(
        stringResource(R.string.plan_share_body, formatDate(link.expiresAt, zone)),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    SurfaceCard(Modifier.fillMaxWidth()) {
        Text(
            link.link,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(Spacing.L).testTag("plan_share_link")
        )
    }
    WhereverPrimaryButton(
        text = stringResource(R.string.plan_share_send),
        onClick = actions.onSend,
        icon = Icons.Outlined.Share,
        enabled = !sheet.stopping,
        modifier = Modifier.fillMaxWidth(),
        tag = "plan_share_send"
    )
    WhereverOutlinedButton(
        text = stringResource(R.string.plan_share_copy),
        onClick = { actions.onCopy(link.link) },
        enabled = !sheet.stopping,
        modifier = Modifier.fillMaxWidth(),
        tag = "plan_share_copy"
    )
    WhereverOutlinedButton(
        text = stringResource(R.string.plan_share_stop),
        onClick = actions.onAskStop,
        enabled = !sheet.stopping,
        contentColor = MaterialTheme.colorScheme.error,
        borderColor = MaterialTheme.colorScheme.error,
        modifier = Modifier.fillMaxWidth(),
        tag = "plan_share_stop"
    )
}

@Preview(name = "42_Compartir claro")
@Preview(name = "42_Compartir oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun PlanSharePreview() {
    val link = ShareLink("https://wherever.app/plan#codigo=Xk3J9qLm2Vt8RbN4pQw7Zc", "2026-12-12T05:08:04Z")
    WhereverTheme {
        // La hoja en su propio contenedor: `ModalBottomSheet` no se dibuja en las capturas.
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.L),
            modifier = Modifier.background(MaterialTheme.colorScheme.surface).padding(Spacing.XL)
        ) {
            PlanShareBody(ShareSheet(link = link, loading = false), PlanShareActions(), PREVIEW_ZONE)
        }
    }
}
