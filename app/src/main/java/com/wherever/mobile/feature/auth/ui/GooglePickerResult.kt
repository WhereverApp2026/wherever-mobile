package com.wherever.mobile.feature.auth.ui

/** Lo que devuelve el selector de cuentas de Google. */
sealed interface GooglePickerResult {
    /** El `id_token` solo pasa de aquí al ViewModel; su `toString()` no lo muestra. */
    class Token(val idToken: String) : GooglePickerResult {
        override fun toString(): String = "Token(***)"
    }

    /** El usuario cerró el selector: no es un error. */
    data object Cancelled : GooglePickerResult

    /** No hay cuentas de Google en el teléfono. */
    data object NoAccount : GooglePickerResult

    data object Failed : GooglePickerResult
}
