package com.wherever.mobile.testing

import com.wherever.mobile.core.common.Result
import com.wherever.mobile.feature.offline.data.OfflineDao
import com.wherever.mobile.feature.offline.data.OfflinePackageEntity
import com.wherever.mobile.feature.offline.data.PendingActionEntity
import com.wherever.mobile.feature.offline.data.SyncStateEntity
import com.wherever.mobile.feature.offline.domain.OfflineAction
import com.wherever.mobile.feature.offline.domain.OfflineActionStatus
import com.wherever.mobile.feature.offline.domain.OfflineActionType
import com.wherever.mobile.feature.offline.domain.OfflineRepository
import com.wherever.mobile.feature.offline.domain.SavedPlan
import com.wherever.mobile.feature.offline.domain.SavedReservation
import com.wherever.mobile.feature.plans.domain.Plan
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Las tres tablas de nv-81 en memoria, con el mismo orden que las consultas de Room. */
class FakeOfflineDao : OfflineDao {
    val packages = linkedMapOf<String, OfflinePackageEntity>()
    private val actions = MutableStateFlow<List<PendingActionEntity>>(emptyList())
    var state: SyncStateEntity? = null

    val allActions: List<PendingActionEntity> get() = actions.value

    override suspend fun packageFor(planId: String) = packages[planId]

    override suspend fun packages() = packages.values.sortedBy { it.planDate }

    override suspend fun upsertPackage(entity: OfflinePackageEntity) {
        packages[entity.planId] = entity
    }

    override suspend fun deletePackage(planId: String) {
        packages.remove(planId)
    }

    override suspend fun deleteBefore(today: String) {
        packages.values.removeAll { it.planDate < today }
    }

    override suspend fun pending() =
        actions.value.filter { it.status == "PENDING" }.sortedWith(compareBy({ it.createdAt }, { it.clientId }))

    override fun observeActions(planId: String): Flow<List<PendingActionEntity>> = actions.map { list ->
        list.filter { it.planId == planId }.sortedWith(compareBy({ it.createdAt }, { it.clientId }))
    }

    override suspend fun lastCreatedAt(): Long? = actions.value.maxOfOrNull { it.createdAt }

    override suspend fun insertAction(action: PendingActionEntity) {
        actions.value = actions.value + action
    }

    override suspend fun deleteAction(clientId: String) {
        actions.value = actions.value.filterNot { it.clientId == clientId }
    }

    override suspend fun markAction(clientId: String, status: String, message: String?) {
        actions.value =
            actions.value.map { if (it.clientId == clientId) it.copy(status = status, message = message) else it }
    }

    override suspend fun updateVersion(planId: String, version: Int) {
        actions.value = actions.value.map {
            if (it.planId == planId && it.status == "PENDING") it.copy(version = version) else it
        }
    }

    override suspend fun cursor(): String? = state?.cursor

    override suspend fun saveState(state: SyncStateEntity) {
        this.state = state
    }

    override suspend fun clearPackages() = packages.clear()

    override suspend fun clearActions() {
        actions.value = emptyList()
    }

    override suspend fun clearState() {
        state = null
    }
}

/** Repositorio sin conexión para los ViewModels: lo guardado y la cola, sin red. */
class FakeOfflineRepository : OfflineRepository {
    var saved: SavedPlan? = null
    var reservation: SavedReservation? = null
    val savedPackages = mutableListOf<String>()
    var syncs = 0
    val actions = MutableStateFlow<List<OfflineAction>>(emptyList())
    private var next = 0

    override suspend fun savePackage(planId: String): Result<Unit> {
        savedPackages += planId
        return Result.Success(Unit)
    }

    override suspend fun savedPlan(planId: String) = saved?.takeIf { it.plan.id == planId }

    override suspend fun savedReservation(reservationId: String) =
        reservation?.takeIf { it.reservation.id == reservationId }

    private fun queue(type: OfflineActionType) {
        actions.value = actions.value + OfflineAction("c${next++}", type, OfflineActionStatus.PENDING)
    }

    override suspend fun rename(plan: Plan, name: String): Plan {
        queue(OfflineActionType.RENAME)
        return plan.copy(name = name)
    }

    override suspend fun removeStop(plan: Plan, stopId: String): Plan {
        queue(OfflineActionType.REMOVE_STOP)
        return plan.copy(stops = plan.stops.filterNot { it.id == stopId })
    }

    override fun observeActions(planId: String): Flow<List<OfflineAction>> = actions

    override suspend fun dismiss(clientId: String) {
        actions.value = actions.value.filterNot { it.clientId == clientId }
    }

    override suspend fun sync(): Result<Unit> {
        syncs++
        return Result.Success(Unit)
    }

    override fun scheduleSync() {
        syncs++
    }
}
