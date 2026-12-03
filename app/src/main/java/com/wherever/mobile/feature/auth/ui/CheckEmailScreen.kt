package com.wherever.mobile.feature.auth.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.BackCircleButton
import com.wherever.mobile.core.designsystem.ErrorBanner
import com.wherever.mobile.core.designsystem.FormScreen
import com.wherever.mobile.core.designsystem.InfoBanner
import com.wherever.mobile.core.designsystem.Mint
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.WhereverOutlinedButton
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverTextLink
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.core.designsystem.rememberFormSubmit
import com.wherever.mobile.core.ui.UiText

/** 04_RevisaCorreo (specs/nv-58): verificar el correo con el código de 6 dígitos. */
@Composable
fun CheckEmailRoute(
    onBack: () -> Unit,
    onVerified: () -> Unit,
    onLater: () -> Unit = onBack,
    viewModel: CheckEmailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(viewModel) { viewModel.verified.collect { onVerified() } }
    // Recién registrado, «atrás» equivale a «Hacerlo después»: no hay a dónde volver.
    BackHandler(enabled = state.onboarding, onBack = onLater)
    CheckEmailContent(
        state,
        CheckEmailActions(
            onCodeChange = viewModel::onCodeChange,
            onVerify = viewModel::verify,
            onResend = viewModel::resend,
            onOpenMail = { openMailApp(context) },
            onBack = onBack,
            onLater = onLater
        )
    )
}

private fun openMailApp(context: Context) {
    val intent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_APP_EMAIL)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Sin app de correo: la pantalla ya indica qué revisar.
    }
}

internal data class CheckEmailActions(
    val onCodeChange: (String) -> Unit = {},
    val onVerify: () -> Unit = {},
    val onResend: () -> Unit = {},
    val onOpenMail: () -> Unit = {},
    val onBack: () -> Unit = {},
    val onLater: () -> Unit = {}
)

@Composable
internal fun CheckEmailContent(state: CheckEmailUiState, actions: CheckEmailActions) {
    val verify = rememberFormSubmit(actions.onVerify)
    FormScreen(
        footer = {
            WhereverPrimaryButton(
                text = stringResource(R.string.check_email_verify),
                onClick = verify,
                enabled = state.canVerify,
                loading = state.verifying,
                tag = "check_email_verify"
            )
            WhereverOutlinedButton(
                text = stringResource(R.string.check_email_open),
                onClick = actions.onOpenMail,
                modifier = Modifier.fillMaxWidth(),
                tag = "check_email_open"
            )
            WhereverTextLink(
                text = resendLabel(state.secondsLeft),
                onClick = actions.onResend,
                modifier = Modifier.testTag("check_email_resend"),
                enabled = state.canResend
            )
            if (state.onboarding) {
                WhereverTextLink(
                    text = stringResource(R.string.check_email_later),
                    onClick = actions.onLater,
                    modifier = Modifier.testTag("check_email_later"),
                    enabled = !state.verifying
                )
            }
        }
    ) {
        // Recién registrado no hay pantalla atrás: la sesión ya empezó (specs/nv-97).
        if (!state.onboarding) BackCircleButton(onClick = actions.onBack)
        Spacer(Modifier.height(Spacing.L))
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.M)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(Sizes.AvatarL)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer)
            ) {
                Icon(
                    Icons.Outlined.Email,
                    contentDescription = null,
                    tint = Mint,
                    modifier = Modifier.size(Sizes.IconXXL)
                )
            }
            Text(text = stringResource(R.string.check_email_title), style = MaterialTheme.typography.headlineLarge)
            Text(
                text = stringResource(R.string.check_email_body_verification),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = state.maskedEmail,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("check_email_address")
            )
        }
        CodeField(
            value = state.code,
            onValueChange = actions.onCodeChange,
            error = state.codeError?.asString(),
            tag = "check_email_code",
            imeAction = ImeAction.Done,
            onDone = { if (state.canVerify) verify() }
        )
        if (state.verified) InfoBanner(stringResource(R.string.check_email_verified))
        if (state.resent) InfoBanner(stringResource(R.string.code_resent))
        state.error?.let { ErrorBanner(it.asString()) }
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun CheckEmailPreview() {
    WhereverTheme { CheckEmailContent(CheckEmailUiState("tu•••@ejemplo.com", code = "1234"), CheckEmailActions()) }
}

@Preview
@Composable
internal fun CheckEmailCodeErrorPreview() {
    WhereverTheme {
        CheckEmailContent(
            CheckEmailUiState("tu•••@ejemplo.com", codeError = UiText.Res(R.string.code_invalid), secondsLeft = 45),
            CheckEmailActions()
        )
    }
}
