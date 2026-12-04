package com.wherever.mobile.feature.business.ui

/** Eventos de 57_NegCobros. */
internal data class PaymentsActions(
    val onBack: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onMore: () -> Unit = {},
    val onConnect: () -> Unit = {},
    val onBank: () -> Unit = {},
    /** Cobros de reservas (nv-73). */
    val onCharges: () -> Unit = {},
    val onMessageShown: () -> Unit = {}
)
