package com.wherever.mobile.feature.groups.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface GroupMessageDao {
    @Query("SELECT * FROM group_message WHERE groupId = :groupId ORDER BY sentAt DESC, id DESC")
    fun observe(groupId: String): Flow<List<GroupMessageEntity>>

    /** El último que ya está en el servidor: el `despues_de` para pedir lo nuevo. */
    @Query(
        "SELECT * FROM group_message WHERE groupId = :groupId AND status = 'SENT' " +
            "ORDER BY sentAt DESC, id DESC LIMIT 1"
    )
    suspend fun lastSent(groupId: String): GroupMessageEntity?

    @Query("SELECT * FROM group_message WHERE groupId = :groupId AND clientId = :clientId LIMIT 1")
    suspend fun byClientId(groupId: String, clientId: String): GroupMessageEntity?

    /** 118 (nv-87): el mensaje borrado se queda en la lista sin su texto. */
    @Query("UPDATE group_message SET text = '', deleted = 1 WHERE id = :id")
    suspend fun markDeleted(id: String)

    @Upsert
    suspend fun upsert(messages: List<GroupMessageEntity>)

    @Query("DELETE FROM group_message WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM group_message WHERE groupId = :groupId AND status = 'SENT'")
    suspend fun clearSent(groupId: String)

    /**
     * La primera página reemplaza lo ya enviado (specs/nv-97): un autor que borró su cuenta llega como
     * «Usuario de Wherever» sin `id`, y su nombre y foto viejos no deben quedar en páginas guardadas.
     * Los pendientes y fallidos se quedan; lo anterior se vuelve a pedir con el cursor al subir.
     */
    @Transaction
    suspend fun replaceSent(groupId: String, messages: List<GroupMessageEntity>) {
        clearSent(groupId)
        upsert(messages)
    }

    @Query("DELETE FROM group_message WHERE groupId = :groupId")
    suspend fun clearGroup(groupId: String)

    @Query("DELETE FROM group_message")
    suspend fun clear()
}
