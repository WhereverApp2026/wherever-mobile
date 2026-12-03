@file:Suppress("MatchingDeclarationName") // Pantalla y sus acciones.

package com.wherever.mobile.feature.business.ui

import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.ChipGroup
import com.wherever.mobile.core.designsystem.ErrorBanner
import com.wherever.mobile.core.designsystem.FormScreen
import com.wherever.mobile.core.designsystem.LabeledTextField
import com.wherever.mobile.core.designsystem.SelectChip
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.TopTitleRow
import com.wherever.mobile.core.designsystem.WhereverOutlinedButton
import com.wherever.mobile.core.designsystem.WhereverPrimaryButton
import com.wherever.mobile.core.designsystem.WhereverShapes
import com.wherever.mobile.core.designsystem.WhereverTheme
import com.wherever.mobile.feature.business.domain.DISH_DESCRIPTION_MAX
import com.wherever.mobile.feature.business.domain.DISH_TAGS
import com.wherever.mobile.feature.places.ui.PlacePhoto
import com.wherever.mobile.feature.places.ui.featureLabel

internal data class DishFormActions(
    val onBack: () -> Unit = {},
    val onPhoto: () -> Unit = {},
    val onName: (String) -> Unit = {},
    val onDescription: (String) -> Unit = {},
    val onPrice: (String) -> Unit = {},
    val onSection: (String) -> Unit = {},
    val onTag: (String) -> Unit = {},
    val onSave: () -> Unit = {}
)

/** 115 «Nuevo producto» (specs/nv-85). [sections] son las que ya tiene el menú, para elegir sin escribir. */
@Composable
internal fun DishFormRoute(
    businessId: String,
    sections: List<String>,
    onBack: () -> Unit,
    viewModel: DishFormViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.saved.collect { onBack() } }
    val pickPhoto = rememberPhotoPicker(viewModel::onPhoto)
    DishFormContent(
        state,
        sections,
        DishFormActions(
            onBack = onBack,
            onPhoto = pickPhoto,
            onName = viewModel::onName,
            onDescription = viewModel::onDescription,
            onPrice = viewModel::onPrice,
            onSection = viewModel::onSection,
            onTag = viewModel::toggleTag,
            onSave = { viewModel.save(businessId) }
        )
    )
}

/** Galería del sistema (sin permisos). */
@Composable
internal fun rememberPhotoPicker(onPicked: (String?) -> Unit): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        onPicked(it?.toString())
    }
    return { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}

/** Foto elegida y el botón para ponerla o cambiarla. */
@Composable
internal fun PhotoField(url: String?, uploading: Boolean, onPick: () -> Unit) {
    url?.let { PlacePhoto(it, height = Sizes.HeroImage, modifier = Modifier.clip(WhereverShapes.Card)) }
    WhereverOutlinedButton(
        text = stringResource(
            when {
                uploading -> R.string.biz_photo_uploading
                url == null -> R.string.gallery_add_title
                else -> R.string.biz_photo_change
            }
        ),
        onClick = onPick,
        enabled = !uploading,
        modifier = Modifier.fillMaxWidth(),
        tag = "form_photo"
    )
}

@Composable
internal fun DishFormContent(state: DishFormUiState, sections: List<String>, actions: DishFormActions) {
    FormScreen(
        footer = {
            WhereverPrimaryButton(
                text = stringResource(R.string.dish_save),
                onClick = actions.onSave,
                enabled = state.canSave,
                loading = state.saving,
                modifier = Modifier.fillMaxWidth(),
                tag = "dish_save"
            )
        }
    ) {
        TopTitleRow(stringResource(R.string.dish_new_title), actions.onBack)
        PhotoField(state.photo?.url ?: state.photo?.thumbnailUrl, state.uploading, actions.onPhoto)
        LabeledTextField(
            label = stringResource(R.string.dish_name),
            value = state.name,
            onValueChange = actions.onName,
            tag = "dish_name"
        )
        LabeledTextField(
            label = stringResource(R.string.dish_description),
            value = state.description,
            onValueChange = actions.onDescription,
            singleLine = false,
            supporting = stringResource(R.string.common_char_count, state.description.length, DISH_DESCRIPTION_MAX),
            tag = "dish_description"
        )
        LabeledTextField(
            label = stringResource(R.string.dish_price),
            value = state.price,
            onValueChange = actions.onPrice,
            prefix = stringResource(R.string.coupon_currency),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            tag = "dish_price"
        )
        LabeledTextField(
            label = stringResource(R.string.dish_section),
            value = state.section,
            onValueChange = actions.onSection,
            placeholder = stringResource(R.string.dish_section_hint),
            tag = "dish_section"
        )
        if (sections.isNotEmpty()) {
            ChipGroup {
                sections.forEach { name ->
                    SelectChip(name, state.section == name, { actions.onSection(name) }, tag = "dish_section_$name")
                }
            }
        }
        Text(stringResource(R.string.dish_tags), style = MaterialTheme.typography.labelLarge)
        ChipGroup {
            DISH_TAGS.forEach { tag ->
                SelectChip(featureLabel(tag), tag in state.tags, { actions.onTag(tag) }, tag = "dish_tag_$tag")
            }
        }
        state.error?.let { ErrorBanner(it.asString()) }
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun DishFormPreview() {
    WhereverTheme {
        DishFormContent(
            DishFormUiState(
                name = "Latte",
                description = "Doble espresso con leche",
                price = "62",
                section = "Café",
                tags = setOf("vegetariano")
            ),
            sections = listOf("Café", "Cocina"),
            actions = DishFormActions()
        )
    }
}
