package com.wherever.mobile.feature.auth.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ErrorBanner
import com.wherever.mobile.core.designsystem.LabeledCheckbox
import com.wherever.mobile.core.designsystem.LabeledTextField
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.TitleBlock
import com.wherever.mobile.core.designsystem.WhereverBottomSheet
import com.wherever.mobile.core.designsystem.WhereverGoogleButton
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.feature.auth.domain.PostAuthDestination
import java.time.LocalDate

/**
 * "o" + "Continuar con Google" del Boceto 2 (03_Login y 05_Registro) con su lógica (specs/nv-70).
 * Abre el selector de Credential Manager cuando el ViewModel lo pide y, si la cuenta es nueva, la hoja de registro.
 */
@Composable
internal fun GoogleSignInBlock(
    tag: String,
    onSignedIn: (PostAuthDestination) -> Unit,
    onHelp: () -> Unit,
    viewModel: GoogleSignInViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is GoogleSignInEvent.OpenPicker ->
                    viewModel.onPickerResult(pickGoogleIdToken(context, event.serverClientId))
                is GoogleSignInEvent.SignedIn -> onSignedIn(event.destination)
            }
        }
    }
    GoogleSignInContent(state = state, tag = tag, onClick = viewModel::onGoogleClick)
    state.signup?.let { form ->
        GoogleSignupSheet(
            form = form,
            today = state.today,
            onBirthDateChange = viewModel::onSignupBirthDate,
            onTermsChange = viewModel::onSignupTerms,
            onSubmit = viewModel::submitSignup,
            onDismiss = viewModel::dismissSignup,
            onHelp = onHelp
        )
    }
}

/** Botón y error, sin lógica: lo usan las vistas previas y las pruebas de UI. */
@Composable
internal fun GoogleSignInContent(
    state: GoogleSignInUiState,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.M),
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = stringResource(R.string.auth_or),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        WhereverGoogleButton(
            text = stringResource(R.string.auth_google),
            onClick = onClick,
            enabled = !state.submitting,
            tag = tag
        )
        state.error?.let { ErrorBanner(it.asString(), Modifier.testTag("${tag}_error")) }
    }
}

/** Cuenta nueva con Google: la API pide fecha de nacimiento (18+) y aceptar los términos, como 05_Registro. */
@Composable
internal fun GoogleSignupSheet(
    form: GoogleSignupForm,
    today: LocalDate,
    onBirthDateChange: (LocalDate) -> Unit,
    onTermsChange: (Boolean) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
    onHelp: () -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }
    WhereverBottomSheet(onDismissRequest = onDismiss, tag = "google_signup") {
        TitleBlock(
            stringResource(R.string.auth_google_signup_title),
            subtitle = stringResource(R.string.auth_google_signup_subtitle)
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            LabeledTextField(
                label = stringResource(R.string.field_birth_date),
                value = form.birthDate?.format(DISPLAY_DATE).orEmpty(),
                onValueChange = {},
                readOnly = true,
                placeholder = stringResource(R.string.register_birth_date_placeholder),
                leadingIcon = Icons.Outlined.DateRange,
                error = form.birthDateError?.asString(),
                tag = "google_signup_birth_date"
            )
            Box(Modifier.matchParentSize().clickable { showDatePicker = true })
        }
        LabeledCheckbox(form.acceptsTerms, onTermsChange, tag = "google_signup_terms") {
            TermsText(onHelp, Modifier.padding(start = Spacing.XS))
        }
        form.error?.let { ErrorBanner(it.asString()) }
        WhereverPrimaryButton(
            text = stringResource(R.string.auth_google_signup_submit),
            onClick = onSubmit,
            enabled = form.canSubmit,
            loading = form.submitting,
            tag = "google_signup_submit"
        )
    }
    if (showDatePicker) {
        BirthDatePicker(
            today = today,
            onDismiss = { showDatePicker = false },
            onPicked = {
                onBirthDateChange(it)
                showDatePicker = false
            }
        )
    }
}
