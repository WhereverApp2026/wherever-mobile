package com.wherever.mobile.feature.business.ui

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.wherever.mobile.core.designsystem.LabeledTextField

/** HHMM: cuatro dígitos; los dos puntos los pone la app. */
private const val TIME_DIGITS = 4
private const val HOUR_DIGITS = 2

/**
 * Lo escrito a `HH:MM` (specs/nv-60): «1800» → «18:00», «930» → «93:0» (la validación lo rechaza).
 * Ignora todo lo que no sea dígito, así que pegar «18:00» también funciona.
 */
internal fun timeFromDigits(raw: String): String {
    val digits = raw.filter(Char::isDigit).take(TIME_DIGITS)
    return if (digits.length <= HOUR_DIGITS) digits else digits.take(HOUR_DIGITS) + ":" + digits.drop(HOUR_DIGITS)
}

/** Muestra «1800» como «18:00» sin meter los dos puntos en lo editable: el cursor no salta. */
private object TimeTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        if (digits.length <= HOUR_DIGITS) return TransformedText(text, OffsetMapping.Identity)
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = if (offset <= HOUR_DIGITS) offset else offset + 1

            override fun transformedToOriginal(offset: Int): Int = if (offset <= HOUR_DIGITS) offset else offset - 1
        }
        return TransformedText(AnnotatedString(timeFromDigits(digits)), mapping)
    }
}

/**
 * Campo de hora con teclado numérico. El teclado numérico de muchos teléfonos (Samsung) no trae «:»,
 * así que se escriben solo los dígitos y `value`/`onValueChange` siguen en `HH:MM`.
 */
@Composable
internal fun TimeField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    tag: String = ""
) {
    LabeledTextField(
        label = label,
        value = value.filter(Char::isDigit).take(TIME_DIGITS),
        onValueChange = { onValueChange(timeFromDigits(it)) },
        modifier = modifier,
        placeholder = placeholder,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        visualTransformation = TimeTransformation,
        tag = tag
    )
}
