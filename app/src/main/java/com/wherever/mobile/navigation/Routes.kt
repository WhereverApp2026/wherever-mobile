package com.wherever.mobile.navigation

import kotlinx.serialization.Serializable

// Rutas tipadas. Cada una tiene su fila en docs/routes.md (constitución §4).

@Serializable
data object WelcomeRoute

@Serializable
data object LoginRoute

@Serializable
data object RegisterRoute

@Serializable
data object RecoverRoute

/** 04_RevisaCorreo para verificar con código (nv-58). `email` lo lee CheckEmailViewModel de SavedStateHandle. */
@Serializable
data class CheckEmailRoute(val email: String = "", val onboarding: Boolean = false)

/** NuevaContrasena (nv-58): `email` lo lee NewPasswordViewModel; el código nunca va en la ruta. */
@Serializable
data class NewPasswordRoute(val email: String)

/** `fromSettings` lo lee TastesViewModel de SavedStateHandle por su nombre. */
@Serializable
data class TastesRoute(val fromSettings: Boolean = false)

@Serializable
data object PermissionsRoute

@Serializable
data object HomeRoute

@Serializable
data object ProfileRoute

@Serializable
data object BadgesRoute

@Serializable
data object EditProfileRoute

/** 82_EditarPerfil: nombre, usuario, bio, gustos y privacidad social (specs/nv-14). */
@Serializable
data object ProfileEditorRoute

@Serializable
data object SettingsRoute

@Serializable
data object SessionsRoute

@Serializable
data object PrivacyRoute

/** 121 «Avisos por canal y teléfono», desde 85_Ajustes (specs/nv-90). */
@Serializable
data object NotificationChannelsRoute

@Serializable
data object ChangePasswordRoute

@Serializable
data object ChangeEmailRoute

/** 86_Ayuda (specs/nv-33). */
@Serializable
data object HelpRoute

@Serializable
data object MyDataRoute

@Serializable
data object DeleteAccountRoute

/** `query` y `category` los lee ExploreViewModel de SavedStateHandle por su nombre. */
@Serializable
data class ExploreRoute(val query: String = "", val category: String = "", val seal: Boolean = false)

/** `id` y `origin` (busqueda, inicio, mapa, plan_ia o cupon) los lee PlaceDetailViewModel. */
@Serializable
data class PlaceRoute(val id: String, val origin: String = "")

/** 34_Sello: qué es el Sello de Excelencia y los negocios con Sello cerca (specs/nv-21). */
@Serializable
data object SealRoute

@Serializable
data object FavoritesRoute

/** 19_Buscar (nv-19). */
@Serializable
data class SearchRoute(val query: String = "")

/** 120 «Buscar por significado» (nv-89). `query` la lee SemanticSearchViewModel de SavedStateHandle. */
@Serializable
data class SemanticSearchRoute(val query: String = "")

/** `phrase` la lee CreatePlanViewModel de SavedStateHandle por su nombre. */
@Serializable
data class CreatePlanRoute(val phrase: String = "")

/** Llegada a una parada y 26_CheckinOk (specs/nv-30); ArrivalViewModel lee los campos por su nombre. */
@Serializable
data class ArrivalRoute(
    val placeId: String,
    val placeName: String = "",
    val planId: String = "",
    val nextName: String = "",
    val nextMinutes: Int = 0
)

/** CrearPlan: plan a mano (specs/nv-24). */
@Serializable
data object ManualPlanRoute

/** `id` lo lee PlanDetailViewModel. */
@Serializable
data class PlanRoute(val id: String)

/** 13_Mapa (`full = false`) y 14_MapaFull (`full = true`), specs/nv-30. PlanMapViewModel lee `id` y `full`. */
@Serializable
data class PlanMapRoute(val id: String, val full: Boolean = false)

/** 15_Llegar: ruta a la parada `stopId` del plan `id` (specs/nv-30, D-30k). PlanArriveViewModel lee ambos. */
@Serializable
data class PlanArriveRoute(val id: String, val stopId: String)

/**
 * 18_Navegando. PlanNavigateViewModel lee `id`, `stopId`, `mode` (`a_pie`, `auto`, `transporte_publico`) y `trip`
 * (todo el plan desde `stopId`, specs/nv-94).
 */
