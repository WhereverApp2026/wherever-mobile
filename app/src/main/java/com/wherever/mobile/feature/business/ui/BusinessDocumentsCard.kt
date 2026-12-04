package com.wherever.mobile.feature.business.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.Danger
import com.wherever.mobile.core.designsystem.Spacing
import com.wherever.mobile.core.designsystem.SurfaceCard
import com.wherever.mobile.feature.business.domain.BUSINESS_ZONE
import com.wherever.mobile.feature.business.domain.BusinessDocument

/**
 * Documentos del expediente en 58_NegPerfil (specs/nv-73): qué se subió, cuándo y su estado. Solo metadatos; el
 * archivo no se descarga.
 */
@Composable
internal fun BusinessDocumentsCard(documents: List<BusinessDocument>) {
    SurfaceCard(modifier = Modifier.testTag("biz_profile_documents")) {
        Column(modifier = Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(
                stringResource(R.string.biz_documents_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (documents.isEmpty()) {
                Text(
                    stringResource(R.string.biz_documents_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            documents.forEachIndexed { index, document ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DocumentRow(document)
            }
        }
    }
}

@Composable
private fun DocumentRow(document: BusinessDocument) {
    Column(modifier = Modifier.fillMaxWidth().testTag("biz_document_${document.type}")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(documentLabel(document.type)),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            Text(
                stringResource(if (document.current) R.string.biz_documents_current else R.string.biz_documents_old),
                style = MaterialTheme.typography.labelMedium,
                color = if (document.current) MaterialTheme.colorScheme.onSurfaceVariant else Danger
            )
        }
        val dates = listOfNotNull(
            document.uploadedAt?.let {
                stringResource(R.string.biz_documents_uploaded, it.atZone(BUSINESS_ZONE).toLocalDate().shortText())
            },
            document.deleteAfter?.let {
                stringResource(R.string.biz_documents_delete_after, it.atZone(BUSINESS_ZONE).toLocalDate().shortText())
            }
        )
        if (dates.isNotEmpty()) {
            Text(
                dates.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun documentLabel(type: String): Int = when (type) {
    "ine_frente" -> R.string.biz_documents_ine_front
    "ine_reverso" -> R.string.biz_documents_ine_back
    "comprobante_domicilio" -> R.string.biz_documents_address
    "datos_fiscales" -> R.string.biz_documents_tax
    "cuenta_deposito" -> R.string.biz_documents_bank
    else -> R.string.biz_documents_other
}
