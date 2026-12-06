package com.wherever.mobile.feature.offline.data

import com.wherever.mobile.core.common.AppError
import com.wherever.mobile.core.common.Result
import com.wherever.mobile.core.common.SessionCleaner
import com.wherever.mobile.core.common.map
import com.wherever.mobile.core.network.ApiJson
import com.wherever.mobile.core.network.safeApiCall
import com.wherever.mobile.feature.offline.domain.OfflineAction
import com.wherever.mobile.feature.offline.domain.OfflineActionStatus
import com.wherever.mobile.feature.offline.domain.OfflineActionType
import com.wherever.mobile.feature.offline.domain.OfflineRepository
import com.wherever.mobile.feature.offline.domain.PLAN_ZONE
import com.wherever.mobile.feature.offline.domain.SavedPlan
import com.wherever.mobile.feature.offline.domain.SavedReservation
import com.wherever.mobile.feature.offline.domain.SyncScheduler
import com.wherever.mobile.feature.plans.data.PlaceInfo
import com.wherever.mobile.feature.plans.data.PlanDto
import com.wherever.mobile.feature.plans.data.toPlan
import com.wherever.mobile.feature.plans.domain.Plan
import com.wherever.mobile.feature.reservations.domain.CancellationPolicy
import com.wherever.mobile.feature.reservations.domain.Reservation
import com.wherever.mobile.feature.reservations.domain.ReservationStatus
import java.time.Clock
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import retrofit2.HttpException

/**
 * Paquete del plan, cola y sincronización (specs/nv-81). Todo vive en la base cifrada; los códigos de
 * reserva solo están en el JSON guardado y nunca pasan por el registro (la cadena de red no registra cuerpos).
 */
