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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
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
import com.wherever.mobile.core.designsystem.RouteBlueTint
import com.wherever.mobile.core.designsystem.SegmentedControl
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.core.ui.formatTime
import com.wherever.mobile.feature.plans.domain.Maneuver
import com.wherever.mobile.feature.plans.domain.RouteStep
import com.wherever.mobile.feature.plans.domain.TravelMode
import java.time.ZoneId

/** La hoja de 15_Llegar ocupa a lo más esta parte de la pantalla. */
private const val SHEET_MAX_FRACTION = 0.6f

/**
 * 15_Llegar (specs/nv-30, D-30k). «Iniciar ruta» pide la ubicación precisa una vez (solo para navegar) y abre
 * 18_Navegando aunque se niegue.
 */
@Composable
fun PlanArriveRoute(
    onBack: () -> Unit,
    onNavigate: (TravelMode) -> Unit,
    viewModel: PlanArriveViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.onPermissionResult()
    }
    val start = rememberStartNavigation { onNavigate(viewModel.state.value.selected) }
    PlanArriveContent(
        state,
        ZoneId.systemDefault(),
        PlanArriveActions(
            onBack = onBack,
            onSelect = viewModel::select,
            onStart = start,
            onAskLocation = { askLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
            onRetry = viewModel::load
        )
    ) {
        DirectionsMap(
            DirectionsMapState(
                path = state.route?.path.orEmpty(),
                dashed = state.route?.estimated == true,
                destination = state.target?.point,
                destinationNumber = state.target?.number ?: 1,
                user = state.origin
            ),
            Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun PlanArriveContent(
    state: PlanArriveUiState,
    zone: ZoneId,
    actions: PlanArriveActions,
    map: @Composable () -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val sheetMax = maxHeight * SHEET_MAX_FRACTION
        ArriveLayout(state, zone, actions, sheetMax, map)
    }
}

@Composable
private fun ArriveLayout(
    state: PlanArriveUiState,
    zone: ZoneId,
    actions: PlanArriveActions,
    sheetMax: Dp,
    map: @Composable () -> Unit
) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            map()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.statusBarsPadding().padding(Spacing.L).fillMaxWidth()
            ) {
                BackCircleButton(onClick = actions.onBack)
                Spacer(Modifier.width(Spacing.M))
                state.target?.let { target -> DestinationPill(target.name) }
            }
        }
        // Con muchos pasos la hoja no pasa de 3/5 de la pantalla: el mapa conserva el resto y los pasos se desplazan.
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.M),
            modifier = Modifier
                .heightIn(max = sheetMax)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = Radius.XXL, topEnd = Radius.XXL))
                .background(MaterialTheme.colorScheme.surface)
                .navigationBarsPadding()
                .padding(Spacing.L)
                .testTag("route_sheet")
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
                RoutePhase.READY -> RouteSheet(state, zone, actions)
            }
        }
    }
}

@Composable
private fun DestinationPill(name: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = Spacing.L, vertical = Spacing.S)
    ) {
        Icon(
            painterResource(R.drawable.ic_flag),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(Sizes.IconS)
        )
        Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Pestañas por modo, hora de llegada, pasos e «Iniciar ruta». */
@Composable
private fun ColumnScope.RouteSheet(state: PlanArriveUiState, zone: ZoneId, actions: PlanArriveActions) {
    val tabs = TravelMode.tabs
    SegmentedControl(
        options = tabs.map { mode ->
            val route = state.routes[mode]
            val name = stringResource(mode.label())
            if (route == null) name else stringResource(R.string.route_mode_tab, name, routeDuration(route.seconds))
        },
        selectedIndex = tabs.indexOf(state.selected).coerceAtLeast(0),
        onSelect = { actions.onSelect(tabs[it]) },
        modifier = Modifier.testTag("route_modes")
    )
    val route = state.route
    if (route == null) {
        ErrorState(state.error?.asString() ?: stringResource(R.string.error_unknown), actions.onRetry)
        return
    }
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            state.arrivesAt?.let { stringResource(R.string.route_arrive_at, formatTime(it, zone)) }.orEmpty(),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f).testTag("route_arrive_at")
        )
        Text(
            routeDistance(route.meters),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    if (route.estimated || route.steps.isEmpty()) {
        InfoBanner(stringResource(R.string.route_estimated), tag = "route_estimated")
    } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
        ) {
            route.steps.forEach { step -> StepRow(step, state.target?.name.orEmpty()) }
        }
    }
    WhereverPrimaryButton(
        stringResource(R.string.route_start),
        actions.onStart,
        icon = ImageVector.vectorResource(R.drawable.ic_wh_navigation),
        tag = "route_start"
    )
}

@Composable
private fun StepRow(step: RouteStep, destination: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.M),
        modifier = Modifier.testTag("route_step")
    ) {
        ManeuverBadge(step.maneuver, RouteBlueTint, MaterialTheme.colorScheme.primary, Sizes.IconXL)
        Text(
            if (step.maneuver ==
                Maneuver.ARRIVE
            ) {
                stringResource(R.string.route_arrive_step, destination)
            } else {
                step.instruction
            },
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        if (step.maneuver != Maneuver.ARRIVE && step.meters > 0) {
            Text(
                routeDistance(step.meters),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun PlanArrivePreview() {
    WhereverTheme {
        PlanArriveContent(previewArriveState(), ZoneId.of("UTC"), PlanArriveActions()) { PreviewMapBackground() }
    }
}

@Preview
@Composable
internal fun PlanArriveEstimatedPreview() {
    WhereverTheme {
        PlanArriveContent(
            previewArriveState().copy(selected = TravelMode.TRANSIT),
            ZoneId.of("UTC"),
            PlanArriveActions()
        ) { PreviewMapBackground() }
    }
}

@Preview
@Composable
internal fun PlanArrivePermissionPreview() {
    WhereverTheme {
        PlanArriveContent(
            previewArriveState().copy(phase = RoutePhase.NEEDS_PERMISSION),
            ZoneId.of("UTC"),
            PlanArriveActions()
        ) { PreviewMapBackground() }
    }
}
