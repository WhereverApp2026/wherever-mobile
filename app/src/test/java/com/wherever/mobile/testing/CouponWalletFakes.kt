package com.wherever.mobile.testing

import com.wherever.mobile.core.common.PageResult
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.coupons.domain.CouponKind
import com.wherever.mobile.feature.coupons.domain.CouponRepository
import com.wherever.mobile.feature.coupons.domain.CouponsTab
import com.wherever.mobile.feature.coupons.domain.NearbyCoupon
import com.wherever.mobile.feature.coupons.domain.RedeemCode
import com.wherever.mobile.feature.coupons.domain.SaveOutcome
import com.wherever.mobile.feature.coupons.domain.WalletCoupon

fun sampleWalletCoupon(
    id: String = "w1",
    kind: CouponKind = CouponKind.TWO_FOR_ONE,
    value: Int? = null,
    state: String = "guardado",
    expiresAt: String = "2026-11-28T05:59:59Z"
) = WalletCoupon(id, "c-$id", "p1", "Café Raíz", "2x1 en café de olla", kind, value, state, expiresAt)

/** Cartera de cupones en memoria (nv-29). */
class FakeCouponRepository : CouponRepository {
    val calls = mutableListOf<String>()
    val walletResults = mutableMapOf<CouponsTab, Result<PageResult<WalletCoupon>>>(
        CouponsTab.AVAILABLE to Result.Success(PageResult(listOf(sampleWalletCoupon()), null)),
        CouponsTab.USED to Result.Success(PageResult(emptyList(), null))
    )
    var cache = mutableMapOf<String, WalletCoupon>()
    var conditionsResult: Result<String?> = Result.Success("Lunes a jueves.")
    var redeemResult: Result<RedeemCode> = Result.Success(RedeemCode("K7Q2MX", "2026-11-25T18:05:00Z"))

    override suspend fun wallet(tab: CouponsTab, cursor: String?): Result<PageResult<WalletCoupon>> {
        calls += "wallet ${tab.apiFilter} ${cursor.orEmpty()}".trim()
        return walletResults.getValue(tab)
    }

    override fun cached(id: String): WalletCoupon? = cache[id]

    override suspend fun conditions(couponId: String): Result<String?> {
        calls += "conditions $couponId"
        return conditionsResult
    }

    override suspend fun redeem(walletId: String): Result<RedeemCode> {
        calls += "redeem $walletId"
        return redeemResult
    }

    // specs/nv-79: cupones cerca, guardar y quitar.
    var nearbyResult: Result<List<NearbyCoupon>> = Result.Success(listOf(sampleNearbyCoupon()))
    var saveResult: Result<SaveOutcome>? = null
    var removeResult: Result<Unit> = Result.Success(Unit)

    override suspend fun nearby(lat: Double, lng: Double): Result<List<NearbyCoupon>> {
        calls += "nearby $lat,$lng"
        return nearbyResult
    }

    override suspend fun save(couponId: String): Result<SaveOutcome> {
        calls += "save $couponId"
        return saveResult ?: Result.Success(
            SaveOutcome.Saved(sampleWalletCoupon(id = "w-$couponId").copy(couponId = couponId))
        )
    }

    override suspend fun remove(walletId: String): Result<Unit> {
        calls += "remove $walletId"
        return removeResult
    }
}

/** Cupón público de «Cerca de ti» (nv-79): su id es el del cupón, no el de la cartera. */
fun sampleNearbyCoupon(couponId: String = "c-n1", distanceM: Int? = 350) = NearbyCoupon(
    WalletCoupon(couponId, couponId, "p5", "Tacos El Güero", "2x1 en tacos", CouponKind.TWO_FOR_ONE, null, "", ""),
    distanceM
)
