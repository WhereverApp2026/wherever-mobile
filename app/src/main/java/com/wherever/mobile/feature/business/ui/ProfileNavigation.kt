package com.wherever.mobile.feature.business.ui

/** A dónde lleva cada fila de 58_NegPerfil. */
internal data class ProfileNavigation(
    val onData: () -> Unit = {},
    val onGallery: () -> Unit = {},
    /** 114 «Mi menú» (specs/nv-85). */
    val onMenu: () -> Unit = {},
    /** 116 «Eventos» (specs/nv-86). */
    val onEvents: () -> Unit = {},
    val onPayments: () -> Unit = {},
    val onCapacity: () -> Unit = {},
    val onCounterQr: () -> Unit = {},
    val onTax: (Boolean?) -> Unit = {},
    val onExit: (ProfileExit) -> Unit = {}
)
