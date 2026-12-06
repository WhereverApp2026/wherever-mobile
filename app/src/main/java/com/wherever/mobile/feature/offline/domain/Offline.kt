package com.wherever.mobile.feature.offline.domain

import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.plans.domain.Plan
import com.wherever.mobile.feature.reservations.domain.Reservation
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow

/** La ventana del paquete la cuenta el backend en hora de México: hoy o mañana (D-81a). */
val PLAN_ZONE: ZoneId = ZoneId.of("America/Mexico_City")

private const val DATE_LENGTH = 10

/** ¿El plan es de hoy o de mañana? Solo esos tienen paquete; los demás darían 422 `fuera_de_ventana`. */
fun inPackageWindow(date: String, clock: Clock): Boolean {
    val today = clock.instant().atZone(PLAN_ZONE).toLocalDate()
    val day = runCatching { LocalDate.parse(date.take(DATE_LENGTH)) }.getOrNull() ?: return false
    return day == today || day == today.plusDays(1)
}

/** El plan tal como quedó guardado en el teléfono y cuándo se guardó (89_SinConexion). */
data class SavedPlan(val plan: Plan, val savedAt: Instant)

/** Una reserva del paquete: sin red solo se consulta (26_DetReserva). */
data class SavedReservation(val reservation: Reservation, val placeName: String?, val savedAt: Instant)

/** Lo que se puede hacer sin red en 39_Plan (D-81c). */
enum class OfflineActionType(val apiName: String) {
    RENAME("plan.editar"),
    REMOVE_STOP("parada.quitar");

    companion object {
        fun from(apiName: String): OfflineActionType? = entries.firstOrNull { it.apiName == apiName }
    }
}

enum class OfflineActionStatus { PENDING, CONFLICT, REJECTED }

/** Una acción hecha sin red: espera su envío o ya volvió con conflicto o rechazo. */
data class OfflineAction(
    val clientId: String,
    val type: OfflineActionType,
    val status: OfflineActionStatus,
    val message: String? = null
)

/** Paquete del plan, cola de acciones y sincronización (specs/nv-81). */
interface OfflineRepository {
    /** Baja (o confirma con ETag) el paquete del plan de hoy o mañana. */
    suspend fun savePackage(planId: String): Result<Unit>

    suspend fun savedPlan(planId: String): SavedPlan?

    suspend fun savedReservation(reservationId: String): SavedReservation?

    /** Encola el cambio de nombre y lo aplica a lo guardado. */
    suspend fun rename(plan: Plan, name: String): Plan

    /** Encola quitar la parada y la quita de lo guardado. */
    suspend fun removeStop(plan: Plan, stopId: String): Plan

    fun observeActions(planId: String): Flow<List<OfflineAction>>

    /** «Entendido» en el aviso de conflicto: la acción se descarta. */
    suspend fun dismiss(clientId: String)

    /** Manda la cola con `POST /sync/pendientes` y trae `GET /sync/cambios`. */
    suspend fun sync(): Result<Unit>

    /** Pide una sincronización para cuando haya red. */
    fun scheduleSync()
}

/** Quién corre la sincronización en segundo plano (WorkManager en la app, un contador en las pruebas). */
fun interface SyncScheduler {
    fun schedule()
}
