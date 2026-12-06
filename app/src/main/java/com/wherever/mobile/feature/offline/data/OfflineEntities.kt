package com.wherever.mobile.feature.offline.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Paquete sin conexión de un plan (specs/nv-81): el JSON del plan, sus lugares y sus reservas, en la base
 * cifrada con SQLCipher. `planDate` (AAAA-MM-DD) sirve para borrar los de días pasados.
 */
@Entity(tableName = "offline_package")
data class OfflinePackageEntity(
    @PrimaryKey val planId: String,
    val planDate: String,
    val json: String,
    val etag: String?,
    val savedAt: Long
)

/** Acción hecha sin red; `clientId` es el `id_cliente` que evita aplicarla dos veces. */
@Entity(tableName = "pending_action", indices = [Index("planId")])
data class PendingActionEntity(
    @PrimaryKey val clientId: String,
    val type: String,
    val planId: String?,
    val stopId: String?,
    val version: Int?,
    val data: String?,
    val createdAt: Long,
    val status: String,
    val message: String?
)

/** Una sola fila: el cursor `siguiente` de `GET /sync/cambios`. */
@Entity(tableName = "sync_state")
data class SyncStateEntity(@PrimaryKey val id: Int = SYNC_STATE_ID, val cursor: String?)

internal const val SYNC_STATE_ID = 1
