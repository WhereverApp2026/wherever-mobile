package com.wherever.mobile.feature.places.ui

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ChipGroup
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.ListSkeleton
import com.wherever.mobile.core.designsystem.ScreenPadding
import com.wherever.mobile.core.designsystem.SelectChip
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.StatusPill
import com.wherever.mobile.core.designsystem.SurfaceCard
import com.wherever.mobile.core.designsystem.TopTitleRow
import com.wherever.mobile.core.designsystem.WhereverShapes
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.feature.places.domain.MenuItem
import com.wherever.mobile.feature.places.domain.MenuSection
import java.math.BigDecimal
import java.math.RoundingMode

private const val PRICE_DECIMALS = 2

/** «$45» o «$45.50»: el menú no redondea los centavos. */
@Composable
internal fun menuPrice(price: Double): String {
    val amount = BigDecimal.valueOf(price).setScale(PRICE_DECIMALS, RoundingMode.HALF_UP)
    val whole = amount.stripTrailingZeros().scale() <= 0
    return stringResource(R.string.menu_price, if (whole) amount.toBigInteger().toString() else amount.toPlainString())
}

/** 112 «Menú del lugar» y 113 «Detalle de producto» (specs/nv-85). */
@Composable
fun PlaceMenuRoute(onBack: () -> Unit, viewModel: PlaceMenuViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val dish = state.dish
    if (dish != null) {
        BackHandler(onBack = viewModel::closeDish)
        DishDetailContent(dish, onBack = viewModel::closeDish)
    } else {
        PlaceMenuContent(state, onBack, viewModel::load, viewModel::onSection, viewModel::open)
    }
}

@Composable
internal fun PlaceMenuContent(
    state: PlaceMenuUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSection: (String?) -> Unit,
    onDish: (MenuItem) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.L),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = ScreenPadding)
            .testTag("place_menu")
    ) {
        TopTitleRow(stringResource(R.string.place_menu), onBack)
        if (state.placeName.isNotBlank()) {
            Text(
                state.placeName,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        when {
            state.loading -> ListSkeleton()
            state.error != null -> ErrorState(state.error.asString(), onRetry)
            state.sections.isEmpty() -> Text(
                stringResource(R.string.menu_empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("menu_empty")
            )
            else -> {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    item {
                        SelectChip(
                            stringResource(R.string.menu_all),
                            state.section == null,
                            { onSection(null) },
                            tag = "menu_section_all"
                        )
                    }
                    items(state.sections, key = { it.name }) { section ->
                        SelectChip(
                            section.name,
                            state.section == section.name,
                            { onSection(section.name) },
                            tag = "menu_section_${section.name}"
                        )
                    }
                }
                MenuList(state.visible, onDish)
            }
        }
    }
}

/** Platillos agrupados por sección; la usan 112 y 114. */
@Composable
internal fun MenuList(sections: List<MenuSection>, onDish: ((MenuItem) -> Unit)?) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(Spacing.M), modifier = Modifier.fillMaxWidth()) {
        sections.forEach { section ->
            item(key = "section_${section.name}") {
                Text(section.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(section.items, key = { it.id }) { DishRow(it, onDish) }
        }
    }
}

@Composable
private fun DishRow(dish: MenuItem, onDish: ((MenuItem) -> Unit)?) {
    SurfaceCard(modifier = Modifier.testTag("dish_${dish.id}")) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.M),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onDish != null) Modifier.clickable { onDish(dish) } else Modifier)
                .padding(Spacing.L)
        ) {
            dish.photoUrl?.let {
                AsyncImage(
                    model = it,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(Sizes.AvatarL).clip(WhereverShapes.Card)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Text(dish.name, style = MaterialTheme.typography.titleSmall)
                if (dish.description.isNotBlank()) {
                    Text(
                        dish.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
                DishTags(dish.tags)
            }
            Text(menuPrice(dish.price), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun DishTags(tags: List<String>) {
    if (tags.isNotEmpty()) ChipGroup { tags.forEach { StatusPill(featureLabel(it)) } }
}

/** 113: sin tamaños, extras ni cantidad (la API no los tiene). */
@Composable
internal fun DishDetailContent(dish: MenuItem, onBack: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.L),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenPadding)
            .testTag("dish_detail")
    ) {
        TopTitleRow(dish.name, onBack)
        dish.photoUrl?.let { PlacePhoto(it, height = Sizes.HeroImage, modifier = Modifier.clip(WhereverShapes.Card)) }
        Text(menuPrice(dish.price), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        DishTags(dish.tags)
        if (dish.description.isNotBlank()) Text(dish.description, style = MaterialTheme.typography.bodyLarge)
    }
}

// MagicNumber: precios de ejemplo de la vista previa.
@Suppress("MagicNumber")
internal fun sampleMenu() = listOf(
    MenuSection(
        "Café",
        listOf(
            MenuItem("d1", "Latte", "Doble espresso con leche", 62.0),
            MenuItem("d2", "Cold brew", "Doce horas de infusión", 58.5, listOf("vegetariano"))
        )
    ),
    MenuSection("Cocina", listOf(MenuItem("d3", "Chilaquiles", "Rojos o verdes", 98.0, listOf("picante"))))
)

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun PlaceMenuPreview() {
    WhereverTheme {
        PlaceMenuContent(
            PlaceMenuUiState(placeName = "Café Raíz", loading = false, sections = sampleMenu()),
            onBack = {},
            onRetry = {},
            onSection = {},
            onDish = {}
        )
    }
}

@Preview
@Composable
internal fun DishDetailPreview() {
    WhereverTheme { DishDetailContent(sampleMenu().last().items.single(), onBack = {}) }
}
