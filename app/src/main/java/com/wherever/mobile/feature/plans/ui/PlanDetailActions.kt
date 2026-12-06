package com.wherever.mobile.feature.plans.ui

import com.wherever.mobile.feature.places.domain.PlaceCard
import com.wherever.mobile.feature.plans.domain.Alternative
import com.wherever.mobile.feature.plans.domain.PlanStop

/** Eventos de 39_Plan, 40_Cambiar y 41_AgregarParada hacia [PlanDetailViewModel]. */
internal data class PlanDetailActions(
    val onBack: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onShare: () -> Unit = {},
    /** 43_CrearGrupo con este plan (specs/nv-25). */
    val onInviteFriends: () -> Unit = {},
    /** «Reservar el plan»: abre el resumen de specs/nv-69 y reserva todas las paradas. */
    val onBookPlan: () -> Unit = {},
    /** 13_Mapa del plan (specs/nv-30, D-30j). */
    val onMap: () -> Unit = {},
    /** «Iniciar plan»: todo el recorrido junto (specs/nv-94). */
    val onStartPlan: () -> Unit = {},
    val onRepeat: () -> Unit = {},
    val onRename: () -> Unit = {},
    val onDelete: () -> Unit = {},
    /** «Crear recuerdo» de un plan pasado (specs/nv-83). */
    val onCreateMemory: () -> Unit = {},
    val onChange: (PlanStop) -> Unit = {},
    val onRemove: (PlanStop) -> Unit = {},
    val onMoveUp: (PlanStop) -> Unit = {},
    val onMoveDown: (PlanStop) -> Unit = {},
    val onShift: (PlanStop, Boolean) -> Unit = { _, _ -> },
    val onCloseChange: () -> Unit = {},
    val onSelectAlternative: (Alternative) -> Unit = {},
    val onSearchAlternative: () -> Unit = {},
    val onAlternativeQuery: (String) -> Unit = {},
    val onReplace: () -> Unit = {},
    val onRemoveFromSheet: () -> Unit = {},
    val onAddStop: () -> Unit = {},
    val onCloseAdd: () -> Unit = {},
    val onAddTab: (AddStopTab) -> Unit = {},
    val onAddQuery: (String) -> Unit = {},
    val onAddSuggestion: (Alternative) -> Unit = {},
    val onAddPlace: (PlaceCard) -> Unit = {},
    /** «Cómo llegar»: 15_Llegar con la ruta a esa parada (specs/nv-30, D-30k). */
    val onDirections: (PlanStop) -> Unit = {},
    /** «Ya llegué»: check-in de la parada (specs/nv-30). */
    val onArrived: (PlanStop) -> Unit = {},
    /** «Entendido» en un cambio sin red que no se aplicó (specs/nv-81). */
    val onDismissOfflineIssue: (String) -> Unit = {}
)

/** Eventos de 42_Compartir hacia [PlanDetailViewModel] (specs/nv-75). */
internal data class PlanShareActions(
    val onDismiss: () -> Unit = {},
    val onSend: () -> Unit = {},
    val onCopy: (String) -> Unit = {},
    val onAskStop: () -> Unit = {},
    val onCancelStop: () -> Unit = {},
    val onStop: () -> Unit = {}
)
