package com.wherever.mobile.feature.plans.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.FormScreen
import com.wherever.mobile.core.designsystem.InfoBanner
import com.wherever.mobile.core.designsystem.LoadingState
import com.wherever.mobile.core.designsystem.TitleBlock
import com.wherever.mobile.core.designsystem.TopTitleRow
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverSnackbarHost
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.formatDate
import com.wherever.mobile.feature.places.domain.PlaceCard
import com.wherever.mobile.feature.plans.domain.Mobility
import com.wherever.mobile.feature.plans.domain.PlanStop
import com.wherever.mobile.feature.plans.domain.SharedPlan
import com.wherever.mobile.feature.plans.domain.SharedStop
import java.time.ZoneId

/** Plan compartido por enlace: vista pública y «Unirme» (specs/nv-75). */
@Composable
fun SharedPlanRoute(onBack: () -> Unit, onJoined: (String) -> Unit, viewModel: SharedPlanViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val message = state.message?.asString()
    LaunchedEffect(viewModel) { viewModel.joined.collect(onJoined) }
    LaunchedEffect(message) {
        if (message != null) {
            snackbar.showSnackbar(message)
            viewModel.messageShown()
        }
    }
    Scaffold(snackbarHost = { WhereverSnackbarHost(snackbar) }) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            SharedPlanContent(state, onBack, viewModel::load, viewModel::join)
        }
    }
}

@Composable
internal fun SharedPlanContent(
    state: SharedPlanUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onJoin: () -> Unit,
    zone: ZoneId = ZoneId.systemDefault()
) {
    val plan = state.plan
    when {
        state.loading && plan == null -> LoadingState()
        state.gone -> FormScreen(
            footer = {
                WhereverPrimaryButton(stringResource(R.string.common_back), onBack, Modifier.fillMaxWidth())
            }
        ) {
            TopTitleRow(stringResource(R.string.shared_plan_title), onBack)
            TitleBlock(
                stringResource(R.string.shared_plan_gone),
                subtitle = stringResource(R.string.shared_plan_gone_body),
                modifier = Modifier.testTag("shared_plan_gone")
            )
        }
        plan == null -> FormScreen {
            TopTitleRow(stringResource(R.string.shared_plan_title), onBack)
            ErrorState(
                message = (state.loadError ?: UiText.Res(R.string.error_unknown)).asString(),
                onRetry = onRetry,
                modifier = Modifier.testTag("shared_plan_error")
            )
        }
        else -> SharedPlanView(plan, state, onBack, onJoin, zone)
    }
}

@Composable
private fun SharedPlanView(
    plan: SharedPlan,
    state: SharedPlanUiState,
    onBack: () -> Unit,
    onJoin: () -> Unit,
    zone: ZoneId
) {
    FormScreen(
        footer = {
            WhereverPrimaryButton(
                text = stringResource(if (state.full) R.string.shared_plan_full else R.string.shared_plan_join),
                onClick = onJoin,
                enabled = state.canJoin,
                loading = state.joining,
                icon = Icons.Outlined.Add,
                modifier = Modifier.fillMaxWidth(),
                tag = "shared_plan_join"
            )
        }
    ) {
        TopTitleRow(plan.name, onBack)
        Text(
            stringResource(
                R.string.shared_plan_summary,
                formatDate(plan.date, zone),
                plan.people,
                stringResource(mobilityLabel(plan.mobility))
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("shared_plan_summary")
        )
        if (plan.capacity > 0) {
            Text(
                stringResource(R.string.shared_plan_capacity, plan.taken, plan.capacity),
                style = MaterialTheme.typography.labelLarge,
                color = if (state.full) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("shared_plan_capacity")
            )
        }
        Timeline(plan.stops.mapIndexed(::toPlanStop), emptyList(), plan.mobility)
        Text(
            stringResource(R.string.shared_plan_cost, plan.costPerPerson),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        InfoBanner(stringResource(R.string.shared_plan_info, formatDate(plan.expiresAt, zone)))
    }
}

/** La línea de tiempo del plan sirve tal cual; el precio de la parada es el promedio del lugar. */
private fun toPlanStop(index: Int, stop: SharedStop) = PlanStop(
    id = "shared_$index",
    placeId = stop.place?.id.orEmpty(),
    name = stop.place?.name.orEmpty(),
    category = stop.place?.category.orEmpty(),
    arrives = stop.arrives,
    minutes = stop.minutes,
    price = stop.place?.averagePrice ?: 0,
    photoUrl = stop.place?.coverUrl,
    priceLevel = stop.place?.priceLevel ?: 0
)

@Preview(name = "PlanCompartido claro")
@Preview(name = "PlanCompartido oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun SharedPlanPreview() {
    WhereverTheme {
        SharedPlanContent(SharedPlanUiState(loading = false, plan = PREVIEW_SHARED), {}, {}, {}, PREVIEW_ZONE)
    }
}

@Preview(name = "PlanCompartido vencido")
@Composable
internal fun SharedPlanGonePreview() {
    WhereverTheme {
        SharedPlanContent(SharedPlanUiState(loading = false, gone = true), {}, {}, {}, PREVIEW_ZONE)
    }
}

private val PREVIEW_SHARED = SharedPlan(
    name = "Sábado de cafés",
    date = "2026-12-12T06:00:00Z",
    people = 4,
    mobility = Mobility.WALK,
    costPerPerson = 420,
    stops = listOf(
        SharedStop(previewPlace("p1", "Café Raíz", "cafeteria"), "2026-12-12T17:00:00Z", minutes = 60),
        SharedStop(previewPlace("p2", "Fonda Doña Meche", "restaurante"), "2026-12-12T19:00:00Z", minutes = 90)
    ),
    capacity = 12,
    taken = 3,
    expiresAt = "2026-12-12T05:08:04Z"
)

private fun previewPlace(id: String, name: String, category: String) = PlaceCard(
    id = id,
    name = name,
    category = category,
    priceLevel = 2,
    averagePrice = 180,
    rating = 4.5,
    reviews = 12,
    coverUrl = null,
    distanceMeters = null,
    openNow = true
)
