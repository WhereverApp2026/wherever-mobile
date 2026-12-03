package com.wherever.mobile.core.notifications

/**
 * A dónde lleva tocar un push. El título y el texto del push son genéricos a propósito;
 * el destino sale solo de `data.tipo` y de los ids (specs/nv-46 §3).
 */
sealed interface PushDestination {
    data class FriendRequest(val userId: String) : PushDestination

    data class FriendAccepted(val userId: String) : PushDestination

    data class PlanInvitation(val groupId: String?, val planId: String?) : PushDestination

    data class VoteOpened(val groupId: String?, val voteId: String) : PushDestination

    data class VoteClosed(val groupId: String?, val voteId: String) : PushDestination

    data class GroupChat(val groupId: String) : PushDestination

    data class Reservation(val reservationId: String) : PushDestination

    data class Moment(val momentId: String) : PushDestination

    data class Plan(val planId: String) : PushDestination

    /** El push solo trae `conversacion_id` y el chat se abre por persona: lleva a la lista de mensajes. */
    data object DirectMessages : PushDestination

    data object PendingReviews : PushDestination

    data object MyReviews : PushDestination

    data object Coupons : PushDestination

    /** Tipo desconocido o ids que faltan: abre la lista de avisos (nv-18 §2, "destino inválido"). */
    data object Notifications : PushDestination

    companion object {
        const val KEY_TYPE = "tipo"
        const val KEY_USER_ID = "usuario_id"
        const val KEY_GROUP_ID = "grupo_id"
        const val KEY_PLAN_ID = "plan_id"
        const val KEY_VOTE_ID = "votacion_id"
        const val KEY_RESERVATION_ID = "reserva_id"
        const val KEY_MOMENT_ID = "momento_id"

        /** Claves que se copian del push al `Intent` que abre la app. */
        val KEYS = listOf(
            KEY_TYPE,
            KEY_USER_ID,
            KEY_GROUP_ID,
            KEY_PLAN_ID,
            KEY_VOTE_ID,
            KEY_RESERVATION_ID,
            KEY_MOMENT_ID
        )

        private const val MAX_ID_LENGTH = 64
        private val ID_PATTERN = Regex("^[A-Za-z0-9_-]+$")

        /**
         * `null` si no hay `tipo` (la app se abrió normal). Los ids se validan porque cualquier app
         * puede abrir la actividad launcher con extras: un id raro se descarta y se va a [Notifications].
         */
        fun from(data: Map<String, String?>): PushDestination? {
            val type = data[KEY_TYPE]?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val ids = PushIds(data)
            return socialFor(type, ids) ?: activityFor(type, ids) ?: Notifications
        }

        private fun socialFor(type: String, ids: PushIds): PushDestination? = when (type) {
            "solicitud_amistad" -> ids.user?.let { FriendRequest(it) }
            "amistad_aceptada" -> ids.user?.let { FriendAccepted(it) }
            "invitacion_plan" -> planInvitation(ids)
            "votacion_abierta" -> ids.vote?.let { VoteOpened(ids.group, it) }
            "votacion_cerrada" -> ids.vote?.let { VoteClosed(ids.group, it) }
            "mensaje_directo" -> DirectMessages
            "mensaje_grupo" -> ids.group?.let { GroupChat(it) }
            else -> null
        }

        /** Tipos de momentos, reseñas, reservas, cupones y planes (backend nv-63, nv-73, nv-83 y nv-86). */
        @Suppress("CyclomaticComplexMethod") // Una rama por tipo de aviso, sin lógica.
        private fun activityFor(type: String, ids: PushIds): PushDestination? = when (type) {
            "me_gusta", "comentario" -> ids.moment?.let { Moment(it) } ?: ids.plan?.let { Plan(it) }
            "etiqueta_momento", "momento_agradecido", "momento_destacado" -> ids.moment?.let { Moment(it) }
            "reserva_mensaje", "reserva_recordatorio" -> ids.reservation?.let { Reservation(it) }
            "hora_de_salir" -> ids.plan?.let { Plan(it) }
            "resena_pendiente" -> PendingReviews
            "resena_util" -> MyReviews
            "cupon_por_vencer" -> Coupons
            else -> null
        }

        /** Basta con uno de los dos ids para saber qué plan abrir. */
        private fun planInvitation(ids: PushIds): PushDestination? =
            PlanInvitation(ids.group, ids.plan).takeIf { ids.group != null || ids.plan != null }

        /** Ids ya validados; uno vacío, largo o con caracteres raros queda en `null`. */
        private class PushIds(data: Map<String, String?>) {
            val user = valid(data[KEY_USER_ID])
            val group = valid(data[KEY_GROUP_ID])
            val plan = valid(data[KEY_PLAN_ID])
            val vote = valid(data[KEY_VOTE_ID])
            val reservation = valid(data[KEY_RESERVATION_ID])
            val moment = valid(data[KEY_MOMENT_ID])

            private fun valid(raw: String?): String? {
                val id = raw?.trim() ?: return null
                return id.takeIf { it.length <= MAX_ID_LENGTH && ID_PATTERN.matches(it) }
            }
        }
    }
}
