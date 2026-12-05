package com.wherever.mobile.feature.plans.data

import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.network.safeApiCall
import com.wherever.mobile.feature.places.data.toDomain
import com.wherever.mobile.feature.plans.domain.Mobility
import com.wherever.mobile.feature.plans.domain.SharedPlan
import com.wherever.mobile.feature.plans.domain.SharedPlansRepository
import com.wherever.mobile.feature.plans.domain.SharedStop
import javax.inject.Inject

class SharedPlansRepositoryImpl @Inject constructor(private val api: SharedPlansApi) : SharedPlansRepository {
    override suspend fun open(code: String): Result<SharedPlan> =
        safeApiCall { api.open(ShareCodeDto(code)).toDomain() }

    override suspend fun join(code: String): Result<String> = safeApiCall { api.join(ShareCodeDto(code)).id }
}

internal fun SharedPlanDto.toDomain() = SharedPlan(
    name = name,
    date = date,
    people = people,
    mobility = Mobility.from(mobility),
    costPerPerson = costPerPerson,
    stops = stops.sortedBy { it.arrives }.map { SharedStop(it.place?.toDomain(), it.arrives, it.minutes) },
    capacity = capacity.max,
    taken = capacity.taken,
    expiresAt = expiresAt
)
