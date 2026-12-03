package com.wherever.mobile.feature.plans.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.CircleIconButton
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.InfoBanner
import com.wherever.mobile.core.designsystem.Ink
import com.wherever.mobile.core.designsystem.ListSkeleton
import com.wherever.mobile.core.designsystem.Mint
import com.wherever.mobile.core.designsystem.Radius
import com.wherever.mobile.core.designsystem.RouteBlue
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.WhereverOutlinedButton
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverTextLink
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.core.ui.formatTime
import com.wherever.mobile.feature.plans.domain.Maneuver
import java.time.ZoneId

/** 18_Navegando (specs/nv-30, D-30k); en modo plan recorre todas las paradas (specs/nv-94). */
@Composable
fun PlanNavigateRoute(
    onExit: () -> Unit,
    onArrived: (ArrivalTarget) -> Unit,
    onFinish: () -> Unit = onExit,
    viewModel: PlanNavigateViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PlanNavigateContent(
        state,
        ZoneId.systemDefault(),
        PlanNavigateActions(
            onExit = onExit,
            onArrived = { state.target?.arrival?.let(onArrived) },
            onRecenter = viewModel::recenter,
            onOverview = viewModel::showOverview,
            onRetry = viewModel::load,
            onNextStop = viewModel::nextStop,
            onFinish = onFinish
        )
    ) {
        DirectionsMap(
            DirectionsMapState(
                path = state.route?.path.orEmpty(),
                dashed = state.route?.estimated == true,
                destination = state.target?.point,
                destinationNumber = state.target?.number ?: 1,
                user = state.position,
                following = state.following,
                overview = state.overview,
                pins = state.stops.filter { it.number != state.stopNumber }.map {
                    DirectionsMapPin(it.point, it.number)
                }
            ),
            Modifier.fillMaxSize(),
            onMoved = viewModel::onMapMoved
        )
    }
}

@Composable
internal fun PlanNavigateContent(
    state: PlanNavigateUiState,
    zone: ZoneId,
    actions: PlanNavigateActions,
    map: @Composable () -> Unit
) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        map()
        if (state.phase != RoutePhase.READY) {
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = Radius.XXL, topEnd = Radius.XXL))
                    .background(MaterialTheme.colorScheme.surface)
                    .navigationBarsPadding()
                    .padding(Spacing.L)
            ) {
                if (state.phase == RoutePhase.LOADING) {
                    ListSkeleton(rows = 2)
                } else {
                    ErrorState(state.error?.asString() ?: stringResource(R.string.error_unknown), actions.onRetry)
                }
            }
            return@Box
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
            modifier = Modifier.statusBarsPadding().padding(Spacing.L).fillMaxWidth()
        ) {
            if (state.trip) TripPill(state)
            InstructionCard(state)
            ThenPill(state)
            if (state.recalculating) {
                InfoBanner(
                    stringResource(R.string.route_recalculating),
                    tag = "route_recalculating"
                )
            }
            if (!state.precise) InfoBanner(stringResource(R.string.route_imprecise), tag = "route_imprecise")
        }
        CircleIconButton(
            ImageVector.vectorResource(R.drawable.ic_wh_map),
            stringResource(R.string.route_overview),
            actions.onOverview,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = Spacing.L).testTag("route_overview")
        )
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            if (!state.following) RecenterChip(actions.onRecenter)
            BottomBar(state, zone, actions)
        }
    }
}

