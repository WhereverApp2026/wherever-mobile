package com.wherever.mobile.feature.search.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ChipGroup
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.InfoBanner
import com.wherever.mobile.core.designsystem.LabeledTextField
import com.wherever.mobile.core.designsystem.ListSkeleton
import com.wherever.mobile.core.designsystem.ScreenPadding
import com.wherever.mobile.core.designsystem.SelectChip
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.SurfaceCard
import com.wherever.mobile.core.designsystem.TopTitleRow
import com.wherever.mobile.feature.places.domain.PlaceCard
import com.wherever.mobile.feature.places.domain.SemanticPlace
import com.wherever.mobile.feature.places.ui.PlacePhoto
import com.wherever.mobile.feature.places.ui.categoryLabel
import com.wherever.mobile.feature.places.ui.distanceLabel
import kotlin.math.roundToInt

private const val PERCENT = 100

/** Destinos de 120 «Buscar por significado». */
data class SemanticSearchActions(
    val onBack: () -> Unit,
    val onPlace: (String) -> Unit,
    /** «Por nombre»: la búsqueda normal de 19_Buscar con el mismo texto. */
    val onByName: (String) -> Unit
)

/** 120 «Buscar por significado» (specs/nv-89). */
@Composable
fun SemanticSearchRoute(actions: SemanticSearchActions, viewModel: SemanticSearchViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SemanticSearchContent(state, viewModel::onQueryChange, viewModel::search, actions)
}

@Composable
internal fun SemanticSearchContent(
    state: SemanticSearchUiState,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    actions: SemanticSearchActions
) {
    LazyColumn(
        contentPadding = PaddingValues(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Spacing.M),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .testTag("semantic_list")
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                TopTitleRow(stringResource(R.string.semantic_title), actions.onBack)
                Text(
                    stringResource(R.string.semantic_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            LabeledTextField(
                label = stringResource(R.string.semantic_field),
                value = state.query,
                onValueChange = onQueryChange,
                placeholder = stringResource(R.string.semantic_placeholder),
                leadingIcon = Icons.Outlined.Search,
                singleLine = false,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                tag = "semantic_field"
            )
        }
        item {
            ChipGroup {
                SelectChip(
                    stringResource(R.string.semantic_by_meaning),
                    selected = true,
                    onClick = onSearch,
                    enabled = state.canSearch,
                    tag = "semantic_by_meaning"
                )
                SelectChip(
                    stringResource(R.string.semantic_by_name),
                    selected = false,
                    onClick = { actions.onByName(state.query.trim()) },
                    tag = "semantic_by_name"
                )
            }
        }
        state.notice?.let { notice ->
            item { InfoBanner(notice, tag = "semantic_notice") }
        }
        when {
            state.loading -> item { ListSkeleton() }
            state.error != null -> item {
                ErrorState(state.error.asString(), onRetry = onSearch, modifier = Modifier.testTag("semantic_error"))
            }
            state.emptyResults -> item { SemanticEmpty() }
            state.places.isNotEmpty() -> {
                item {
                    Text(
                        pluralStringResource(R.plurals.semantic_count, state.places.size, state.places.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("semantic_count")
                    )
                }
                items(state.places, key = { it.place.id }) { item ->
                    SemanticPlaceRow(item, onClick = { actions.onPlace(item.place.id) })
                }
            }
            !state.searched -> item {
                Text(
                    stringResource(R.string.semantic_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("semantic_hint")
                )
            }
        }
    }
}

/** Tarjeta de 120: foto, nombre, giro · distancia y qué tan parecido es (la API no da la razón, D-89a). */
@Composable
private fun SemanticPlaceRow(item: SemanticPlace, onClick: () -> Unit) {
    val place = item.place
    SurfaceCard(modifier = Modifier.testTag("semantic_place_${place.id}")) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.M),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(Spacing.M)
        ) {
            PlacePhoto(
                place.coverUrl,
                height = Sizes.Thumbnail,
                location = place.location,
                modifier = Modifier.size(Sizes.Thumbnail)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Text(
                    place.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val category = stringResource(categoryLabel(place.category))
                Text(
                    place.distanceMeters?.let { "$category · ${distanceLabel(it)}" } ?: category,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                item.affinity?.let { affinity ->
                    Text(
                        stringResource(R.string.semantic_affinity, (affinity * PERCENT).roundToInt()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun SemanticEmpty() {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
        modifier = Modifier.fillMaxWidth().testTag("semantic_empty")
    ) {
        Text(stringResource(R.string.semantic_empty), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.semantic_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 120 con resultados de la API semántica (captura Roborazzi). */
@Suppress("MagicNumber") // Distancias y afinidades de ejemplo.
@Composable
internal fun SemanticSearchPreview() {
    fun place(id: String, name: String, meters: Double) = PlaceCard(
        id = id,
        name = name,
        category = "cafeteria",
        priceLevel = 1,
        averagePrice = 90,
        rating = 0.0,
        reviews = 0,
        coverUrl = null,
        distanceMeters = meters,
        openNow = true
    )
    SemanticSearchContent(
        state = SemanticSearchUiState(
            query = "Un lugar tranquilo para trabajar con buen café y enchufes",
            searched = true,
            places = listOf(
                SemanticPlace(place("a", "Café Tizne", 350.0), 0.92),
                SemanticPlace(place("b", "Lectura y Grano", 900.0), 0.88),
                SemanticPlace(place("c", "Casa Almendro", 1200.0), 0.81)
            )
        ),
        onQueryChange = {},
        onSearch = {},
        actions = SemanticSearchActions(onBack = {}, onPlace = {}, onByName = {})
    )
}
