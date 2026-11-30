package com.wherever.mobile.feature.auth.ui

import android.content.res.Configuration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.BackCircleButton
import com.wherever.mobile.core.designsystem.ErrorBanner
import com.wherever.mobile.core.designsystem.FormScreen
import com.wherever.mobile.core.designsystem.InfoBanner
import com.wherever.mobile.core.designsystem.TitleBlock
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverTextLink
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.core.designsystem.rememberFormSubmit
import com.wherever.mobile.core.ui.SecureScreen
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.feature.account.ui.PasswordField
import com.wherever.mobile.feature.auth.domain.PostAuthDestination

/** NuevaContrasena (specs/nv-58): se llega desde 03_Recuperar con el código ya enviado al correo. */
@Composable
fun NewPasswordRoute(
    onBack: () -> Unit,
    onDone: (PostAuthDestination) -> Unit,
    viewModel: NewPasswordViewModel = hiltViewModel()
) {
    SecureScreen()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.done.collect(onDone) }
    NewPasswordContent(
        state = state,
        actions = NewPasswordActions(
            onCodeChange = viewModel::onCodeChange,
            onPasswordChange = viewModel::onPasswordChange,
            onConfirmChange = viewModel::onConfirmChange,
            onPasswordBlur = viewModel::onPasswordBlur,
            onConfirmBlur = viewModel::onConfirmBlur,
            onSubmit = viewModel::submit,
            onResend = viewModel::resend,
            onBack = onBack
        )
    )
}

internal data class NewPasswordActions(
    val onCodeChange: (String) -> Unit = {},
    val onPasswordChange: (String) -> Unit = {},
    val onConfirmChange: (String) -> Unit = {},
    val onPasswordBlur: () -> Unit = {},
    val onConfirmBlur: () -> Unit = {},
    val onSubmit: () -> Unit = {},
    val onResend: () -> Unit = {},
    val onBack: () -> Unit = {}
)

@Composable
internal fun NewPasswordContent(state: NewPasswordUiState, actions: NewPasswordActions) {
    val submit = rememberFormSubmit(actions.onSubmit)
    FormScreen(
        footer = {
            WhereverPrimaryButton(
                text = stringResource(R.string.new_password_submit),
                onClick = submit,
                enabled = state.canSubmit,
                loading = state.submitting,
                tag = "new_password_submit"
            )
            WhereverTextLink(
                text = resendLabel(state.secondsLeft),
                onClick = actions.onResend,
                modifier = Modifier.testTag("new_password_resend"),
                enabled = state.canResend
            )
        }
    ) {
        BackCircleButton(onClick = actions.onBack)
        TitleBlock(
            title = stringResource(R.string.new_password_title),
            subtitle = stringResource(R.string.new_password_subtitle)
        )
        Text(
            text = state.maskedEmail,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.testTag("new_password_email")
        )
        CodeField(
            value = state.code,
            onValueChange = actions.onCodeChange,
            error = state.codeError?.asString(),
            tag = "new_password_code"
        )
        PasswordField(
            label = stringResource(R.string.account_password_new),
            value = state.password,
            onValueChange = actions.onPasswordChange,
            error = state.passwordError?.asString(),
            supporting = stringResource(R.string.validation_password),
            onBlur = actions.onPasswordBlur,
            tag = "new_password_field"
        )
        PasswordField(
            label = stringResource(R.string.account_password_confirm),
            value = state.confirm,
            onValueChange = actions.onConfirmChange,
            error = state.confirmError?.asString(),
            onBlur = actions.onConfirmBlur,
            imeAction = ImeAction.Done,
            onDone = { if (state.canSubmit) submit() },
            tag = "new_password_confirm"
        )
        if (state.resent) InfoBanner(stringResource(R.string.code_resent))
        InfoBanner(stringResource(R.string.new_password_sessions_note))
        state.error?.let { ErrorBanner(it.asString()) }
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun NewPasswordPreview() {
    WhereverTheme {
        NewPasswordContent(
            NewPasswordUiState(maskedEmail = "tu•••@ejemplo.com", secondsLeft = 45),
            NewPasswordActions()
        )
    }
}

@Preview
@Composable
internal fun NewPasswordCodeErrorPreview() {
    WhereverTheme {
        NewPasswordContent(
            NewPasswordUiState(
                maskedEmail = "tu•••@ejemplo.com",
                codeError = UiText.Res(R.string.code_locked),
                locked = true
            ),
            NewPasswordActions()
        )
    }
}
