package com.wherever.mobile.feature.plans.ui

/** Lo que la pantalla de resumen puede abrir: la pasarela de nv-68 y el detalle de una reserva. */
data class PlanBookingNavigation(
    val onBack: () -> Unit = {},
    val onPay: (String) -> Unit = {},
    val onReservation: (String) -> Unit = {}
)
