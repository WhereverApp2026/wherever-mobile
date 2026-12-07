package com.wherever.mobile.feature.account.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT

@Serializable
data class ChangePasswordDto(
    @SerialName("password_actual") val current: String,
    @SerialName("password_nuevo") val new: String
)

@Serializable
data class ChangeEmailDto(
    @SerialName("correo_nuevo") val newEmail: String,
    @SerialName("password") val password: String
)

/** `PUT /usuarios/yo/telefono` (specs/nv-80): E.164; la API guarda solo su HMAC. */
@Serializable
data class PhoneDto(@SerialName("telefono") val phone: String)

/** Respuesta del `PUT` y campo de `GET /usuarios/yo`: el número nunca vuelve, solo si hay uno. */
@Serializable
data class PhoneStatusDto(@SerialName("telefono_registrado") val registered: Boolean = false)

/** wherever-backend `docs/endpoints.md`, nv-04 y nv-05 (J1, A1). */
interface AccountApi {
    @PUT("auth/password")
    suspend fun changePassword(@Body body: ChangePasswordDto)

    /** Responde el perfil; la app lo vuelve a leer con `GET /usuarios/yo` para guardar `version`. */
    @PUT("usuarios/yo/correo")
    suspend fun changeEmail(@Body body: ChangeEmailDto)

    @POST("usuarios/yo/exportar")
    suspend fun requestExport()

    @DELETE("usuarios/yo/historial")
    suspend fun clearHistory()

    @PUT("usuarios/yo/telefono")
    suspend fun changePhone(@Body body: PhoneDto): PhoneStatusDto

    /** Solo se lee `telefono_registrado`; el resto del perfil lo guarda `ProfileRepository` en Room. */
    @GET("usuarios/yo")
    suspend fun phoneStatus(): PhoneStatusDto
}