@Suppress("TooManyFunctions") // Paquete, lectura sin red, cola y las dos mitades de la sincronización.
class OfflineRepositoryImpl @Inject constructor(
    private val api: OfflineApi,
    private val dao: OfflineDao,
    private val clock: Clock,
    private val scheduler: SyncScheduler
) : OfflineRepository {

    override suspend fun savePackage(planId: String): Result<Unit> = safeApiCall {
        val stored = dao.packageFor(planId)
        val response = api.offlinePackage(planId, stored?.etag)
        when {
            response.code() == HTTP_NOT_MODIFIED && stored != null ->
                dao.upsertPackage(stored.copy(savedAt = clock.millis()))
            response.isSuccessful -> {
                val body = response.body() ?: throw HttpException(response)
                dao.upsertPackage(body.toEntity(response.headers()[ETAG]))
            }
            else -> throw HttpException(response)
        }
    }

    override suspend fun savedPlan(planId: String): SavedPlan? {
        val entity = dao.packageFor(planId) ?: return null
        val stored = decode(entity) ?: return null
        return SavedPlan(stored.toPlan(), Instant.ofEpochMilli(entity.savedAt))
    }

    override suspend fun savedReservation(reservationId: String): SavedReservation? {
        dao.packages().forEach { entity ->
            val stored = decode(entity) ?: return@forEach
            val found = stored.reservations.firstOrNull { it.id == reservationId } ?: return@forEach
            val place = stored.places.firstOrNull { it.id == found.placeId }?.name?.takeIf { it.isNotBlank() }
            return SavedReservation(found.toReservation(), place, Instant.ofEpochMilli(entity.savedAt))
        }
        return null
    }

    override suspend fun rename(plan: Plan, name: String): Plan {
        enqueue(OfflineActionType.RENAME, plan, data = buildJsonObject { put("nombre", JsonPrimitive(name)) })
        updateStored(plan.id) { it.copy(name = name) }
        return plan.copy(name = name)
    }

    override suspend fun removeStop(plan: Plan, stopId: String): Plan {
        enqueue(OfflineActionType.REMOVE_STOP, plan, stopId = stopId)
        // Sin red no hay recálculo: se quitan la parada y sus traslados; el servidor manda lo demás al sincronizar.
        updateStored(plan.id) { dto ->
            dto.copy(
                stops = dto.stops.filterNot { it.id == stopId },
                transfers = dto.transfers.filterNot { it.from == stopId || it.to == stopId }
            )
        }
        return plan.copy(
            stops = plan.stops.filterNot { it.id == stopId },
            transfers = plan.transfers.filterNot { it.fromStopId == stopId || it.toStopId == stopId }
        )
    }

    override fun observeActions(planId: String): Flow<List<OfflineAction>> =
        dao.observeActions(planId).map { actions -> actions.mapNotNull { it.toAction() } }

    override suspend fun dismiss(clientId: String) = dao.deleteAction(clientId)

    override suspend fun sync(): Result<Unit> {
        dao.deleteBefore(clock.instant().atZone(PLAN_ZONE).toLocalDate().toString())
        val pushed = pushPending()
        if (pushed is Result.Failure) return pushed
        return pullChanges()
    }

    override fun scheduleSync() = scheduler.schedule()

    /**
     * Una acción por plan en cada lote: la siguiente del mismo plan sale con la versión que devolvió la
     * anterior (D-81d). Con conflicto, las que siguen de ese plan también quedan en conflicto.
     */
    private suspend fun pushPending(): Result<Unit> {
        var outcome: Result<Unit> = Result.Success(Unit)
        var rounds = 0
        while (rounds < MAX_ROUNDS && outcome is Result.Success) {
            rounds++
            val round = dao.pending().distinctBy { it.planId }.take(MAX_BATCH)
            if (round.isEmpty()) break
            outcome = safeApiCall { api.sendPending(PendingRequestDto(round.map { it.toDto() })) }.map { response ->
                response.results.forEach { result ->
                    round.firstOrNull { it.clientId == result.clientId }?.let { apply(it, result) }
                }
            }
        }
        return outcome
    }

    private suspend fun apply(action: PendingActionEntity, result: PendingResultDto) {
        when (result.result) {
            APPLIED, DUPLICATE -> {
                dao.deleteAction(action.clientId)
                result.plan?.let { plan ->
                    dao.updateVersion(plan.id, plan.version)
                    replaceStoredPlan(plan)
                }
            }
            CONFLICT -> {
                dao.markAction(action.clientId, OfflineActionStatus.CONFLICT.name, null)
                action.planId?.let { planId ->
                    dao.pending().filter { it.planId == planId }.forEach {
                        dao.markAction(it.clientId, OfflineActionStatus.CONFLICT.name, null)
                    }
                }
                result.plan?.let { replaceStoredPlan(it) }
            }
            else -> dao.markAction(action.clientId, OfflineActionStatus.REJECTED.name, result.error?.message)
        }
    }

    /** Con 410 (cursor de más de 30 días) o 422 (cursor inválido) se vuelve a la descarga completa. */
    private suspend fun pullChanges(): Result<Unit> {
        if (dao.packages().isEmpty()) return Result.Success(Unit)
        var cursor = dao.cursor()
        var outcome: Result<Unit>? = null
        var pages = 0
        while (outcome == null && pages < MAX_PAGES) {
            pages++
            when (val page = safeApiCall { api.changes(cursor, CHANGES_LIMIT) }) {
                is Result.Failure -> {
                    val stale = page.error is AppError.Gone || page.error is AppError.Validation
                    if (stale && cursor != null) cursor = null else outcome = page
                }
                is Result.Success -> {
                    page.data.plans.forEach { replaceStoredPlan(it) }
                    page.data.deleted.filter { it.type == DELETED_PLAN }.forEach { dao.deletePackage(it.id) }
                    cursor = page.data.next ?: cursor
                    dao.saveState(SyncStateEntity(cursor = cursor))
                    if (!page.data.hasMore) outcome = Result.Success(Unit)
                }
            }
        }
        return outcome ?: Result.Success(Unit)
    }

    private suspend fun enqueue(type: OfflineActionType, plan: Plan, stopId: String? = null, data: JsonObject? = null) {
        dao.insertAction(
            PendingActionEntity(
                clientId = UUID.randomUUID().toString(),
                type = type.apiName,
                planId = plan.id,
                stopId = stopId,
                version = plan.version,
                data = data?.toString(),
                // Siempre creciente: dos acciones en el mismo milisegundo salen en el orden en que se hicieron.
                createdAt = maxOf(clock.millis(), (dao.lastCreatedAt() ?: 0L) + 1),
                status = OfflineActionStatus.PENDING.name,
                message = null
            )
        )
        scheduler.schedule()
    }

    private suspend fun replaceStoredPlan(plan: PlanDto) = updateStored(plan.id) { plan }

    private suspend fun updateStored(planId: String, change: (PlanDto) -> PlanDto) {
        val entity = dao.packageFor(planId) ?: return
        val stored = decode(entity) ?: return
        val plan = change(stored.plan)
        dao.upsertPackage(
            entity.copy(
                planDate = plan.date.take(DATE_LENGTH),
                json = ApiJson.encodeToString(OfflinePackageDto.serializer(), stored.copy(plan = plan)),
                savedAt = clock.millis()
            )
        )
    }

    private fun OfflinePackageDto.toEntity(etag: String?) = OfflinePackageEntity(
        planId = plan.id,
        planDate = plan.date.take(DATE_LENGTH),
        json = ApiJson.encodeToString(OfflinePackageDto.serializer(), this),
        etag = etag,
        savedAt = clock.millis()
    )

    private companion object {
        const val HTTP_NOT_MODIFIED = 304
        const val ETAG = "ETag"
        const val MAX_ROUNDS = 10
        const val MAX_BATCH = 100
        const val MAX_PAGES = 20
        const val CHANGES_LIMIT = 100
        const val APPLIED = "aplicada"
        const val DUPLICATE = "duplicada"
        const val CONFLICT = "conflicto"
        const val DELETED_PLAN = "plan"
    }
}

