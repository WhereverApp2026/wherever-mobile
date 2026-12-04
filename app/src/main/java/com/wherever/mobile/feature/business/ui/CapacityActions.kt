package com.wherever.mobile.feature.business.ui

import java.time.LocalDate

/** Eventos de 55_NegHoras. */
internal data class CapacityActions(
    val onBack: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onDay: (LocalDate) -> Unit = {},
    val onCapacity: (Int) -> Unit = {},
    val onTurn: (Int) -> Unit = {},
    val onDepositEnabled: (Boolean) -> Unit = {},
    val onDeposit: (Long) -> Unit = {},
    val onSave: () -> Unit = {},
    /** Cupo por hora (nv-73): día (0 = domingo), hora y lugares. */
    val onHourSeats: (Int, String, Int) -> Unit = { _, _, _ -> },
    val onSaveGrid: () -> Unit = {},
    val onMessageShown: () -> Unit = {}
)
