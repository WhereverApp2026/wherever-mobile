package com.wherever.mobile.feature.vaca.ui

/** Eventos de «Mis cuentas». */
internal data class MyDebtsActions(
    val onBack: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onPaid: (Boolean) -> Unit = {},
    val onGroup: (String) -> Unit = {}
)
