package com.wherever.mobile.feature.business.data

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.DispatcherProvider
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.network.safeApiCall
import com.wherever.mobile.feature.business.domain.BusinessDocument
import com.wherever.mobile.feature.business.domain.BusinessOpsRepository
import com.wherever.mobile.feature.business.domain.Charge
import com.wherever.mobile.feature.business.domain.ChargeFilter
import com.wherever.mobile.feature.business.domain.ChargePage
import com.wherever.mobile.feature.business.domain.ChargeStatus
import com.wherever.mobile.feature.business.domain.ChargeTotals
import com.wherever.mobile.feature.business.domain.Crowd
import com.wherever.mobile.feature.business.domain.HourSeats
import com.wherever.mobile.feature.business.domain.HourlyCapacity
import com.wherever.mobile.feature.business.domain.SeatsOverride
import java.time.Instant
import java.time.format.DateTimeParseException
import javax.inject.Inject
import kotlinx.coroutines.withContext

private const val CHARGES_LIMIT = 20
private const val BADGE_FILE = "wherever-sello.svg"

/** Contra la API real (specs/nv-73). Solo la insignia se guarda, y solo cuando el dueño la pide. */
class BusinessOpsRepositoryImpl @Inject constructor(
    private val api: BusinessOpsApi,
    private val saver: ReportSaver,
    private val dispatchers: DispatcherProvider
) : BusinessOpsRepository {
    override suspend fun hourlyCapacity(businessId: String): Result<HourlyCapacity> =
        safeApiCall { api.capacityGrid(businessId).toDomain() }

    override suspend fun saveHourlyCapacity(
        businessId: String,
        version: Long,
        overrides: List<SeatsOverride>
    ): Result<HourlyCapacity> = safeApiCall {
        val body = CapacityGridBody(overrides.map { SeatsOverrideDto(it.day, it.hour, it.seats) })
        api.saveCapacityGrid(businessId, "\"$version\"", body).toDomain()
    }

    override suspend fun charges(businessId: String, filter: ChargeFilter, cursor: String?): Result<ChargePage> =
        safeApiCall {
            val page = api.charges(
                id = businessId,
                cursor = cursor,
                limit = CHARGES_LIMIT,
                from = filter.from?.toString(),
                to = filter.to?.toString(),
                status = filter.status?.apiValue
            )
            ChargePage(
                items = page.items.orEmpty().map { it.toDomain() },
                nextCursor = page.nextCursor?.takeIf { it.isNotBlank() },
                totals = page.totals?.let { ChargeTotals(it.payments, it.deposit, it.refunds, it.fee, it.net) }
            )
        }

    override suspend fun documents(businessId: String): Result<List<BusinessDocument>> = safeApiCall {
        api.documents(businessId).items.orEmpty().map {
            BusinessDocument(it.type, instantOrNull(it.uploadedAt), it.state, instantOrNull(it.deleteAfter))
        }
    }

    override suspend fun downloadSealBadge(businessId: String): Result<String> {
        val saved = safeApiCall {
            val body = api.sealBadge(businessId)
            withContext(dispatchers.io) { body.use { saver.save(BADGE_FILE, MIME_SVG, it.byteStream()) } }
        }
        return when (saved) {
            is Result.Success -> if (saved.data) Result.Success(BADGE_FILE) else Result.Failure(AppError.Unknown())
            is Result.Failure -> saved
        }
    }
}

private fun CapacityGridDto.toDomain() = HourlyCapacity(
    days = days.orEmpty().associate { day ->
        day.day to day.hours.orEmpty().map { h ->
            HourSeats(h.hour, h.seats, Crowd.entries.firstOrNull { it.apiValue == h.crowd })
        }
    },
    general = general,
    version = version
)

private fun PayoutDto.toDomain() = Charge(
    id = id,
    reservationAt = instantOrNull(reservationAt),
    chargedAt = instantOrNull(chargedAt),
    deposit = deposit,
    refunds = refunds,
    fee = fee,
    net = net,
    status = ChargeStatus.from(status),
    cardBrand = card?.brand?.takeIf { it.isNotBlank() },
    cardLast4 = card?.last4?.takeIf { it.isNotBlank() }
)

private fun instantOrNull(value: String?): Instant? = value?.let {
    try {
        Instant.parse(it)
    } catch (_: DateTimeParseException) {
        null
    }
}
