package com.wherever.mobile.feature.coupons.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class WalletCouponDto(
    @SerialName("id") val id: String,
    @SerialName("cupon_id") val couponId: String = "",
    @SerialName("negocio_id") val placeId: String = "",
    @SerialName("negocio_nombre") val placeName: String = "",
    @SerialName("titulo") val title: String = "",
    @SerialName("tipo") val kind: String = "",
    @SerialName("valor") val value: Int? = null,
    @SerialName("estado") val state: String = "",
    @SerialName("vence_en") val expiresAt: String = ""
)

@Serializable
data class WalletPageDto(
    @SerialName("items") val items: List<WalletCouponDto> = emptyList(),
    @SerialName("siguiente_cursor") val nextCursor: String? = null
)

/** Cupón público: solo lo que usa el detalle. */
@Serializable
data class PublicCouponDto(
    @SerialName("id") val id: String = "",
    @SerialName("condiciones") val conditions: String? = null
)

@Serializable
data class RedeemCodeDto(@SerialName("codigo") val code: String, @SerialName("expira_en") val expiresAt: String = "")

/** Cupón público de `GET /cupones/cerca` con su distancia (specs/nv-79). */
@Serializable
data class NearbyCouponDto(
    @SerialName("id") val id: String,
    @SerialName("negocio_id") val placeId: String = "",
    @SerialName("negocio_nombre") val placeName: String = "",
    @SerialName("titulo") val title: String = "",
    @SerialName("tipo") val kind: String = "",
    @SerialName("valor") val value: Int? = null,
    @SerialName("vigencia_fin") val validUntil: String = "",
    @SerialName("distancia_m") val distanceM: Double? = null
)

@Serializable
data class NearbyPageDto(@SerialName("items") val items: List<NearbyCouponDto> = emptyList())

/** wherever-backend `docs/endpoints.md`, grupo cupones (nv-61). Propia de nv-29; la del negocio es nv-37. */
interface CouponsApi {
    @GET("mis-cupones")
    suspend fun wallet(
        @Query("filtro") filter: String,
        @Query("cursor") cursor: String?,
        @Query("limite") limit: Int
    ): WalletPageDto

    @GET("cupones/{id}")
    suspend fun coupon(@Path("id") id: String): PublicCouponDto

    @POST("mis-cupones/{id}/canjear")
    suspend fun redeem(@Path("id") id: String): RedeemCodeDto

    /** Sin sesión; del más cercano al más lejano (specs/nv-79). */
    @GET("cupones/cerca")
    suspend fun nearby(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double,
        @Query("radio_km") radiusKm: Int,
        @Query("limite") limit: Int
    ): NearbyPageDto

    /** 201 con el cupón de la cartera; ya guardado o agotado = 409. */
    @POST("cupones/{id}/guardar")
    suspend fun save(@Path("id") couponId: String): WalletCouponDto

    @DELETE("mis-cupones/{id}")
    suspend fun remove(@Path("id") walletId: String): Response<Unit>
}
