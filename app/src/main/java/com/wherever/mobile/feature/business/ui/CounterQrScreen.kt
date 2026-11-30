package com.wherever.mobile.feature.business.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.BackCircleButton
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.FormScreen
import com.wherever.mobile.core.designsystem.InfoBanner
import com.wherever.mobile.core.designsystem.ListSkeleton
import com.wherever.mobile.core.designsystem.QrCode
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.WhereverTheme

/** QR del mostrador (specs/nv-64). Sin maqueta en Figma (D-64a): se arma con los componentes de 25_MiCodigo. */
@Composable
fun CounterQrRoute(businessId: String, onBack: () -> Unit, viewModel: CounterQrViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(businessId) { viewModel.start(businessId) }
    CounterQrContent(state, onBack = onBack, onRetry = viewModel::load)
}

@Composable
internal fun CounterQrContent(state: CounterQrUiState, onBack: () -> Unit, onRetry: () -> Unit) {
    val error = state.error
    val content = state.content
    FormScreen {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackCircleButton(onClick = onBack)
            Spacer(Modifier.width(Spacing.M))
            Text(stringResource(R.string.counter_qr_title), style = MaterialTheme.typography.headlineMedium)
        }
        Text(
            stringResource(R.string.counter_qr_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        when {
            state.loading -> ListSkeleton(rows = 3)
            error != null -> ErrorState(error.asString(), onRetry, Modifier.heightIn(max = Sizes.HeroImage))
            content != null -> QrCode(
                content = content,
                description = stringResource(R.string.counter_qr_description),
                modifier = Modifier.fillMaxWidth().testTag("counter_qr")
            )
        }
        InfoBanner(stringResource(R.string.counter_qr_print))
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun CounterQrPreview() {
    WhereverTheme {
        CounterQrContent(CounterQrUiState(loading = false, content = "wherever://checkin/QR7K2M"), {}, {})
    }
}
