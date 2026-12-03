package com.wherever.mobile.feature.plans.ui

import com.wherever.mobile.feature.plans.domain.TravelMode

/** Lo que pide 15_Llegar; la navegación y los permisos los resuelve la pantalla. */
data class PlanArriveActions(
    val onBack: () -> Unit = {},
    val onSelect: (TravelMode) -> Unit = {},
    val onStart: () -> Unit = {},
    val onAskLocation: () -> Unit = {},
    val onRetry: () -> Unit = {}
)

/** Lo que pide 18_Navegando; salir y «Ya llegué» los resuelve la navegación. */
data class PlanNavigateActions(
    val onExit: () -> Unit = {},
    val onArrived: () -> Unit = {},
    val onRecenter: () -> Unit = {},
    val onOverview: () -> Unit = {},
    val onRetry: () -> Unit = {},
    /** Modo plan (specs/nv-94): saltar a la siguiente parada y, en la última, terminar el plan. */
    val onNextStop: () -> Unit = {},
    val onFinish: () -> Unit = {}
)
