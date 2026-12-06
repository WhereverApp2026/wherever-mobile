package com.wherever.mobile.feature.offline.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
@Suppress("TooManyFunctions") // Paquetes, cola y cursor viven juntos: se borran juntos al cerrar sesión.
interface OfflineDao {
    @Query("SELECT * FROM offline_package WHERE planId = :planId")
    suspend fun packageFor(planId: String): OfflinePackageEntity?

    @Query("SELECT * FROM offline_package ORDER BY planDate")
    suspend fun packages(): List<OfflinePackageEntity>

    @Upsert
    suspend fun upsertPackage(entity: OfflinePackageEntity)

    @Query("DELETE FROM offline_package WHERE planId = :planId")
    suspend fun deletePackage(planId: String)

    /** Los paquetes de días que ya pasaron no se vuelven a abrir sin red. */
    @Query("DELETE FROM offline_package WHERE planDate < :today")
    suspend fun deleteBefore(today: String)

    @Query("SELECT * FROM pending_action WHERE status = 'PENDING' ORDER BY createdAt, clientId")
    suspend fun pending(): List<PendingActionEntity>

    @Query("SELECT * FROM pending_action WHERE planId = :planId ORDER BY createdAt, clientId")
    fun observeActions(planId: String): Flow<List<PendingActionEntity>>

    @Query("SELECT MAX(createdAt) FROM pending_action")
    suspend fun lastCreatedAt(): Long?

    @Insert
    suspend fun insertAction(action: PendingActionEntity)

    @Query("DELETE FROM pending_action WHERE clientId = :clientId")
    suspend fun deleteAction(clientId: String)

    @Query("UPDATE pending_action SET status = :status, message = :message WHERE clientId = :clientId")
    suspend fun markAction(clientId: String, status: String, message: String?)

    /** Tras aplicar una acción, las que siguen del mismo plan van con la versión nueva. */
    @Query("UPDATE pending_action SET version = :version WHERE planId = :planId AND status = 'PENDING'")
    suspend fun updateVersion(planId: String, version: Int)

    @Query("SELECT cursor FROM sync_state WHERE id = 1")
    suspend fun cursor(): String?

    @Upsert
    suspend fun saveState(state: SyncStateEntity)

    @Query("DELETE FROM offline_package")
    suspend fun clearPackages()

    @Query("DELETE FROM pending_action")
    suspend fun clearActions()

    @Query("DELETE FROM sync_state")
    suspend fun clearState()

    @Transaction
    suspend fun clear() {
        clearPackages()
        clearActions()
        clearState()
    }
}
