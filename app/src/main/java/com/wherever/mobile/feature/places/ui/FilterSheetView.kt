package com.wherever.mobile.feature.places.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ChipGroup
import com.wherever.mobile.core.designsystem.SelectChip
import com.wherever.mobile.core.designsystem.SurfaceCard
import com.wherever.mobile.core.designsystem.ToggleRow
import com.wherever.mobile.core.designsystem.WhereverBottomSheet
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverTextLink
import com.wherever.mobile.feature.places.domain.Category
import com.wherever.mobile.feature.places.domain.PlaceFilters

/** 31_Filtros (nv-84): distancia, tipo, presupuesto, abiertos y Sello; «Ver N lugares» con `GET /lugares/conteo`. */
@Composable
fun FilterSheetView(sheet: FilterSheet, categories: List<Category>, hasLocation: Boolean, actions: FilterSheetActions) {
    val draft = sheet.draft
    WhereverBottomSheet(onDismissRequest = actions.onClose, tag = "filter_sheet") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.explore_filters_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            WhereverTextLink(stringResource(R.string.explore_filters_clear), actions.onClear)
        }
        if (hasLocation) {
            SheetSection(R.string.explore_filters_distance) {
                SelectChip(
                    stringResource(R.string.explore_filter_nearby),
                    draft.radiusMeters != null,
                    actions.onNearby,
                    tag = "sheet_nearby"
                )
            }
        }
        if (categories.isNotEmpty()) {
            SheetSection(R.string.explore_filters_type) {
                categories.forEach { category ->
                    SelectChip(
                        category.name,
                        draft.category == category.id,
                        { actions.onCategory(category.id) },
                        tag = "sheet_category_${category.id}"
                    )
                }
            }
        }
        SheetSection(R.string.explore_filters_budget) {
            PRICE_LEVELS.forEach { level ->
                SelectChip(
                    stringResource(R.string.explore_filter_price, priceSymbols(level)),
                    draft.maxPriceLevel == level,
                    { actions.onMaxPrice(level) },
                    tag = "sheet_price_$level"
                )
            }
        }
        SurfaceCard {
            ToggleRow(
                stringResource(R.string.explore_filter_open),
                draft.openNow,
                { actions.onToggle(FilterFlag.OPEN_NOW) },
                tag = "sheet_open"
            )
            ToggleRow(
                stringResource(R.string.explore_filter_seal),
                draft.seal,
                { actions.onToggle(FilterFlag.SEAL) },
                tag = "sheet_seal"
            )
        }
        WhereverPrimaryButton(
            text = applyLabel(sheet),
            onClick = actions.onApply,
            enabled = sheet.count?.total != 0,
            tag = "sheet_apply"
        )
    }
}

/** «Ver 24 lugares», «Ver 1000+ lugares», «Ningún lugar…» o, sin conteo, «Ver lugares». */
@Composable
private fun applyLabel(sheet: FilterSheet): String {
    val count = sheet.count
    return when {
        count == null -> stringResource(R.string.explore_filters_show)
        !count.exact -> stringResource(R.string.explore_filters_show_many, count.total)
        count.total == 0 -> stringResource(R.string.explore_filters_none)
        else -> pluralStringResource(R.plurals.explore_filters_show_count, count.total, count.total)
    }
}

@Composable
private fun SheetSection(@StringRes title: Int, content: @Composable () -> Unit) {
    Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
    ChipGroup(content = content)
}

/** Cuántos filtros hay puestos (sin contar el orden), para la pastilla «Filtros». */
internal fun PlaceFilters.activeCount(): Int = listOf(
    category != null,
    maxPriceLevel != null,
    openNow,
    seal,
    radiusMeters != null
).count { it }
