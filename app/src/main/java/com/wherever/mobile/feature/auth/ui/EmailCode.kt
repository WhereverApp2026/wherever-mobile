package com.wherever.mobile.feature.auth.ui

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.wherever.mobile.R
import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.designsystem.LabeledTextField
import com.wherever.mobile.core.ui.UiText
import com.wherever.mobile.core.ui.fieldErrors
import com.wherever.mobile.core.ui.formatCountdown

/** Códigos de 6 dígitos del correo (specs/nv-58, backend nv-91 y nv-94). */
const val EMAIL_CODE_LENGTH = 6

/** La API no deja pedir otro código antes de 60 s. */
internal const val CODE_RESEND_SECONDS = 60L

private const val SECONDS_PER_HOUR = 3_600L
private const val SECONDS_PER_MINUTE = 60L

/** Solo dígitos y como máximo 6: lo que se pega del correo también pasa por aquí. */
internal fun sanitizeCode(raw: String): String = raw.filter(Char::isDigit).take(EMAIL_CODE_LENGTH)

internal fun isCompleteCode(code: String): Boolean = code.length == EMAIL_CODE_LENGTH

/** Qué pasó con el código según la API (D-58d). */
internal enum class CodeProblem { INVALID, LOCKED }

/**
 * 400 genérico (`AppError.Unknown`), 410 o 422 con el campo `codigo`: código incorrecto o vencido.
 * 423: demasiados intentos, hay que pedir otro. Lo demás no es del código.
 */
internal fun AppError.codeProblem(): CodeProblem? = when {
    this is AppError.Locked -> CodeProblem.LOCKED
    this is AppError.Unknown || this is AppError.Gone -> CodeProblem.INVALID
    this is AppError.Validation && fieldErrors().containsKey("codigo") -> CodeProblem.INVALID
    else -> null
}

internal fun CodeProblem.message(): UiText = when (this) {
    CodeProblem.INVALID -> UiText.Res(R.string.code_invalid)
    CodeProblem.LOCKED -> UiText.Res(R.string.code_locked)
}

/** Campo del código: teclado numérico, solo dígitos, 6 como máximo (D-58a). */
@Composable
internal fun CodeField(
    value: String,
    onValueChange: (String) -> Unit,
    error: String?,
    tag: String,
    imeAction: ImeAction = ImeAction.Next,
    onDone: () -> Unit = {}
) {
    LabeledTextField(
        label = stringResource(R.string.code_label),
        value = value,
        onValueChange = { onValueChange(sanitizeCode(it)) },
        placeholder = stringResource(R.string.code_placeholder),
        error = error,
        supporting = stringResource(R.string.code_help),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        tag = tag
    )
}

/** «Reenviar código» o la espera: con el tope diario la API puede pedir horas (`Retry-After`). */
@Composable
internal fun resendLabel(secondsLeft: Long): String = when {
    secondsLeft <= 0L -> stringResource(R.string.code_resend)
    secondsLeft >= SECONDS_PER_HOUR -> stringResource(
        R.string.code_resend_in_hours,
        (secondsLeft / SECONDS_PER_HOUR).toInt(),
        ((secondsLeft % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE).toInt()
    )
    else -> stringResource(R.string.code_resend_in, formatCountdown(secondsLeft))
}
