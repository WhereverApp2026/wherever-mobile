package com.wherever.mobile.testing

import com.wherever.mobile.core.common.Result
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

/** Cupo por hora de ejemplo: los siete días abren 13:00 y 14:00 con 12 lugares (el general). */
fun sampleHourlyCapacity(version: Long = 3) = HourlyCapacity(
    days = (0..6).associateWith {
        listOf(HourSeats("13:00", 12, Crowd.LOW), HourSeats("14:00", 12, Crowd.PEAK))
    },
    general = 12,
    version = version
)

fun sampleCharge(id: String = "pay1", status: ChargeStatus = ChargeStatus.PAID) = Charge(
    id = id,
    reservationAt = Instant.parse("2026-10-17T21:00:00Z"),
    chargedAt = Instant.parse("2026-10-17T20:00:00Z"),
    deposit = 6_000,
    refunds = 0,
    fee = 600,
    net = 5_400,
    status = status,
    cardBrand = "visa",
    cardLast4 = "4242"
)

/** Cupo por hora, cobros, documentos e insignia en memoria (nv-73); cada llamada queda registrada. */
class FakeBusinessOpsRepository : BusinessOpsRepository {
    var gridResult: Result<HourlyCapacity> = Result.Success(sampleHourlyCapacity())
    var saveGridResult: Result<HourlyCapacity>? = null
    var chargesResult: Result<ChargePage> = Result.Success(
        ChargePage(listOf(sampleCharge()), "c2", ChargeTotals(1, 6_000, 0, 600, 5_400))
    )
    var moreChargesResult: Result<ChargePage> = Result.Success(
        ChargePage(listOf(sampleCharge("pay2")), null, null)
    )
    var documentsResult: Result<List<BusinessDocument>> = Result.Success(
        listOf(BusinessDocument("ine_frente", Instant.parse("2026-10-01T00:00:00Z"), "vigente", null))
    )
    var badgeResult: Result<String> = Result.Success("wherever-sello.svg")

    var gridLoads = 0
    val savedGrids = mutableListOf<Pair<Long, List<SeatsOverride>>>()
    val chargeCalls = mutableListOf<Pair<ChargeFilter, String?>>()
    var badgeCalls = 0

    override suspend fun hourlyCapacity(businessId: String): Result<HourlyCapacity> = gridResult.also { gridLoads++ }

    override suspend fun saveHourlyCapacity(
        businessId: String,
        version: Long,
        overrides: List<SeatsOverride>
    ): Result<HourlyCapacity> {
        savedGrids += version to overrides
        return saveGridResult ?: Result.Success(sampleHourlyCapacity(version + 1))
    }

    override suspend fun charges(businessId: String, filter: ChargeFilter, cursor: String?): Result<ChargePage> {
        chargeCalls += filter to cursor
        return if (cursor == null) chargesResult else moreChargesResult
    }

    override suspend fun documents(businessId: String): Result<List<BusinessDocument>> = documentsResult

    override suspend fun downloadSealBadge(businessId: String): Result<String> = badgeResult.also { badgeCalls++ }
}