@Serializable
data class PlanNavigateRoute(val id: String, val stopId: String, val mode: String = "", val trip: Boolean = false)

/** «Tu recorrido»: iniciar el plan completo (specs/nv-94). PlanTripViewModel lee `id`. */
@Serializable
data class PlanTripRoute(val id: String)

/** Reservar todo el plan y su resumen (specs/nv-69). PlanBookingViewModel lee `id` y `book` (reservar al abrir). */
@Serializable
data class PlanBookingRoute(val id: String, val book: Boolean = false)

@Serializable
data object MyPlansRoute

@Serializable
data object NotificationsRoute

@Serializable
data object FriendsRoute

/**
 * `placeId`, `placeName` y `couponTitle` los lee ReserveViewModel de SavedStateHandle por su nombre. `couponTitle`
 * viene de 47_DetCupon (specs/nv-101).
 */
@Serializable
data class ReserveRoute(val placeId: String, val placeName: String = "", val couponTitle: String = "")

/** `id` lo lee ReservationViewModel. */
@Serializable
data class ReservationRoute(val id: String)

/** 35_Pasarela y 36_PagoError (nv-68). Solo el id: el `client_secret` nunca viaja en una ruta. */
@Serializable
data class PaymentRoute(val reservationId: String)

@Serializable
data object MyReservationsRoute

@Serializable
data object MyGroupsRoute

/** 45_GrupoChat; `id` lo lee GroupChatViewModel de SavedStateHandle por su nombre (specs/nv-25). */
@Serializable
data class GroupChatRoute(val id: String)

/** 32_ExpMapa: lugares en el mapa (specs/nv-21, D25 osmdroid). */
@Serializable
data object ExploreMapRoute

/** Visor de historias; StoryViewerViewModel lee `authorId` (backend nv-84, specs/nv-17). */
@Serializable
data class StoryRoute(val authorId: String)

/** 46_Grupo; GroupDetailViewModel lee `id` (specs/nv-25). */
@Serializable
data class GroupRoute(val id: String)

/** 119 «Administrar grupo», solo el organizador; GroupDetailViewModel lee `id` (specs/nv-88). */
@Serializable
data class GroupAdminRoute(val id: String)

/** 47_PuntoMedio del grupo; MeetingPointViewModel lee `id` (specs/nv-25). */
@Serializable
data class MeetingPointRoute(val id: String)

/** 48_Votar del grupo; VoteViewModel lee `id` (specs/nv-25). */
@Serializable
data class VoteRoute(val id: String)

/** «Proponer votación» del grupo, solo el organizador; CreateVoteViewModel lee `id` (specs/nv-76). */
@Serializable
data class CreateVoteRoute(val id: String)

/**
 * 43_CrearGrupo: con `groupId` invita a más amigos a ese grupo; sin `planId` («Nuevo grupo») primero se elige
 * el plan; `fromPlan` = «Invitar amigos» de 39_Plan, sin nombre de grupo (specs/nv-25, D-25g y D-25h).
 */
@Serializable
data class CreateGroupRoute(val planId: String, val groupId: String = "", val fromPlan: Boolean = false)

/** InvitarPlan a uno de mis planes; con `conversationId` el plan queda compartido en ChatAmigo (specs/nv-25). */
@Serializable
data class InvitePlanRoute(val personId: String, val personName: String = "", val conversationId: String = "")

/** «Mensajes»: conversaciones con amigos, desde el botón de Inicio (specs/nv-93). */
@Serializable
data object MessagesRoute

/** ChatAmigo: chat 1 a 1 con un amigo; DirectChatViewModel lee `personId` y `personName` (specs/nv-25). */
@Serializable
data class DirectChatRoute(val personId: String, val personName: String = "")

/** 28_Vaca del grupo; VacaViewModel lee `id` (specs/nv-26). */
@Serializable
data class VacaRoute(val id: String)

/**
 * 45_AgregarGasto; AddExpenseViewModel lee `id` y `mode` (`igual` o `personalizada`) (specs/nv-26).
 * Con `expenseId` edita o borra ese gasto (specs/nv-82).
 */
@Serializable
data class AddExpenseRoute(val id: String, val mode: String = "igual", val expenseId: String? = null)

/** «Mis cuentas»: lo que debo y me deben en todos mis grupos (specs/nv-82). */
@Serializable
data object MyDebtsRoute

