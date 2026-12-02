package com.wherever.mobile.feature.reservations.domain

/**
 * Cobro del anticipo para la PaymentSheet (nv-68). [clientSecret] solo vive en memoria mientras la hoja
 * está abierta: no se guarda, no viaja en rutas y [toString] no lo muestra (specs/nv-68 §5).
 */
class DepositPayment(val paymentId: String, val clientSecret: String, val amountCents: Long, val currency: String) {
    override fun toString(): String =
        "DepositPayment(paymentId=$paymentId, amountCents=$amountCents, currency=$currency)"
}

/** Estados de un pago (wherever-backend `internal/pagos/model.go`). */
enum class PaymentState(val apiName: String) {
    REQUIRES_PAYMENT("requiere_pago"),
    PROCESSING("procesando"),
    APPROVED("aprobado"),
    REJECTED("rechazado"),
    PARTIALLY_REFUNDED("reembolsado_parcial"),
    REFUNDED("reembolsado"),
    OTHER("");

    companion object {
        fun from(apiName: String): PaymentState = entries.firstOrNull { it.apiName == apiName } ?: OTHER
    }
}

/** `GET /pagos/{id}/estado`: el pago y cómo quedó la reserva. */
data class PaymentStatus(val state: PaymentState, val reservationStatus: ReservationStatus)

/** Llave publicable de Stripe por variante (`BuildConfig`); vacía = pago no disponible en esta build. */
data class PaymentsConfig(val publishableKey: String) {
    val enabled: Boolean get() = publishableKey.isNotBlank()
}
