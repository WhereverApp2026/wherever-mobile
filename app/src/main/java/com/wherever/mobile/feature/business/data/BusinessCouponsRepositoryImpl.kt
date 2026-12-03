package com.wherever.mobile.feature.business.data

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.network.ApiJson
import com.wherever.mobile.core.network.safeApiCall
import com.wherever.mobile.feature.business.domain.BUSINESS_ZONE
import com.wherever.mobile.feature.business.domain.BusinessCouponsRepository
import com.wherever.mobile.feature.business.domain.CapacityConfig
import com.wherever.mobile.feature.business.domain.Coupon
import com.wherever.mobile.feature.business.domain.CouponDayStats
import com.wherever.mobile.feature.business.domain.CouponRedemption
import com.wherever.mobile.feature.business.domain.CouponStats
import com.wherever.mobile.feature.business.domain.CouponStatus
import com.wherever.mobile.feature.business.domain.CouponType
import com.wherever.mobile.feature.business.domain.HourSlot
import com.wherever.mobile.feature.business.domain.NewCoupon
import com.wherever.mobile.feature.business.domain.RedemptionRejection
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import retrofit2.HttpException

/** Cupones que se piden de una vez (la API pagina; un negocio no suele pasar de este número). */
private const val COUPONS_LIMIT = 50

private const val HTTP_CONFLICT = 409

/** La ocupación por hora se mide para una persona: `lugares_libres` del turno. */
private const val ONE_PERSON = 1

private val HOUR = DateTimeFormatter.ofPattern("HH:mm")

/**
 * Cupones y cupo contra la API real (specs/nv-37). La configuración de reservas se guarda en memoria tal cual
 * llegó para devolver en el `PUT` los campos que 55_NegHoras no edita (anticipo, políticas…).
 */
class BusinessCouponsRepositoryImpl @Inject constructor(private val api: BusinessCouponsApi) :
    BusinessCouponsRepository {
    private val configs = ConcurrentHashMap<String, JsonObject>()

    override suspend fun coupons(businessId: String): Result<List<Coupon>> =
        safeApiCall { api.coupons(businessId, COUPONS_LIMIT).items.map { it.toDomain() } }

    override suspend fun create(businessId: String, coupon: NewCoupon): Result<Coupon> = safeApiCall {
        val hours = if (coupon.hoursFrom != null && coupon.hoursTo != null) {
            CouponHoursDto(coupon.hoursFrom.format(HOUR), coupon.hoursTo.format(HOUR))
        } else {
            null
        }
        api.create(
            businessId,
            NewCouponDto(
                title = coupon.title.trim(),
                type = coupon.type.apiValue,
                value = coupon.value.takeIf { coupon.type.hasValue },
                conditions = coupon.conditions?.trim()?.takeIf { it.isNotEmpty() },
                start = coupon.start.toString(),
                end = coupon.end.toString(),
                days = coupon.days.takeIf { it.isNotEmpty() }?.sorted(),
                hours = hours,
                usageLimit = coupon.usageLimit
            )
        ).toDomain()
    }

    override suspend fun setActive(businessId: String, coupon: Coupon, active: Boolean): Result<Coupon> = safeApiCall {
        val status = if (active) CouponStatus.ACTIVE else CouponStatus.PAUSED
        api.setStatus(businessId, coupon.id, "\"${coupon.version}\"", CouponStatusDto(status.apiValue)).toDomain()
    }

    override suspend fun redeem(businessId: String, code: String): Result<CouponRedemption> = safeApiCall {
        val response = api.validate(businessId, ValidateCouponDto(code.trim().uppercase()))
        val body = when {
            response.isSuccessful -> response.body()
            // El rojo es un 409 con `{valido: false, motivo}`, no el error estándar.
            response.code() == HTTP_CONFLICT -> response.errorBody()?.string()?.let {
                runCatching { ApiJson.decodeFromString<CouponValidationDto>(it) }.getOrNull()
            }
            else -> null
        } ?: throw HttpException(response)
        if (body.valid) {
            CouponRedemption.Accepted(body.coupon?.toDomain(), body.repeated)
        } else {
            CouponRedemption.Rejected(RedemptionRejection.from(body.reason))
        }
    }

    override suspend fun stats(businessId: String, couponId: String): Result<CouponStats> = safeApiCall {
        val stats = api.stats(businessId, couponId)
        CouponStats(
            days = stats.days.mapNotNull { day ->
                runCatching { LocalDate.parse(day.day) }.getOrNull()?.let {
                    CouponDayStats(it, day.views, day.saves, day.redemptions)
                }
            },
            views = stats.totals.views,
            saves = stats.totals.saves,
            redemptions = stats.totals.redemptions
        )
    }

    override suspend fun delete(businessId: String, coupon: Coupon): Result<Unit> = safeApiCall {
        val response = api.delete(businessId, coupon.id, "\"${coupon.version}\"")
        if (!response.isSuccessful) throw HttpException(response)
    }

    override suspend fun suggestTitle(
        businessId: String,
        type: CouponType,
        value: Long?,
        description: String?
    ): Result<String> = safeApiCall {
        api.suggestTitle(
            businessId,
            TitleRequestDto(
                type.apiValue,
                value,
                description?.takeIf {
                    it.isNotBlank()
                }
            )
        ).title
    }

    override suspend fun capacity(businessId: String): Result<CapacityConfig> {
        val result = safeApiCall { api.mine().items.firstOrNull { it.id == businessId } }
        val business = (result as? Result.Success)?.data
        val config = business?.reservationsConfig
        return when {
            result is Result.Failure -> result
            business == null -> Result.Failure(AppError.NotFound())
            config == null -> {
                // Recién aprobado: sin `reservas_config`. 55_NegHoras hace la primera configuración (nv-61).
                configs.remove(businessId)
                Result.Success(CapacityConfig(0, 0, business.version, configured = false))
            }
            else -> {
                configs[businessId] = config
                Result.Success(config.toCapacity(business.version))
            }
        }
    }

    override suspend fun saveCapacity(businessId: String, config: CapacityConfig): Result<CapacityConfig> =
        safeApiCall {
            val base = configs[businessId] ?: JsonObject(emptyMap())
            // El PUT pide la configuración completa. Lo que aún no existe (primera vez) va con FIRST_CONFIG:
            // reservas activas (D-61a) y política y confirmación neutras (D-61b). Lo guardado se conserva.
            // Cupo, turno y anticipo (nv-66) son de 55_NegHoras: van siempre como están en pantalla.
            val body = JsonObject(
                FIRST_CONFIG + base + mapOf(
                    "capacidad_por_horario" to JsonPrimitive(config.capacity),
                    "duracion_turno_min" to JsonPrimitive(config.turnMinutes),
                    "anticipo" to depositJson(config.depositPerPerson)
                )
            )
            val saved = api.saveConfig(businessId, "\"${config.version}\"", body)
            val newConfig = saved.reservationsConfig ?: body
            configs[businessId] = newConfig
            newConfig.toCapacity(saved.version)
        }

    override suspend fun availability(businessId: String, date: LocalDate): Result<List<HourSlot>> = safeApiCall {
        api.availability(businessId, date.toString(), ONE_PERSON).slots.map {
            HourSlot(slotHour(it.hour), it.available, it.free)
        }
    }
}