@Serializable
data object AddFriendRoute

/** 07_EncuentraAmigos: amigos entre mis contactos (`POST /personas/contactos`, specs/nv-20). */
@Serializable
data object FindFriendsRoute

/** 25_MiCodigo; `scan` lo lee MyCodeViewModel para abrir en la pestaña Escanear (specs/nv-20). */
@Serializable
data class MyCodeRoute(val scan: Boolean = false)

/** `id` lo lee PersonViewModel de SavedStateHandle por su nombre. */
@Serializable
data class PersonRoute(val id: String)

/** 17_PostDetalle: un momento del feed de amigos (specs/nv-17). */
@Serializable
data class MomentRoute(val id: String)

/** 29_PlanAmigo: plan público de un amigo, con Me apunto y Hacer mi versión (specs/nv-17). */
@Serializable
data class FriendPlanRoute(val id: String, val join: Boolean = false)

/**
 * Plan compartido por enlace: vista pública y «Unirme» (specs/nv-75). El código no sale de la app: va en el
 * cuerpo de `POST /planes/compartidos` y `POST /grupos/unirse`.
 */
@Serializable
data class SharedPlanRoute(val code: String)

/** Alta del negocio: 43_NegRegistro a 47_NegListo (specs/nv-34). 42_NegCuenta se salta con sesión. */
@Serializable
data object BusinessOnboardingRoute

/** 77_ResPend (specs/nv-32). */
@Serializable
data object PendingReviewsRoute

/** 79_MisRes (specs/nv-32). */
@Serializable
data object MyReviewsRoute

/** 29_Cupones (specs/nv-29). */
@Serializable
data object CouponsRoute

/** 47_DetCupon (specs/nv-29). `id` (el de la cartera) lo lee CouponDetailViewModel. */
@Serializable
data class CouponDetailRoute(val id: String)

/**
 * 68_PostVisita → 78_ResCom → 69_Publicado (specs/nv-32). Crear: `checkinId`; editar: `reviewId`.
 * ReviewFormViewModel lee los campos de SavedStateHandle por su nombre.
 */
@Serializable
data class ReviewFormRoute(
    val checkinId: String = "",
    val placeId: String = "",
    val placeName: String = "",
    val day: String = "",
    val reviewId: String = ""
)

/** 80_ResLugar (specs/nv-32). PlaceReviewsViewModel lee `placeId` y `placeName`. */
@Serializable
data class PlaceReviewsRoute(val placeId: String, val placeName: String = "")

/** Galería de postales públicas del lugar (specs/nv-78). PlacePostcardsViewModel lee `placeId` y `placeName`. */
@Serializable
data class PlacePostcardsRoute(val placeId: String, val placeName: String = "")

/** Detalle de un evento de Inicio (specs/nv-86). EventDetailViewModel lee `id`. */
@Serializable
data class EventRoute(val id: String)

/** 112 y 113 (specs/nv-85). PlaceMenuViewModel lee `placeId` y `placeName`. */
@Serializable
data class PlaceMenuRoute(val placeId: String, val placeName: String = "")

/** 73_Album, 74_RecPlan y 76_RecVacio (specs/nv-31). `byPlan` abre en «Por plan» (specs/nv-83). */
@Serializable
data class AlbumRoute(val byPlan: Boolean = false)

/** 71_Camara (specs/nv-31). Desde el check-in (nv-30) llegará con el lugar y el plan. */
@Serializable
data class CameraRoute(val placeId: String = "", val placeName: String = "", val planId: String = "")

/** 72_Postal (specs/nv-31). PostcardEditorViewModel lee los campos de SavedStateHandle por su nombre. */
@Serializable
data class PostcardEditorRoute(
    val source: String,
    val placeId: String = "",
    val placeName: String = "",
    val planId: String = "",
    val date: String = ""
)

/** 75_PostalVer (specs/nv-31). PostcardDetailViewModel lee `id`. */
@Serializable
data class PostcardRoute(val id: String)

/** 70_CrearPub (specs/nv-31). CreateMomentViewModel lee `postcardId`. */
@Serializable
data class CreateMomentRoute(val postcardId: String = "")

/** Modo negocio: Panel, Reservas, Estadísticas y Check-in con su barra interna (specs/nv-35). */
@Serializable
data object BusinessHomeRoute
