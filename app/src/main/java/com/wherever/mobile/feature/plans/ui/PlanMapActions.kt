package com.wherever.mobile.feature.plans.ui

/** Lo que pueden pedir 13_Mapa y 14_MapaFull; la navegación la resuelve la pantalla. */
data class PlanMapActions(
    val onBack: () -> Unit = {},
    val onFull: () -> Unit = {},
    /** «Cómo llegar» (13) y «Ver pasos» (14): 15_Llegar a la primera parada. */
    val onDirections: () -> Unit = {},
    /** «Iniciar ruta» (14): 18_Navegando a la primera parada. */
    val onStartRoute: () -> Unit = {},
    val onRetry: () -> Unit = {}
)
