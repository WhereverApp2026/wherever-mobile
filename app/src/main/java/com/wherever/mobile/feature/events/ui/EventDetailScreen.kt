package com.wherever.mobile.feature.events.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.LoadingState
import com.wherever.mobile.core.designsystem.ScreenPadding
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.StatusPill
import com.wherever.mobile.core.designsystem.TopTitleRow
import com.wherever.mobile.core.designsystem.WhereverTextLink
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.core.ui.formatDateTime
import com.wherever.mobile.feature.events.domain.EventDetail
import com.wherever.mobile.feature.places.ui.PlacePhoto
import com.wherever.mobile.feature.places.ui.menuPrice
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

private const val CENTS = 100.0

@Composable
internal fun eventPrice(cents: Long): String =
    if (cents == 0L) stringResource(R.string.home_event_free) else menuPrice(cents / CENTS)

/** Detalle de un evento de Inicio (specs/nv-86). [onPlace] abre la ficha del negocio que lo organiza. */
@Composable
fun EventDetailRoute(onBack: () -> Unit, onPlace: (String) -> Unit, viewModel: EventDetailViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    EventDetailContent(state, ZoneId.systemDefault(), onBack, viewModel::load, onPlace)
}

@Composable
internal fun EventDetailContent(
    state: EventDetailUiState,
    zone: ZoneId,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPlace: (String) -> Unit
) {
    val event = state.event
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.L),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = ScreenPadding)
            .testTag("event_detail")
    ) {
        TopTitleRow(stringResource(R.string.event_title), onBack)
        when {
            state.loading -> LoadingState()
            event == null -> ErrorState(state.error?.asString().orEmpty(), onRetry)
            else -> Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.M),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                event.photoUrl?.let { PlacePhoto(it, height = Sizes.HeroImage) }
                Text(event.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (event.cancelled) StatusPill(stringResource(R.string.event_cancelled))
                Text(
                    formatDateTime(event.startsAt.toString(), zone),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(event.address, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(eventPrice(event.priceCents), fontWeight = FontWeight.Bold)
                if (event.description.isNotBlank()) Text(event.description)
                event.businessId?.let { id ->
                    WhereverTextLink(
                        stringResource(R.string.event_see_place),
                        onClick = { onPlace(id) },
                        modifier = Modifier.testTag("event_see_place")
                    )
                }
            }
        }
    }
}

// MagicNumber: precio de ejemplo de la vista previa.
@Suppress("MagicNumber")
internal fun sampleEvent(id: String = "e1", title: String = "Noche de jazz") = EventDetail(
    id = id,
    title = title,
    description = "Trío en vivo en la terraza.",
    address = "Av. Juárez 12, Centro",
    startsAt = Instant.parse("2026-11-28T02:00:00Z"),
    endsAt = Instant.parse("2026-11-28T04:00:00Z"),
    priceCents = 15_000,
    photoUrl = null,
    businessId = "n1",
    cancelled = false,
    inReview = false,
    version = 2
)

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun EventDetailPreview() {
    WhereverTheme {
        EventDetailContent(
            EventDetailUiState(loading = false, event = sampleEvent()),
            ZoneOffset.ofHours(-6),
            onBack = {},
            onRetry = {},
            onPlace = {}
        )
    }
}
