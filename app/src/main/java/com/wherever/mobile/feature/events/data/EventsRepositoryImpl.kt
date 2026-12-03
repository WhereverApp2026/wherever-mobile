package com.wherever.mobile.feature.events.data

import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.location.GeoPoint
import com.wherever.mobile.core.network.safeApiCall
import com.wherever.mobile.feature.events.domain.EVENT_MAX_DAYS
import com.wherever.mobile.feature.events.domain.EventChange
import com.wherever.mobile.feature.events.domain.EventDetail
import com.wherever.mobile.feature.events.domain.EventsRepository
import com.wherever.mobile.feature.events.domain.NewEvent
import java.time.Instant
import javax.inject.Inject

/** Los eventos del negocio se crean en su propia ubicación: basta un radio corto y una página de 50. */
private const val OWN_RADIUS_M = 100
private const val PAGE_LIMIT = 50
private const val TYPE_EVENT = "evento"
private const val STATE_CANCELLED = "cancelado"

class EventsRepositoryImpl @Inject constructor(private val api: EventsApi) : EventsRepository {
    override suspend fun upcoming(businessId: String, near: GeoPoint): Result<List<EventDetail>> = safeApiCall {
        api.near(near.lat, near.lng, OWN_RADIUS_M, EVENT_MAX_DAYS, PAGE_LIMIT).items
            .filter { it.businessId == businessId }
            .map { it.toDomain() }
    }

    override suspend fun detail(id: String): Result<EventDetail> = safeApiCall { api.detail(id).toDomain() }

    override suspend fun create(event: NewEvent): Result<EventDetail> = safeApiCall {
        api.create(
            NewEventDto(
                title = event.title,
                type = TYPE_EVENT,
                description = event.description.takeIf(String::isNotBlank),
                businessId = event.businessId,
                location = EventPointDto(event.location.lat, event.location.lng),
                address = event.address,
                startsAt = event.startsAt.toString(),
                endsAt = event.endsAt.toString(),
                priceCents = event.priceCents,
                photoUrl = event.photoUrl
            )
        ).toDomain()
    }

    override suspend fun update(event: EventDetail, change: EventChange): Result<EventDetail> = patch(
        event,
        EventPatchDto(
            title = change.title,
            description = change.description,
            startsAt = change.startsAt?.toString(),
            endsAt = change.endsAt?.toString(),
            priceCents = change.priceCents,
            photoUrl = change.photoUrl
        )
    )

    override suspend fun cancel(event: EventDetail): Result<EventDetail> =
        patch(event, EventPatchDto(state = STATE_CANCELLED))

    override suspend fun delete(event: EventDetail): Result<Unit> =
        safeApiCall { api.delete(event.id, event.ifMatch()) }

    private suspend fun patch(event: EventDetail, body: EventPatchDto): Result<EventDetail> =
        safeApiCall { api.update(event.id, event.ifMatch(), body).toDomain() }

    private fun EventDetail.ifMatch() = "\"$version\""
}

private fun EventDetailDto.toDomain() = EventDetail(
    id = id,
    title = title,
    description = description.orEmpty(),
    address = address,
    startsAt = Instant.parse(startsAt),
    endsAt = Instant.parse(endsAt),
    priceCents = priceCents,
    photoUrl = photoUrl?.takeIf(String::isNotBlank),
    businessId = businessId,
    cancelled = state == STATE_CANCELLED,
    inReview = inReview,
    version = version
)
