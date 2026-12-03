package com.wherever.mobile.feature.settings.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.BackCircleButton
import com.wherever.mobile.core.designsystem.ErrorBanner
import com.wherever.mobile.core.designsystem.FormScreen
import com.wherever.mobile.core.designsystem.LabeledTextField
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.SurfaceCard
import com.wherever.mobile.core.designsystem.TitleBlock
import com.wherever.mobile.core.designsystem.WhereverDangerButton
import com.wherever.mobile.core.designsystem.WhereverOutlinedButton
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.core.ui.SecureScreen
import com.wherever.mobile.core.ui.UiText

/**
 * EliminarCuenta. Se escribe ELIMINAR y la cuenta se borra al momento (backend nv-104, specs/nv-92);
 * con reservaciones próximas en un negocio propio la API responde 409 y se ofrece ir al negocio.
 */
@Composable
fun DeleteAccountRoute(
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    onBusiness: () -> Unit,
    viewModel: DeleteAccountViewModel = hiltViewModel()
) {
    SecureScreen()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.deleted.collect { onDeleted() } }
    DeleteAccountContent(
        state,
        viewModel::onConfirmationChange,
        DeleteAccountActions(onDelete = viewModel::delete, onBack = onBack, onBusiness = onBusiness)
    )
}

@Composable
internal fun DeleteAccountContent(
    state: DeleteAccountUiState,
    onConfirmationChange: (String) -> Unit,
    actions: DeleteAccountActions
) {
    val onBack = actions.onBack
    FormScreen(
        footer = {
            WhereverOutlinedButton(
                text = stringResource(R.string.delete_account_keep),
                onClick = onBack,
                modifier = Modifier.fillMaxWidth()
            )
            WhereverDangerButton(
                text = stringResource(R.string.delete_account_action),
                onClick = actions.onDelete,
                enabled = state.canDelete,
                loading = state.deleting,
                tag = "delete_account_submit"
            )
        }
    ) {
        BackCircleButton(onClick = onBack)
        TitleBlock(
            stringResource(R.string.delete_account_title),
            subtitle = stringResource(R.string.delete_account_subtitle)
        )
        SurfaceCard {
            listOf(
                R.string.delete_account_point_now,
                R.string.delete_account_point_sessions,
                R.string.delete_account_point_kept
            ).forEach { point ->
                Text(
                    text = stringResource(point),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = Spacing.L, vertical = Spacing.M)
                )
            }
        }
        LabeledTextField(
            label = stringResource(R.string.delete_account_confirm_label, DELETE_CONFIRMATION),
            value = state.confirmation,
            onValueChange = onConfirmationChange,
            placeholder = DELETE_CONFIRMATION,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            tag = "delete_account_confirmation"
        )
        state.error?.let { ErrorBanner(it.asString()) }
        if (state.futureBookings) {
            WhereverOutlinedButton(
                text = stringResource(R.string.delete_account_go_business),
                onClick = actions.onBusiness,
                modifier = Modifier.fillMaxWidth(),
                tag = "delete_account_business"
            )
        }
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun DeleteAccountPreview() {
    WhereverTheme {
        DeleteAccountContent(DeleteAccountUiState(confirmation = "ELIM"), {}, DeleteAccountActions({}, {}, {}))
    }
}

@Preview
@Composable
internal fun DeleteAccountFutureBookingsPreview() {
    WhereverTheme {
        DeleteAccountContent(
            DeleteAccountUiState(
                confirmation = DELETE_CONFIRMATION,
                futureBookings = true,
                error = UiText.Res(R.string.delete_account_future_bookings)
            ),
            {},
            DeleteAccountActions({}, {}, {})
        )
    }
}
