package com.wherever.mobile.feature.business.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path

@Serializable
data class NewDishDto(
    @SerialName("seccion") val section: String,
    @SerialName("nombre") val name: String,
    @SerialName("descripcion") val description: String,
    @SerialName("precio") val price: Double,
    @SerialName("etiquetas") val tags: List<String>,
    @SerialName("imagen_id") val imageId: String?
)

@Serializable
data class DishDto(@SerialName("id") val id: String)

/** wherever-backend nv-56: platillos del dueño (specs/nv-85). */
interface BusinessMenuApi {
    @POST("negocios/{id}/menu")
    suspend fun create(@Path("id") businessId: String, @Body body: NewDishDto): DishDto
}
