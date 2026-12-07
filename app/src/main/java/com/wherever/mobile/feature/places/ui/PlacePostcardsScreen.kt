package com.wherever.mobile.feature.places.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ErrorBanner
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.InlineProgress
import com.wherever.mobile.core.designsystem.ListSkeleton
import com.wherever.mobile.core.designsystem.ScreenPadding
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.TopTitleRow
import com.wherever.mobile.core.designsystem.WhereverOutlinedButton

private const val GRID_COLUMNS = 2

/** Galería de postales públicas del lugar (specs/nv-78). */
@Composable
fun PlacePostcardsRoute(onBack: () -> Unit, viewModel: PlacePostcardsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PlacePostcardsContent(state, onBack, viewModel::load, viewModel::loadMore)
}

@Composable
internal fun PlacePostcardsContent(
    state: PlacePostcardsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onMore: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.L),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = ScreenPadding)
            .testTag("place_postcards_gallery")
    ) {
        TopTitleRow(
            if (state.placeName.isBlank()) {
                stringResource(R.string.place_postcards_title_generic)
            } else {
                stringResource(R.string.place_postcards_title, state.placeName)
            },
            onBack
        )
        when {
            state.loading -> ListSkeleton()
            state.error != null -> ErrorState(state.error.asString(), onRetry)
            state.items.isEmpty() -> Text(
                stringResource(R.string.place_postcards_empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("place_postcards_empty")
            )
            else -> PostcardGrid(state, onMore)
        }
    }
}

@Composable
private fun PostcardGrid(state: PlacePostcardsUiState, onMore: () -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(GRID_COLUMNS),
        horizontalArrangement = Arrangement.spacedBy(Spacing.M),
        verticalArrangement = Arrangement.spacedBy(Spacing.L),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(state.items, key = { it.id }) { PostcardTile(it) }
        state.moreError?.let { error ->
            item(span = { GridItemSpan(maxLineSpan) }) { ErrorBanner(error.asString()) }
        }
        if (state.cursor != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                if (state.loadingMore) {
                    InlineProgress()
                } else {
                    WhereverOutlinedButton(
                        text = stringResource(R.string.place_postcards_more),
                        onClick = onMore,
                        modifier = Modifier.fillMaxWidth(),
                        tag = "place_postcards_more"
                    )
                }
            }
        }
    }
}
