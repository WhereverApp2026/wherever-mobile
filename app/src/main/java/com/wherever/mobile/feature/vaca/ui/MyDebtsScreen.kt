package com.wherever.mobile.feature.vaca.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.Danger
import com.wherever.mobile.core.designsystem.ErrorBanner
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.InfoBanner
import com.wherever.mobile.core.designsystem.ListSkeleton
import com.wherever.mobile.core.designsystem.Mint
import com.wherever.mobile.core.designsystem.ScreenPadding
import com.wherever.mobile.core.designsystem.SegmentedControl
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.SurfaceCard
import com.wherever.mobile.core.designsystem.TopTitleRow
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.feature.groups.ui.groupTitle
import com.wherever.mobile.feature.vaca.domain.MyDebt
import com.wherever.mobile.feature.vaca.domain.MyDebts

/** «Mis cuentas» (specs/nv-82): se recarga al volver de 28_Vaca. */
@Composable
fun MyDebtsRoute(onBack: () -> Unit, onVaca: (String) -> Unit, viewModel: MyDebtsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.load()
        onPauseOrDispose { }
    }
    MyDebtsContent(
        state,
        MyDebtsActions(onBack = onBack, onRetry = viewModel::load, onPaid = viewModel::onPaid, onGroup = onVaca)
    )
}

@Composable
internal fun MyDebtsContent(state: MyDebtsUiState, actions: MyDebtsActions) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = ScreenPadding, vertical = Spacing.L)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Spacing.L)
    ) {
        TopTitleRow(stringResource(R.string.my_debts_title), actions.onBack)
        InfoBanner(stringResource(R.string.vaca_notice))
        SegmentedControl(
            options = listOf(stringResource(R.string.my_debts_pending), stringResource(R.string.my_debts_paid)),
            selectedIndex = if (state.paid) 1 else 0,
            onSelect = { actions.onPaid(it == 1) },
            modifier = Modifier.testTag("my_debts_filter")
        )
        val debts = state.debts
        when {
            state.loading -> ListSkeleton()
            debts == null -> state.error?.let { ErrorState(it.asString(), actions.onRetry) }
            else -> {
                state.error?.let { ErrorBanner(it.asString()) }
                DebtTotals(debts)
                if (state.empty) {
                    Text(
                        stringResource(if (state.paid) R.string.my_debts_empty_paid else R.string.my_debts_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("my_debts_empty")
                    )
                }
                DebtSection(R.string.my_debts_owe, debts.owe, state, actions, "my_debts_owe")
                DebtSection(R.string.my_debts_owed, debts.owedToMe, state, actions, "my_debts_owed")
            }
        }
    }
}

@Composable
private fun DebtTotals(debts: MyDebts) {
    SurfaceCard(modifier = Modifier.testTag("my_debts_totals")) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(vertical = Spacing.M)) {
            Total(debts.totalOweCents.asPesos(), stringResource(R.string.my_debts_owe), Danger, Modifier.weight(1f))
            VerticalDivider(color = MaterialTheme.colorScheme.outline)
            Total(debts.totalOwedCents.asPesos(), stringResource(R.string.my_debts_owed), Mint, Modifier.weight(1f))
        }
    }
}

@Composable
private fun DebtSection(title: Int, debts: List<MyDebt>, state: MyDebtsUiState, actions: MyDebtsActions, tag: String) {
    if (debts.isEmpty()) return
    SurfaceCard(modifier = Modifier.testTag(tag)) {
        Column(modifier = Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            debts.forEachIndexed { index, debt -> DebtLine(debt, index, state, actions) }
        }
    }
}

/** «Osmar · Viernes de tacos  $190»: toca para abrir la vaca del grupo. */
@Composable
private fun DebtLine(debt: MyDebt, index: Int, state: MyDebtsUiState, actions: MyDebtsActions) {
    val group = state.groups[debt.groupId]?.let { groupTitle(it) } ?: stringResource(R.string.my_debts_group)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.TouchTarget)
            .clickable(onClickLabel = stringResource(R.string.vaca_open)) { actions.onGroup(debt.groupId) }
            .testTag("my_debt_${debt.id}")
    ) {
        MemberAvatar(debt.otherName, avatarColor(index), Sizes.IconL)
        Spacer(Modifier.width(Spacing.M))
        Column(modifier = Modifier.weight(1f)) {
            Text(debt.otherName, style = MaterialTheme.typography.bodyLarge)
            Text(
                group,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(debt.amountCents.asPesos(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
    }
}

@Preview(name = "MisCuentas claro")
@Preview(name = "MisCuentas oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun MyDebtsPreview() {
    WhereverTheme { MyDebtsContent(sampleMyDebtsState(), MyDebtsActions()) }
}

@Preview(name = "MisCuentas vacío")
@Composable
internal fun MyDebtsEmptyPreview() {
    WhereverTheme {
        MyDebtsContent(
            sampleMyDebtsState().copy(debts = MyDebts(emptyList(), emptyList(), 0, 0)),
            MyDebtsActions()
        )
    }
}
