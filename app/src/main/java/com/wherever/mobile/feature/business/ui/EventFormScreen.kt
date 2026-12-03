@file:Suppress("MatchingDeclarationName") // Pantalla y sus acciones.

package com.wherever.mobile.feature.business.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ConfirmDialog
import com.wherever.mobile.core.designsystem.ErrorBanner
import com.wherever.mobile.core.designsystem.ErrorState
import com.wherever.mobile.core.designsystem.FormScreen
import com.wherever.mobile.core.designsystem.LabeledTextField
import com.wherever.mobile.core.designsystem.ListSkeleton
import com.wherever.mobile.core.designsystem.TopTitleRow
import com.wherever.mobile.core.designsystem.WhereverOutlinedButton
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverTextLink
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.feature.events.domain.EVENT_DESCRIPTION_MAX
import java.time.LocalDate

internal data class EventFormActions(
    val onBack: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onPhoto: () -> Unit = {},
    val onTitle: (String) -> Unit = {},
    val onDescription: (String) -> Unit = {},
    val onDate: (LocalDate) -> Unit = {},
    val onTime: (String) -> Unit = {},
    val onPrice: (String) -> Unit = {},
    val onSave: () -> Unit = {},
    val onCancelEvent: () -> Unit = {},
    val onDelete: () -> Unit = {}
)

/** 117 «Nuevo evento» (specs/nv-86). [onDone] recibe si lo guardado quedó en revisión. */
@Composable
internal fun EventFormRoute(
    businessId: String,
    eventId: String?,
    onBack: () -> Unit,
    onDone: (inReview: Boolean) -> Unit,
    viewModel: EventFormViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(eventId) { viewModel.start(eventId) }
    LaunchedEffect(viewModel) { viewModel.done.collect(onDone) }
    EventFormContent(
        state,
        editing = eventId != null,
        days = viewModel.today()..viewModel.lastDay(),
        actions = EventFormActions(
            onBack = onBack,
            onRetry = { viewModel.start(eventId) },
            onPhoto = rememberPhotoPicker(viewModel::onPhoto),
            onTitle = viewModel::onTitle,
            onDescription = viewModel::onDescription,
            onDate = viewModel::onDate,
            onTime = viewModel::onTime,
            onPrice = viewModel::onPrice,
            onSave = { viewModel.save(businessId) },
            onCancelEvent = viewModel::cancelEvent,
            onDelete = viewModel::deleteEvent
        )
    )
}

private enum class EventConfirm { CANCEL, DELETE }

@Suppress("CyclomaticComplexMethod") // Estados de la pantalla y textos de crear o editar.
@Composable
internal fun EventFormContent(
    state: EventFormUiState,
    editing: Boolean,
    days: ClosedRange<LocalDate>,
    actions: EventFormActions
) {
    var pickDate by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<EventConfirm?>(null) }
    FormScreen(
        footer = {
            WhereverPrimaryButton(
                text = stringResource(if (editing) R.string.biz_event_save else R.string.biz_event_publish),
                onClick = actions.onSave,
                enabled = state.canSave,
                loading = state.saving,
                modifier = Modifier.fillMaxWidth(),
                tag = "event_save"
            )
        }
    ) {
        TopTitleRow(
            stringResource(if (editing) R.string.biz_event_edit else R.string.biz_event_new),
            actions.onBack
        )
        when {
            state.loading -> ListSkeleton()
            state.loadError != null -> ErrorState(state.loadError.asString(), actions.onRetry)
            else -> {
                EventFields(state, actions, onPickDate = { pickDate = true })
                state.error?.let { ErrorBanner(it.asString()) }
                if (editing) {
                    WhereverTextLink(
                        stringResource(R.string.biz_event_cancel),
                        onClick = { confirm = EventConfirm.CANCEL },
                        enabled = !state.saving,
                        modifier = Modifier.testTag("event_cancel")
                    )
                    WhereverTextLink(
                        stringResource(R.string.biz_event_delete),
                        onClick = { confirm = EventConfirm.DELETE },
                        enabled = !state.saving,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("event_delete")
                    )
                }
            }
        }
    }
    if (pickDate) {
        BusinessDatePicker(
            first = days.start,
            last = days.endInclusive,
            initial = state.date ?: days.start,
            onDismiss = { pickDate = false }
        ) {
            pickDate = false
            actions.onDate(it)
        }
    }
    confirm?.let { kind ->
        val cancel = kind == EventConfirm.CANCEL
        ConfirmDialog(
            title = stringResource(if (cancel) R.string.biz_event_cancel else R.string.biz_event_delete),
            message = stringResource(
                if (cancel) R.string.biz_event_cancel_message else R.string.biz_event_delete_message
            ),
            confirmText = stringResource(if (cancel) R.string.biz_event_cancel else R.string.biz_event_delete),
            onConfirm = {
                confirm = null
                if (cancel) actions.onCancelEvent() else actions.onDelete()
            },
            onDismiss = { confirm = null }
        )
    }
}

@Composable
private fun EventFields(state: EventFormUiState, actions: EventFormActions, onPickDate: () -> Unit) {
    PhotoField(state.photoUrl, state.uploading, actions.onPhoto)
    LabeledTextField(
        label = stringResource(R.string.biz_event_name),
        value = state.title,
        onValueChange = actions.onTitle,
        tag = "event_name"
    )
    WhereverOutlinedButton(
        text = state.date?.shortText() ?: stringResource(R.string.biz_event_date),
        onClick = onPickDate,
        modifier = Modifier.fillMaxWidth(),
        tag = "event_date"
    )
    TimeField(
        label = stringResource(R.string.biz_event_time),
        value = state.time,
        onValueChange = actions.onTime,
        placeholder = stringResource(R.string.coupon_to_hint),
        tag = "event_time"
    )
    LabeledTextField(
        label = stringResource(R.string.dish_description),
        value = state.description,
        onValueChange = actions.onDescription,
        singleLine = false,
        supporting = stringResource(R.string.common_char_count, state.description.length, EVENT_DESCRIPTION_MAX),
        tag = "event_description"
    )
    LabeledTextField(
        label = stringResource(R.string.dish_price),
        value = state.price,
        onValueChange = actions.onPrice,
        prefix = stringResource(R.string.coupon_currency),
        supporting = stringResource(R.string.biz_event_price_hint),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        tag = "event_price"
    )
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun EventFormPreview() {
    WhereverTheme {
        EventFormContent(
            EventFormUiState(
                title = "Noche de jazz",
                description = "Trío en vivo en la terraza.",
                date = SAMPLE_TODAY,
                time = "20:00",
                price = "150"
            ),
            editing = false,
            days = SAMPLE_TODAY..SAMPLE_TODAY,
            actions = EventFormActions()
        )
    }
}
