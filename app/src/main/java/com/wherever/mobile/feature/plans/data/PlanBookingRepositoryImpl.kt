package com.wherever.mobile.feature.plans.data

import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.common.map
import com.wherever.mobile.core.network.safeApiCall
import com.wherever.mobile.feature.plans.domain.PlanBooking
import com.wherever.mobile.feature.plans.domain.PlanBookingRepository
import com.wherever.mobile.feature.plans.domain.StopBooking
import com.wherever.mobile.feature.plans.domain.StopBookingStatus
import com.wherever.mobile.feature.plans.domain.StopReservation
import com.wherever.mobile.feature.reservations.data.ReservationDto
import com.wherever.mobile.feature.reservations.data.ReservationsApi
import javax.inject.Inject

private const val NOTE_MAX = 140
private const val PAGE_SIZE = 50
private const val MAX_PAGES = 3
private const val HELD = "bloqueada"
private val ACTIVE = setOf(HELD, "pendiente", "confirmada")

/**
 * La API no guarda el resultado de «Reservar el plan»: el último se recuerda en memoria por plan (singleton)
 * y se pone al día con mis reservas próximas, que traen `plan_id` y `parada_id`.
 */
class PlanBookingRepositoryImpl @Inject constructor(
    private val api: PlansApi,
    private val reservations: ReservationsApi
) : PlanBookingRepository {
    private val last = mutableMapOf<String, PlanBooking>()

    override suspend fun book(
        planId: String,
        idempotencyKey: String,
        people: Int?,
        note: String?
    ): Result<PlanBooking> = safeApiCall {
        val trimmed = note?.trim()?.takeIf { it.isNotEmpty() }?.take(NOTE_MAX)
        api.bookAll(planId, idempotencyKey, BookPlanDto(people, trimmed))
    }.map { dto ->
        val known = last[planId]?.stops?.associateBy { it.stopId }.orEmpty()
        val stops = dto.results.map { result ->
            val booking = result.toDomain()
            val previous = known[booking.stopId]
            // `ya_reservada` llega sin reserva: si ya se conocía (intento anterior), se conserva para pagarla.
            val keepPrevious = booking.status == StopBookingStatus.ALREADY_BOOKED && previous?.reservation != null
            if (keepPrevious) previous else booking
        }
        totals(stops).also { last[planId] = it }
    }

    override suspend fun summary(planId: String): Result<PlanBooking?> {
        val known = last[planId]
        return when (val fresh = safeApiCall { mine(planId) }) {
            is Result.Failure -> if (known != null) Result.Success(known) else fresh
            is Result.Success -> {
                val merged = merge(known, fresh.data)
                if (merged != null) last[planId] = merged else last.remove(planId)
                Result.Success(merged)
            }
        }
    }

    /** Mis reservas activas de ese plan por parada (hasta [MAX_PAGES] páginas de próximas). */
    private suspend fun mine(planId: String): Map<String, ReservationDto> {
        val found = mutableMapOf<String, ReservationDto>()
        var cursor: String? = null
        var pages = 0
        do {
            val result = reservations.list("proximas", cursor, PAGE_SIZE)
            result.items
                .filter { it.planId == planId && it.status in ACTIVE }
                .forEach { dto -> dto.stopId?.let { found.putIfAbsent(it, dto) } }
            cursor = result.nextCursor?.takeIf { it.isNotBlank() }
            pages++
        } while (cursor != null && pages < MAX_PAGES)
        return found
    }

    /**
     * Lo que se sabía, con el estado de hoy de cada reserva: una que ya no está activa (venció el apartado o se
     * canceló) sale del resumen y la parada vuelve a «Sin reservar».
     */
    private fun merge(known: PlanBooking?, fresh: Map<String, ReservationDto>): PlanBooking? {
        val previous = known?.stops.orEmpty()
        val updated = previous.mapNotNull { stop ->
            val dto = fresh[stop.stopId]
            when {
                dto != null -> dto.toStopBooking(stop.stopId)
                stop.reservation != null -> null
                else -> stop
            }
        }
        val added = fresh
            .filterKeys { id -> previous.none { it.stopId == id } }
            .map { (id, dto) -> dto.toStopBooking(id) }
        val stops = updated + added
        return stops.takeIf { it.isNotEmpty() }?.let(::totals)
    }
}

private fun totals(stops: List<StopBooking>): PlanBooking {
    val toPay = stops.filter { it.needsDeposit }
    return PlanBooking(stops, toPay.sumOf { it.reservation?.depositCents ?: 0L }, toPay.size)
}

private fun StopBookingDto.toDomain() = StopBooking(
    stopId = stopId,
    placeId = placeId,
    status = StopBookingStatus.from(status),
    reservation = reservation?.toStopReservation(),
    reason = reason?.takeIf { it.isNotBlank() }
)

private fun ReservationDto.toStopBooking(stopId: String) = StopBooking(
    stopId = stopId,
    placeId = placeId,
    status = if (status == HELD) StopBookingStatus.AWAITING_DEPOSIT else StopBookingStatus.BOOKED,
    reservation = toStopReservation()
)

private fun ReservationDto.toStopReservation() = StopReservation(id, code, dateTime, deposit.cents)
