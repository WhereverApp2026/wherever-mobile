package com.wherever.mobile.feature.profile.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ChipGroup
import com.wherever.mobile.core.designsystem.LabeledTextField
import com.wherever.mobile.core.designsystem.SelectChip
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.StatusPill
import com.wherever.mobile.core.designsystem.SurfaceCard
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverTextLink
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.feature.account.domain.DialCode

/** «Teléfono (opcional)» de 84_DatosPers (specs/nv-80): la API no devuelve el número, solo si hay uno. */
@Composable
internal fun PhoneField(state: PhoneUiState, actions: PhoneActions) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        LabeledTextField(
            label = stringResource(R.string.phone_label),
            value = if (state.registered == true) stringResource(R.string.phone_registered_value) else "",
            onValueChange = {},
            readOnly = true,
            placeholder = stringResource(R.string.phone_empty),
            leadingIcon = Icons.Outlined.Phone,
            trailingContent = if (state.justSaved) {
                { StatusPill(stringResource(R.string.phone_saved)) }
            } else {
                null
            },
            tag = "edit_profile_phone"
        )
        WhereverTextLink(
            stringResource(if (state.registered == true) R.string.phone_change else R.string.phone_add),
            actions.onOpen,
            modifier = Modifier.testTag("edit_profile_phone_open")
        )
    }
}

/** Hoja con lada y número; la app quita espacios y guiones y manda E.164. */
@Composable
internal fun PhoneSheetContent(state: PhoneUiState, actions: PhoneActions) {
    Text(stringResource(R.string.phone_sheet_title), style = MaterialTheme.typography.titleLarge)
    Text(
        stringResource(R.string.phone_sheet_body),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(stringResource(R.string.phone_dial_code), style = MaterialTheme.typography.titleSmall)
    ChipGroup {
        DialCode.entries.forEach { code ->
            SelectChip(
                text = stringResource(R.string.phone_dial_option, stringResource(code.label()), code.prefix),
                selected = state.dialCode == code,
                onClick = { actions.onDialCode(code) },
                enabled = !state.saving,
                tag = "phone_dial_${code.name}"
            )
        }
    }
    LabeledTextField(
        label = stringResource(R.string.phone_number),
        value = state.number,
        onValueChange = actions.onNumber,
        placeholder = stringResource(R.string.phone_number_hint),
        prefix = "+${state.dialCode.prefix}",
        error = state.error?.asString(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
        tag = "phone_number"
    )
    WhereverPrimaryButton(
        text = stringResource(R.string.phone_save),
        onClick = actions.onSave,
        enabled = state.canSave,
        loading = state.saving,
        tag = "phone_save"
    )
}

private fun DialCode.label(): Int = when (this) {
    DialCode.MX -> R.string.phone_country_mx
    DialCode.US -> R.string.phone_country_us
    DialCode.ES -> R.string.phone_country_es
    DialCode.CO -> R.string.phone_country_co
    DialCode.AR -> R.string.phone_country_ar
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun PhoneSheetPreview() {
    WhereverTheme {
        SurfaceCard {
            Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
                PhoneSheetContent(
                    PhoneUiState(
                        registered = true,
                        open = true,
                        number = "773 000 0000",
                        error = UiText.Res(R.string.phone_taken)
                    ),
                    PhoneActions()
                )
            }
        }
    }
}