private const val DATE_LENGTH = 10

/** Un paquete ilegible (versión vieja de la app) se trata como si no hubiera paquete. */
private fun decode(entity: OfflinePackageEntity): OfflinePackageDto? =
    runCatching { ApiJson.decodeFromString(OfflinePackageDto.serializer(), entity.json) }.getOrNull()

private fun OfflinePackageDto.toPlan(): Plan {
    val byId = places.associateBy { it.id }
    return plan.toPlan { placeId ->
        val place = byId[placeId] ?: return@toPlan PlaceInfo("", "")
        PlaceInfo(
            name = place.name,
            category = place.category,
            photoUrl = place.photos.orEmpty().minByOrNull { it.order }?.url?.takeIf { it.isNotBlank() },
            priceLevel = place.priceLevel,
            looked = true
        )
    }
}

/** Sin red la reserva solo se consulta: sin cambiar, cancelar ni anticipo (D-81b). */
private fun PackageReservationDto.toReservation() = Reservation(
    id = id,
    code = code,
    placeId = placeId,
    dateTime = dateTime,
    people = people,
    note = null,
    status = ReservationStatus.from(status),
    holdExpiresAt = null,
    depositCents = 0,
    policy = CancellationPolicy(type = "", hoursLimit = 0, percentBefore = 0, percentAfter = 0),
    refundCents = 0,
    canChange = false,
    canCancel = false,
    version = 0
)

private fun PendingActionEntity.toDto() = PendingActionDto(
    clientId = clientId,
    type = type,
    planId = planId,
    stopId = stopId,
    version = version,
    data = data?.let { runCatching { ApiJson.parseToJsonElement(it).jsonObject }.getOrNull() }
)

private fun PendingActionEntity.toAction(): OfflineAction? {
    val type = OfflineActionType.from(type) ?: return null
    val status = OfflineActionStatus.entries.firstOrNull { it.name == status } ?: return null
    return OfflineAction(clientId, type, status, message)
}

/** Datos del paquete y la cola: se borran al cerrar sesión o eliminar la cuenta. */
class OfflineCleaner @Inject constructor(private val dao: OfflineDao) : SessionCleaner {
    override suspend fun clear() = dao.clear()
}
