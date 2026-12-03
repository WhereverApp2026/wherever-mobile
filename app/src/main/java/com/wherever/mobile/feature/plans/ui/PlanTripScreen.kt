package com.wherever.mobile.feature.plans.ui

import android.Manifest
import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.BackCircleButton
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.InfoBanner
import com.wherever.mobile.core.designsystem.ListSkeleton
import com.wherever.mobile.core.designsystem.Radius
import com.wherever.mobile.core.designsystem.SegmentedControl
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.feature.plans.domain.Directions
import com.wherever.mobile.feature.plans.domain.TravelMode

/** La hoja de «Tu recorrido» ocupa a lo más esta parte de la pantalla. */
private const val TRIP_SHEET_MAX_FRACTION = 0.55f

/** Lo que pide «Tu recorrido». */
data class PlanTripActions(
    val onBack: () -> Unit = {},
    val onSelect: (TravelMode) -> Unit = {},
    val onStart: () -> Unit = {},
    val onAskLocation: () -> Unit = {},
    val onRetry: () -> Unit = {}
)

/**
 * «Tu recorrido» (specs/nv-94): todas las paradas encadenadas desde la ubicación actual. «Empezar» pide la
 * precisa una vez (como «Iniciar ruta» de D-30k) y abre 18_Navegando en modo plan con la primera parada.
 */
@Composable
fun PlanTripRoute(
    onBack: () -> Unit,
    onStart: (stopId: String, mode: TravelMode) -> Unit,
    viewModel: PlanTripViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.onPermissionResult()
    }
    val start = rememberStartNavigation {
        val current = viewModel.state.value
        current.stops.firstOrNull()?.let { onStart(it.stopId, current.selected) }
    }
    PlanTripContent(
        state,
        PlanTripActions(
            onBack = onBack,
            onSelect = viewModel::select,
            onStart = start,
            onAskLocation = { askLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
            onRetry = viewModel::load
        )
    ) {
        DirectionsMap(
            DirectionsMapState(
                path = emptyList(),
                dashed = false,
                destination = null,
                destinationNumber = 1,
                user = state.origin,
                overview = if (state.trip == null) 0 else 1,
                legs = state.trip?.legs.orEmpty().map { DirectionsMapLeg(it.path, it.estimated) },
                pins = state.stops.map { DirectionsMapPin(it.point, it.number) }
            ),
            Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun PlanTripContent(state: PlanTripUiState, actions: PlanTripActions, map: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        TripLayout(state, actions, maxHeight * TRIP_SHEET_MAX_FRACTION, map)
    }
}

@Composable
private fun TripLayout(state: PlanTripUiState, actions: PlanTripActions, sheetMax: Dp, map: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            map()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.statusBarsPadding().padding(Spacing.L).fillMaxWidth()
            ) {
                BackCircleButton(onClick = actions.onBack)
                Spacer(Modifier.width(Spacing.M))
                Text(
                    stringResource(R.string.trip_title),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = Spacing.L, vertical = Spacing.S)
                )
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.M),
            modifier = Modifier
                .heightIn(max = sheetMax)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = Radius.XXL, topEnd = Radius.XXL))
                .background(MaterialTheme.colorScheme.surface)
                .navigationBarsPadding()
                .padding(Spacing.L)
                .testTag("trip_sheet")
        ) {
            when (state.phase) {
                RoutePhase.LOADING -> ListSkeleton(rows = 3)
                RoutePhase.NEEDS_PERMISSION -> {
                    InfoBanner(stringResource(R.string.route_need_location), tag = "route_need_location")
                    WhereverPrimaryButton(
                        stringResource(R.string.route_use_location),
                        actions.onAskLocation,
                        tag = "route_use_location"
                    )
                }
                RoutePhase.NO_LOCATION, RoutePhase.ERROR -> ErrorState(
                    state.error?.asString() ?: stringResource(R.string.error_unknown),
                    actions.onRetry
                )
                RoutePhase.READY -> TripSheet(state, actions)
            }
        }
    }
}

/** Pestañas por modo, total, un renglón por tramo y «Empezar». */
@Composable
private fun ColumnScope.TripSheet(state: PlanTripUiState, actions: PlanTripActions) {
    val tabs = TravelMode.tabs
    SegmentedControl(
        options = tabs.map { mode ->
            val trip = state.trips[mode]
            val name = stringResource(mode.label())
            if (trip == null) name else stringResource(R.string.route_mode_tab, name, routeDuration(trip.seconds))
        },
        selectedIndex = tabs.indexOf(state.selected).coerceAtLeast(0),
        onSelect = { actions.onSelect(tabs[it]) },
        modifier = Modifier.testTag("route_modes")
    )
    val trip = state.trip ?: return
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            stringResource(R.string.trip_total, routeDuration(trip.seconds), routeDistance(trip.meters)),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f).testTag("trip_total")
        )
        Text(
            stringResource(R.string.trip_stops, state.stops.size),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    if (trip.estimated) InfoBanner(stringResource(R.string.trip_estimated), tag = "trip_estimated")
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
        modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
    ) {
        trip.legs.forEachIndexed { index, leg ->
            val to = state.stops.getOrNull(index) ?: return@forEachIndexed
            LegRow(index, to, state.stops.getOrNull(index - 1), leg)
        }
    }
    WhereverPrimaryButton(
        stringResource(R.string.trip_start),
        actions.onStart,
        icon = ImageVector.vectorResource(R.drawable.ic_wh_navigation),
        tag = "trip_start"
    )
}

/** «Tú → Café Raíz · 8 min · 650 m», con el número de la parada en su color (como 13_Mapa). */
@Composable
private fun LegRow(index: Int, to: RouteTarget, from: RouteTarget?, leg: Directions) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.M),
        modifier = Modifier.testTag("trip_leg_$index")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(Sizes.IconL).clip(CircleShape).background(stopColor(to.number))
        ) {
            Text(
                to.number.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = onStopColor(to.number)
            )
        }
        Text(
            if (from == null) {
                stringResource(R.string.trip_leg_from_you, to.name)
            } else {
                stringResource(R.string.trip_leg, from.name, to.name)
            },
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            stringResource(R.string.trip_leg_time, routeDuration(leg.seconds), routeDistance(leg.meters)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun PlanTripPreview() {
    WhereverTheme {
        PlanTripContent(previewTripState(), PlanTripActions()) { PreviewMapBackground() }
    }
}

@Preview
@Composable
internal fun PlanTripEstimatedPreview() {
    WhereverTheme {
        PlanTripContent(previewTripState(estimated = true), PlanTripActions()) { PreviewMapBackground() }
    }
}
