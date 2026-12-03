package com.wherever.mobile.feature.business.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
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
import com.wherever.mobile.core.designsystem.TopTitleRow
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.feature.places.ui.MenuList
import com.wherever.mobile.feature.places.ui.sampleMenu

/** 114 «Mi menú» (specs/nv-85). */
@Composable
internal fun BusinessMenuRoute(
    businessId: String,
    onBack: () -> Unit,
    onAdd: (sections: List<String>) -> Unit,
    viewModel: BusinessMenuViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(businessId) {
        viewModel.load(businessId)
        onPauseOrDispose { }
    }
    BusinessMenuContent(state, onBack, onRetry = { viewModel.load(businessId) }) {
        onAdd(state.sections.map { it.name })
    }
}

@Composable
internal fun BusinessMenuContent(
    state: BusinessMenuUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onAdd: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.L),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = ScreenPadding)
    ) {
        TopTitleRow(stringResource(R.string.biz_menu_title), onBack)
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.L), modifier = Modifier.weight(1f)) {
            when {
                state.loading -> ListSkeleton()
                state.error != null && state.sections.isEmpty() -> ErrorState(state.error.asString(), onRetry)
                state.notPublic -> InfoBanner(stringResource(R.string.biz_menu_not_public), tag = "biz_menu_not_public")
                state.sections.isEmpty() -> Text(
                    stringResource(R.string.biz_menu_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("biz_menu_empty")
                )
                else -> {
                    state.error?.let { ErrorBanner(it.asString()) }
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        StatusPill(pluralStringResource(R.plurals.biz_menu_dishes, state.dishes, state.dishes))
                        StatusPill(
                            pluralStringResource(R.plurals.biz_menu_sections, state.sections.size, state.sections.size)
                        )
                    }
                    MenuList(state.sections, onDish = null)
                }
            }
        }
        WhereverPrimaryButton(
            text = stringResource(R.string.biz_menu_add),
            onClick = onAdd,
            modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.L),
            tag = "biz_menu_add"
        )
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun BusinessMenuPreview() {
    WhereverTheme { BusinessMenuContent(BusinessMenuUiState(loading = false, sections = sampleMenu()), {}, {}, {}) }
}
