package com.wherever.mobile.feature.business.domain

import com.wherever.mobile.core.common.Result
import java.time.Instant
import java.time.LocalDate

/** Tope de lugares por hora de `PUT /negocios/{id}/cupo`. */
const val HOURLY_SEATS_MAX = 500

/** Afluencia de una hora (`poco`, `moderado` o `pico` de la curva de nv-66). */
enum class Crowd(val apiValue: String) { LOW("poco"), MODERATE("moderado"), PEAK("pico") }

/** Una hora del cupo: `lugares` es la entrada del dueño o la capacidad general. */
data class HourSeats(val hour: String, val seats: Int, val crowd: Crowd?)

/**
 * Cupo por hora de 55_NegHoras (`GET /negocios/{id}/cupo`, nv-73). [days] va de 0 (domingo) a 6 con solo las horas
 * en que abre; [general] es `capacidad_por_horario`.
 */
data class HourlyCapacity(val days: Map<Int, List<HourSeats>>, val general: Int, val version: Long)

/** Una hora que se aparta de la capacidad general; `seats = 0` cierra esa hora para reservas. */
data class SeatsOverride(val day: Int, val hour: String, val seats: Int)

/** Estado de un cobro (`estado` de `GET /negocios/{id}/cobros`). */
enum class ChargeStatus(val apiValue: String) {
    PENDING("requiere_pago"),
    PROCESSING("procesando"),
    PAID("aprobado"),
    DECLINED("rechazado"),
    PARTLY_REFUNDED("reembolsado_parcial"),
    REFUNDED("reembolsado");

    companion object {
        fun from(value: String): ChargeStatus? = entries.firstOrNull { it.apiValue == value }
    }
}

/** Un cobro de anticipo (57_NegCobros, nv-73). Montos en centavos; sin datos de quien pagó. */
data class Charge(
    val id: String,
    val reservationAt: Instant?,
    val chargedAt: Instant?,
    val deposit: Long,
    val refunds: Long,
    val fee: Long,
    val net: Long,
    val status: ChargeStatus?,
    /** «visa ••4242»: marca y últimos 4, si la API los trae. */
    val cardBrand: String? = null,
    val cardLast4: String? = null
)

/** Totales del rango: solo los pagos cobrados. */
data class ChargeTotals(val payments: Int, val deposit: Long, val refunds: Long, val fee: Long, val net: Long)

data class ChargePage(val items: List<Charge>, val nextCursor: String?, val totals: ChargeTotals?)

/** Filtros de la lista de cobros: fechas del cobro (incluidas) y estado. `null` = sin filtro. */
data class ChargeFilter(val from: LocalDate? = null, val to: LocalDate? = null, val status: ChargeStatus? = null)

/** Un documento del expediente (`GET /negocios/{id}/documentos`, solo metadatos). */
data class BusinessDocument(
    val type: String,
    val uploadedAt: Instant?,
    val state: String,
    /** Cuándo se borra (INE y comprobante tras la revisión). */
    val deleteAfter: Instant?
) {
    val current: Boolean get() = state == DOCUMENT_CURRENT

    private companion object {
        const val DOCUMENT_CURRENT = "vigente"
    }
}

/** Cupo por hora, cobros, documentos e insignia del Sello (specs/nv-73). Solo el dueño. */
interface BusinessOpsRepository {
    suspend fun hourlyCapacity(businessId: String): Result<HourlyCapacity>

    /** `PUT cupo` con `If-Match`: reemplaza la lista completa; versión vieja = `Conflict`. */
    suspend fun saveHourlyCapacity(
        businessId: String,
        version: Long,
        overrides: List<SeatsOverride>
    ): Result<HourlyCapacity>

    suspend fun charges(businessId: String, filter: ChargeFilter, cursor: String?): Result<ChargePage>

    suspend fun documents(businessId: String): Result<List<BusinessDocument>>

    /** Guarda la insignia en SVG en Descargas y devuelve el nombre del archivo. Sin Sello = `NotFound`. */
    suspend fun downloadSealBadge(businessId: String): Result<String>
}
