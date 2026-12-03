package com.wherever.mobile.feature.reservations.domain

import com.wherever.mobile.core.common.Result
import java.time.Clock
import java.time.Instant
import java.time.LocalDate

/** Un turno de `GET /lugares/{id}/disponibilidad`; `time` es RFC 3339 en UTC. */
data class TimeSlot(val time: String, val available: Boolean, val freeSeats: Int)

enum class ReservationStatus(val apiName: String) {
    /** Apartada mientras se paga el anticipo (backend nv-59/nv-60). */
    HELD("bloqueada"),
    PENDING("pendiente"),
    CONFIRMED("confirmada"),
    ATTENDED("asistio"),
    NO_SHOW("no_asistio"),
    EXPIRED("expirada"),
    CANCELLED("cancelada"),
    OTHER("");

    companion object {
        fun from(apiName: String): ReservationStatus = entries.firstOrNull { it.apiName == apiName } ?: OTHER
    }
}

data class CancellationPolicy(val type: String, val hoursLimit: Int, val percentBefore: Int, val percentAfter: Int)

data class ReservationMessage(val id: String, val text: String, val createdAt: String)

data class Reservation(
    val id: String,
    val code: String,
    val placeId: String,
    val dateTime: String,
    val people: Int,
    val note: String?,
    val status: ReservationStatus,
    val holdExpiresAt: String?,
    val depositCents: Long,
    val policy: CancellationPolicy,
    val refundCents: Long,
    val canChange: Boolean,
    val canCancel: Boolean,
    val version: Int,
    val messages: List<ReservationMessage> = emptyList()
)

/** Con anticipo y ya cobrado: la reserva salió de «apartada» por el pago (nv-68). */
val Reservation.depositPaid: Boolean
    get() = depositCents > 0 && status in PAID_STATUSES

private val PAID_STATUSES = setOf(
    ReservationStatus.PENDING,
    ReservationStatus.CONFIRMED,
    ReservationStatus.ATTENDED,
    ReservationStatus.NO_SHOW
)

/** Apartada con anticipo por pagar: muestra «Pagar anticipo» (nv-68). */
val Reservation.awaitingDeposit: Boolean
    get() = depositCents > 0 && status == ReservationStatus.HELD

/**
 * «Registrar llegada» (specs/nv-71, D-71a): el día de la reserva en la zona del teléfono, si sigue en pie.
 * Apartada (falta el anticipo), cancelada, vencida o ya marcada por el negocio no lo ofrecen.
 */
fun Reservation.canRegisterArrival(clock: Clock): Boolean {
    if (status !in ARRIVAL_STATUSES) return false
    val day = runCatching { Instant.parse(dateTime).atZone(clock.zone).toLocalDate() }.getOrNull()
    return day == LocalDate.now(clock)
}

private val ARRIVAL_STATUSES = setOf(ReservationStatus.PENDING, ReservationStatus.CONFIRMED)

data class ReservationPage(val items: List<Reservation>, val nextCursor: String?)

data class RefundQuote(val cents: Long, val percent: Int)

/** Datos de una reserva nueva. `idempotencyKey` se repite en cada reintento del mismo intento. */
data class NewReservation(
    val placeId: String,
    val dateTime: String,
    val people: Int,
    val note: String?,
    val idempotencyKey: String
)

/** Reservas del consumidor (wherever-backend nv-59, J5). */
interface ReservationsRepository {
    suspend fun availability(placeId: String, date: LocalDate, people: Int): Result<List<TimeSlot>>

    suspend fun create(reservation: NewReservation): Result<Reservation>

    suspend fun list(upcoming: Boolean, cursor: String? = null): Result<ReservationPage>

    suspend fun get(id: String): Result<Reservation>

    suspend fun refundQuote(id: String): Result<RefundQuote>

    suspend fun cancel(id: String, reason: String?): Result<Reservation>

    /** `PATCH` con `If-Match` de [Reservation.version]; versión vieja = 409. */
    suspend fun changeTime(reservation: Reservation, dateTime: String): Result<Reservation>

    /** `POST /reservas/{id}/pago` (nv-68): misma llave = mismo pago; cada intento nuevo lleva otra. */
    suspend fun startPayment(reservationId: String, idempotencyKey: String): Result<DepositPayment>

    /** `GET /pagos/{id}/estado` (nv-68). */
    suspend fun paymentStatus(paymentId: String): Result<PaymentStatus>
}
