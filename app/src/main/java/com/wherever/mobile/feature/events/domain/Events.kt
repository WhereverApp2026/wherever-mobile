package com.wherever.mobile.feature.events.domain

import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.GeoPoint
import java.time.Instant

/** Límites de `POST /eventos`. */
const val EVENT_TITLE_MAX = 60
const val EVENT_DESCRIPTION_MAX = 300

/** Tope de `dias` en `GET /eventos`: un evento más lejano no se puede listar. */
const val EVENT_MAX_DAYS = 30

data class EventDetail(
    val id: String,
    val title: String,
    val description: String,
    val address: String,
    val startsAt: Instant,
    val endsAt: Instant,
    val priceCents: Long,
    val photoUrl: String?,
    val businessId: String?,
    val cancelled: Boolean,
    val inReview: Boolean,
    val version: Int
)

data class NewEvent(
    val businessId: String,
    val title: String,
    val description: String,
    val location: GeoPoint,
    val address: String,
    val startsAt: Instant,
    val endsAt: Instant,
    val priceCents: Long,
    val photoUrl: String?
)

/** Solo lo que cambió: un texto que se vuelve a mandar pasa otra vez por la moderación. */
data class EventChange(
    val title: String? = null,
    val description: String? = null,
    val startsAt: Instant? = null,
    val endsAt: Instant? = null,
    val priceCents: Long? = null,
    val photoUrl: String? = null
)

/** Eventos (specs/nv-86). */
interface EventsRepository {
    /** Publicados del negocio en los próximos [EVENT_MAX_DAYS] días: la API no lista borradores ni pasados. */
    suspend fun upcoming(businessId: String, near: GeoPoint): Result<List<EventDetail>>

    suspend fun detail(id: String): Result<EventDetail>

    suspend fun create(event: NewEvent): Result<EventDetail>

    /** `PATCH` con `If-Match`; versión vieja = `Conflict`. */
    suspend fun update(event: EventDetail, change: EventChange): Result<EventDetail>

    /** Un evento cancelado no se reabre. */
    suspend fun cancel(event: EventDetail): Result<EventDetail>

    suspend fun delete(event: EventDetail): Result<Unit>
}