/**
 * Campos obligatorios de `PUT reservas-config` que un negocio recién aprobado aún no tiene
 * (`ReservasConfigRequest` del backend). Solo llenan lo que falta: lo ya guardado manda (specs/nv-61).
 */
/**
 * `disponibilidad` manda cada turno como instante UTC (`2026-12-02T00:00:00Z`); 55_NegHoras lo muestra como
 * `HH:mm` en la hora de la Ciudad de México, como el resto del modo negocio (specs/nv-67, D-67b).
 * Lo que no sea un instante se deja como llega.
 */
internal fun slotHour(value: String): String = try {
    OffsetDateTime.parse(value).atZoneSameInstant(BUSINESS_ZONE).format(HOUR)
} catch (_: DateTimeParseException) {
    value
}

private val FIRST_CONFIG: Map<String, JsonElement> = mapOf(
    "acepta_reservas" to JsonPrimitive(true),
    "politica_cancelacion" to JsonPrimitive("flexible"),
    "confirmacion" to JsonPrimitive("automatica"),
    "permite_cambios" to JsonPrimitive(true)
)

private const val DEPOSIT_PER_PERSON = "por_persona"

/** La API guarda el anticipo fijo y por persona en pesos (`CalcularAnticipo` multiplica por 100). */
private const val CENTS_PER_PESO = 100L

/**
 * 55_NegHoras solo pide anticipo por persona (specs/nv-66, D-66b); sin anticipo va fijo en 0.
 * La app lo maneja en centavos y `valor` va en pesos (D-66c).
 */
private fun depositJson(cents: Long): JsonObject = if (cents > 0) {
    JsonObject(mapOf("tipo" to JsonPrimitive(DEPOSIT_PER_PERSON), "valor" to JsonPrimitive(cents / CENTS_PER_PESO)))
} else {
    JsonObject(mapOf("tipo" to JsonPrimitive("fijo"), "valor" to JsonPrimitive(0)))
}

private fun JsonObject.toCapacity(version: Long): CapacityConfig {
    val deposit = this["anticipo"] as? JsonObject
    val perPerson = deposit?.get("tipo")?.jsonPrimitive?.contentOrNull == DEPOSIT_PER_PERSON
    val pesos = if (perPerson) deposit?.get("valor")?.jsonPrimitive?.longOrNull ?: 0 else 0
    return CapacityConfig(
        capacity = this["capacidad_por_horario"]?.jsonPrimitive?.intOrNull ?: 0,
        turnMinutes = this["duracion_turno_min"]?.jsonPrimitive?.intOrNull ?: 0,
        version = version,
        depositPerPerson = pesos * CENTS_PER_PESO
    )
}

private fun CouponDto.toDomain() = Coupon(
    id = id,
    title = title,
    type = CouponType.from(type),
    value = value,
    conditions = conditions?.takeIf { it.isNotBlank() },
    validUntil = validUntil,
    status = CouponStatus.from(status),
    usageLimit = usageLimit,
    uses = uses,
    version = version
)
