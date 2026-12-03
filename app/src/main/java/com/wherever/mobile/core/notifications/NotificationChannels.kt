package com.wherever.mobile.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.wherever.mobile.R

/**
 * Un solo canal por ahora; el id coincide con `default_notification_channel_id` del manifiesto.
 * Importancia alta para que el push aparezca sobre otras apps. Android no deja subir la de un canal que ya
 * existe, por eso el id es nuevo y el anterior (`general`, importancia media) se borra.
 */
object NotificationChannels {
    const val GENERAL = "alertas"
    private const val OLD_GENERAL = "general"

    fun create(context: Context) {
        val channel = NotificationChannel(
            GENERAL,
            context.getString(R.string.notifications_channel_general),
            NotificationManager.IMPORTANCE_HIGH
        ).apply { description = context.getString(R.string.notifications_channel_general_description) }
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.deleteNotificationChannel(OLD_GENERAL)
        manager.createNotificationChannel(channel)
    }
}
