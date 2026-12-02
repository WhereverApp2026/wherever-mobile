package com.wherever.mobile.feature.plans.domain

import com.wherever.mobile.core.common.Result

/** Lo que pasó con una parada al reservar todo el plan (`estado` de `POST /planes/{id}/reservas`). */
enum class StopBookingStatus(val apiValue: String) {
    BOOKED("reservada"),

    /** Apartada: espera el pago del anticipo (nv-68). */
    AWAITING_DEPOSIT("pendiente"),

    /** La parada ya tenía una reserva activa del plan, de cualquier integrante. */
    ALREADY_BOOKED("ya_reservada"),
    NOT_ACCEPTED("no_acepta_reservas"),
    FULL("sin_cupo"),
    OUT_OF_HOURS("fuera_de_horario"),

    /** Lo demás que rechaza la API (`motivo`, p. ej. `demasiados_apartados`) o un estado nuevo. */
    FAILED("no_reservada");

    val booked: Boolean get() = this == BOOKED || this == AWAITING_DEPOSIT || this == ALREADY_BOOKED

    companion object {
        fun from(value: String): StopBookingStatus = entries.firstOrNull { it.apiValue == value } ?: FAILED
    }
}

/** La reserva que quedó en una parada: lo que el resumen necesita para abrirla o pagarla. */
data class StopReservation(val id: String, val code: String, val dateTime: String, val depositCents: Long)

data class StopBooking(
    val stopId: String,
    val placeId: String,
    val status: StopBookingStatus,
    val reservation: StopReservation? = null,
    val reason: String? = null
) {
    /** «Pagar anticipo» abre la pasarela de nv-68 con esta reserva. */
    val needsDeposit: Boolean get() = status == StopBookingStatus.AWAITING_DEPOSIT && reservation != null
}

/** Resumen por parada; [depositTotalCents] suma los anticipos por pagar y [toPay] cuenta esas reservas. */
data class PlanBooking(val stops: List<StopBooking>, val depositTotalCents: Long, val toPay: Int)

/** Reservar todo un plan (backend nv-89, app nv-69). */
interface PlanBookingRepository {
    /**
     * `POST /planes/{id}/reservas` con [idempotencyKey] (uno nuevo por intento). Sin [people] la API usa
     * las personas del plan. Una parada `ya_reservada` conserva la reserva que ya se conocía de ella.
     */
    suspend fun book(
        planId: String,
        idempotencyKey: String,
        people: Int? = null,
        note: String? = null
    ): Result<PlanBooking>

    /**
     * El resumen que abre 45_GrupoChat o 39_Plan: el último resultado de esta sesión, al día con mis reservas
     * próximas de ese plan (`GET /reservas`). Sin nada que mostrar = `null`.
     */
    suspend fun summary(planId: String): Result<PlanBooking?>
}
