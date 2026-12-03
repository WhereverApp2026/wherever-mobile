package com.wherever.mobile.feature.business.domain

import com.wherever.mobile.core.common.Result

/** Límites de `POST /negocios/{id}/menu`. */
const val DISH_SECTION_MAX = 30
const val DISH_NAME_MAX = 60
const val DISH_DESCRIPTION_MAX = 140
const val DISH_PRICE_MAX = 100_000.0

/** Etiquetas que acepta la API; otra da 422. */
val DISH_TAGS = listOf("vegetariano", "picante", "sin_gluten")

/** Platillo nuevo (115). [price] en pesos. Siempre nace disponible: ver specs/nv-85 §3. */
data class NewDish(
    val section: String,
    val name: String,
    val description: String,
    val price: Double,
    val tags: List<String>,
    val imageId: String?
)

/** Menú del dueño (specs/nv-85). Se lee con `PlacesRepository.menu`: la API no tiene lectura para el dueño. */
interface BusinessMenuRepository {
    /** 409 `limite_menu` con 200 platillos. */
    suspend fun create(businessId: String, dish: NewDish): Result<Unit>
}