/** Tarjeta azul: la maniobra que sigue y cuánto falta para ella. */
@Composable
private fun InstructionCard(state: PlanNavigateUiState) {
    val route = state.route ?: return
    val progress = state.progress
    val step = progress?.nextStep?.let { route.steps.getOrNull(it) }
    val name = state.target?.name.orEmpty()
    val arrived = progress?.arrived == true
    val maneuver = when {
        arrived -> Maneuver.ARRIVE
        step != null -> step.maneuver
        else -> Maneuver.STRAIGHT
    }
    val text = when {
        arrived -> stringResource(R.string.route_arrived, name)
        step == null || step.maneuver == Maneuver.ARRIVE -> stringResource(R.string.route_head_to, name)
        else -> step.instruction
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.M),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.Card))
            .background(RouteBlue)
            .padding(Spacing.L)
            .testTag("route_instruction")
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painterResource(maneuver.icon()),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(Sizes.IconXL)
            )
            if (!arrived && progress != null) {
                Text(
                    routeDistance(progress.metersToStep),
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(
            text,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

/** «Luego …»: el paso después del que sigue. */
@Composable
private fun ThenPill(state: PlanNavigateUiState) {
    val next = state.progress?.nextStep ?: return
    val then = state.route?.steps?.getOrNull(next + 1) ?: return
    if (state.progress.arrived) return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        modifier = Modifier
            .clip(CircleShape)
            .background(Ink)
            .padding(horizontal = Spacing.M, vertical = Spacing.S)
            .testTag("route_then")
    ) {
        Text(stringResource(R.string.route_then), style = MaterialTheme.typography.labelMedium, color = Color.White)
        Icon(
            painterResource(then.maneuver.icon()),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(Sizes.IconS)
        )
        Text(
            if (then.maneuver == Maneuver.ARRIVE) {
                stringResource(R.string.route_arrive_step, state.target?.name.orEmpty())
            } else {
                then.instruction
            },
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RecenterChip(onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        modifier = Modifier
            .padding(start = Spacing.L, bottom = Spacing.S)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.L, vertical = Spacing.M)
            .testTag("route_recenter")
    ) {
        Icon(
            painterResource(R.drawable.ic_wh_navigation),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(Sizes.IconS)
        )
        Text(
            stringResource(R.string.route_recenter),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/** Salir, lo que falta (tiempo, distancia, hora de llegada) y «Ya llegué». */
@Composable
private fun BottomBar(state: PlanNavigateUiState, zone: ZoneId, actions: PlanNavigateActions) {
    val progress = state.progress
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.M),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = Radius.XXL, topEnd = Radius.XXL))
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding()
            .padding(Spacing.L)
            .testTag("route_bottom")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircleIconButton(Icons.Outlined.Close, stringResource(R.string.route_exit), actions.onExit)
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                if (progress?.arrived == true) {
                    // Ya no falta nada: «1 min · 0 m» confundiría.
                    Text(
                        stringResource(R.string.route_here),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Mint,
                        fontWeight = FontWeight.Bold
                    )
                } else if (progress != null) {
                    Text(
                        routeDuration(progress.remainingSeconds),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Mint,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        stringResource(
                            R.string.route_remaining,
                            routeDistance(progress.remainingMeters),
                            state.target?.name.orEmpty(),
                            state.arrivesAt?.let { formatTime(it, zone) }.orEmpty()
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            CircleIconButton(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                stringResource(R.string.route_arrived_check),
                actions.onArrived,
                modifier = Modifier.testTag("route_arrived")
            )
        }
        if (progress?.arrived == true) {
            WhereverPrimaryButton(
                stringResource(R.string.route_arrived_check),
                actions.onArrived,
                tag = "route_arrived_button"
            )
        }
        TripButtons(state, actions)
    }
}

/** «Parada N de M» sobre la instrucción en modo plan (specs/nv-94). */
@Composable
private fun TripPill(state: PlanNavigateUiState) {
    Text(
        stringResource(R.string.trip_stop_of, state.stopNumber, state.stops.size),
        style = MaterialTheme.typography.labelLarge,
        color = Color.White,
        modifier = Modifier
            .clip(CircleShape)
            .background(Ink)
            .padding(horizontal = Spacing.M, vertical = Spacing.S)
            .testTag("trip_stop_of")
    )
}

/**
 * Modo plan (D-94c, D-94d): «Siguiente parada» salta la actual, con o sin llegada registrada; en la última, al
 * llegar, «Terminar plan».
 */
@Composable
private fun ColumnScope.TripButtons(state: PlanNavigateUiState, actions: PlanNavigateActions) {
    if (!state.trip) return
    val arrived = state.progress?.arrived == true
    when {
        state.hasNext && arrived -> WhereverOutlinedButton(
            stringResource(R.string.trip_next_stop),
            actions.onNextStop,
            Modifier.fillMaxWidth(),
            tag = "trip_next_stop"
        )
        state.hasNext -> WhereverTextLink(
            stringResource(R.string.trip_skip_stop),
            actions.onNextStop,
            Modifier.align(Alignment.CenterHorizontally).testTag("trip_next_stop")
        )
        arrived -> WhereverOutlinedButton(
            stringResource(R.string.trip_finish),
            actions.onFinish,
            Modifier.fillMaxWidth(),
            tag = "trip_finish"
        )
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun PlanNavigatePreview() {
    WhereverTheme {
        PlanNavigateContent(previewNavigateState(), ZoneId.of("UTC"), PlanNavigateActions()) { PreviewMapBackground() }
    }
}

@Preview
@Composable
internal fun PlanNavigateArrivedPreview() {
    WhereverTheme {
        PlanNavigateContent(
            previewNavigateState(arrived = true),
            ZoneId.of("UTC"),
            PlanNavigateActions()
        ) { PreviewMapBackground() }
    }
}

@Preview
@Composable
internal fun PlanNavigateTripPreview() {
    WhereverTheme {
        PlanNavigateContent(previewTripNavigateState(), ZoneId.of("UTC"), PlanNavigateActions()) {
            PreviewMapBackground()
        }
    }
}

@Preview
@Composable
internal fun PlanNavigateTripArrivedPreview() {
    WhereverTheme {
        PlanNavigateContent(
            previewTripNavigateState(arrived = true),
            ZoneId.of("UTC"),
            PlanNavigateActions()
        ) { PreviewMapBackground() }
    }
}
