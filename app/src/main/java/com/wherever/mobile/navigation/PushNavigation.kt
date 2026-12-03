package com.wherever.mobile.navigation

import com.wherever.mobile.core.notifications.PushDestination

/** Ruta de cada push y de cada aviso de la lista (specs/nv-46 §3 y nv-52); sin los ids que pide, abre Avisos. */
@Suppress("CyclomaticComplexMethod") // Una rama por tipo de aviso, sin lógica.
fun PushDestination.route(): Any = when (this) {
    is PushDestination.FriendRequest -> PersonRoute(userId)
    is PushDestination.FriendAccepted -> PersonRoute(userId)
    is PushDestination.PlanInvitation -> MyGroupsRoute // Ahí se acepta o rechaza; antes de aceptar no soy integrante
    is PushDestination.VoteOpened -> groupId?.let { VoteRoute(it) } ?: NotificationsRoute
    is PushDestination.VoteClosed -> groupId?.let { VoteRoute(it) } ?: NotificationsRoute
    is PushDestination.GroupChat -> GroupChatRoute(groupId)
    is PushDestination.Reservation -> ReservationRoute(reservationId)
    is PushDestination.Moment -> MomentRoute(momentId)
    is PushDestination.Plan -> PlanRoute(planId)
    PushDestination.DirectMessages -> MessagesRoute
    PushDestination.PendingReviews -> PendingReviewsRoute
    PushDestination.MyReviews -> MyReviewsRoute
    PushDestination.Coupons -> CouponsRoute
    PushDestination.Notifications -> NotificationsRoute
}
