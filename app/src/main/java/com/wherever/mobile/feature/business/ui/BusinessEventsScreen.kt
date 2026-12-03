package com.wherever.mobile.feature.business.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ErrorBanner
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.InfoBanner
import com.wherever.mobile.core.designsystem.ListSkeleton
import com.wherever.mobile.core.designsystem.ScreenPadding
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.StatusPill
import com.wherever.mobile.core.designsystem.SurfaceCard
import com.wherever.mobile.core.designsystem.TopTitleRow
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.core.ui.formatDateTime
import com.wherever.mobile.feature.business.domain.BUSINESS_ZONE
import com.wherever.mobile.feature.events.domain.EventDetail
import com.wherever.mobile.feature.events.ui.eventPrice
import com.wherever.mobile.feature.events.ui.sampleEvent

/** 116 «Eventos» (specs/nv-86). [inReview]: 117 acaba de guardar uno que quedó en revisión. */
@Composable
internal fun BusinessEventsRoute(
    businessId: String,
    inReview: Boolean,
    onBack: () -> Unit,
    /** `null` = evento nuevo. */
    onEvent: (String?) -> Unit,
    viewModel: BusinessEventsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(businessId) {
        viewModel.load(businessId)
        onPauseOrDispose { }
    }
    BusinessEventsContent(state, inReview, onBack, onRetry = { viewModel.load(businessId) }, onEvent = onEvent)
}

@Composable
internal fun BusinessEventsContent(
    state: BusinessEventsUiState,
    inReview: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onEvent: (String?) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.L),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = ScreenPadding)
    ) {
        TopTitleRow(stringResource(R.string.biz_events_title), onBack)
        if (inReview) InfoBanner(stringResource(R.string.biz_events_in_review), tag = "biz_events_in_review")
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.L), modifier = Modifier.weight(1f)) {
            when {
                state.loading -> ListSkeleton()
                state.error != null && state.events.isEmpty() -> ErrorState(state.error.asString(), onRetry)
                state.events.isEmpty() -> Text(
                    stringResource(R.string.biz_events_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("biz_events_empty")
                )
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                    state.error?.let { item { ErrorBanner(it.asString()) } }
                    items(state.events, key = { it.id }) { EventRow(it) { onEvent(it.id) } }
                }
            }
        }
        WhereverPrimaryButton(
            text = stringResource(R.string.biz_event_new),
            onClick = { onEvent(null) },
            modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.L),
            tag = "biz_event_new"
        )
    }
}

@Composable
private fun EventRow(event: EventDetail, onClick: () -> Unit) {
    SurfaceCard(modifier = Modifier.testTag("biz_event_${event.id}")) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.XS),
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(Spacing.L)
        ) {
            Text(event.title, style = MaterialTheme.typography.titleMedium)
            Text(
                formatDateTime(event.startsAt.toString(), BUSINESS_ZONE),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(eventPrice(event.priceCents), style = MaterialTheme.typography.labelLarge)
            StatusPill(stringResource(R.string.biz_event_published))
        }
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun BusinessEventsPreview() {
    WhereverTheme {
        BusinessEventsContent(
            BusinessEventsUiState(loading = false, events = listOf(sampleEvent(), sampleEvent("e2", "Cata de café"))),
            inReview = true,
            onBack = {},
            onRetry = {},
            onEvent = {}
        )
    }
}
