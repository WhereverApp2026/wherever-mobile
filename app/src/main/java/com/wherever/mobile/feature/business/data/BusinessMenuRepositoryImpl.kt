package com.wherever.mobile.feature.business.data

import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.network.safeApiCall
import com.wherever.mobile.feature.business.domain.BusinessMenuRepository
import com.wherever.mobile.feature.business.domain.NewDish
import javax.inject.Inject

class BusinessMenuRepositoryImpl @Inject constructor(private val api: BusinessMenuApi) : BusinessMenuRepository {
    override suspend fun create(businessId: String, dish: NewDish): Result<Unit> = safeApiCall {
        api.create(
            businessId,
            NewDishDto(
                section = dish.section.trim(),
                name = dish.name.trim(),
                description = dish.description.trim(),
                price = dish.price,
                tags = dish.tags,
                imageId = dish.imageId
            )
        )
        Unit
    }
}
