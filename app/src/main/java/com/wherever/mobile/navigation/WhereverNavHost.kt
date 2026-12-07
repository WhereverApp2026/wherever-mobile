package com.wherever.mobile.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.wherever.mobile.core.designsystem.CreateOption
import com.wherever.mobile.core.designsystem.LocalMotionEnabled
import com.wherever.mobile.core.designsystem.MainTab
import com.wherever.mobile.core.designsystem.NavMotion
import com.wherever.mobile.core.designsystem.SystemBarIcons
import com.wherever.mobile.core.notifications.PushDestination
import com.wherever.mobile.feature.account.ui.ChangeEmailRoute as ChangeEmailScreen
import com.wherever.mobile.feature.account.ui.ChangePasswordRoute as ChangePasswordScreen
import com.wherever.mobile.feature.account.ui.MyDataRoute as MyDataScreen
import com.wherever.mobile.feature.auth.domain.PostAuthDestination
import com.wherever.mobile.feature.auth.ui.CheckEmailRoute as CheckEmailScreen
import com.wherever.mobile.feature.auth.ui.LoginRoute as LoginScreen
import com.wherever.mobile.feature.auth.ui.NewPasswordRoute as NewPasswordScreen
import com.wherever.mobile.feature.auth.ui.PermissionsRoute as PermissionsScreen
import com.wherever.mobile.feature.auth.ui.RecoverRoute as RecoverScreen
import com.wherever.mobile.feature.auth.ui.RegisterRoute as RegisterScreen
import com.wherever.mobile.feature.auth.ui.WelcomeScreen
import com.wherever.mobile.feature.business.ui.BusinessHomeRoute as BusinessHomeScreen
import com.wherever.mobile.feature.business.ui.BusinessOnboardingRoute as BusinessOnboardingScreen
import com.wherever.mobile.feature.business.ui.OnboardingNavigation
import com.wherever.mobile.feature.checkin.ui.ArrivalNavigation
import com.wherever.mobile.feature.checkin.ui.ArrivalRoute as ArrivalScreen
import com.wherever.mobile.feature.coupons.ui.CouponDetailRoute as CouponDetailScreen
import com.wherever.mobile.feature.coupons.ui.CouponsRoute as CouponsScreen
import com.wherever.mobile.feature.directchat.ui.DirectChatRoute as DirectChatScreen
import com.wherever.mobile.feature.directchat.ui.MessagesRoute as MessagesScreen
import com.wherever.mobile.feature.events.ui.EventDetailRoute as EventDetailScreen
import com.wherever.mobile.feature.feed.ui.FriendPlanNavigation
import com.wherever.mobile.feature.feed.ui.FriendPlanRoute as FriendPlanScreen
import com.wherever.mobile.feature.feed.ui.MomentDetailRoute
import com.wherever.mobile.feature.feed.ui.MomentNavigation
import com.wherever.mobile.feature.feed.ui.StoryViewerNavigation
import com.wherever.mobile.feature.feed.ui.StoryViewerRoute as StoryViewerScreen
import com.wherever.mobile.feature.friends.ui.AddFriendRoute as AddFriendScreen
import com.wherever.mobile.feature.friends.ui.FindFriendsRoute as FindFriendsScreen
import com.wherever.mobile.feature.friends.ui.FriendsRoute as FriendsScreen
import com.wherever.mobile.feature.friends.ui.MyCodeRoute as MyCodeScreen
import com.wherever.mobile.feature.friends.ui.PersonContentNavigation
import com.wherever.mobile.feature.friends.ui.PersonRoute as PersonScreen
import com.wherever.mobile.feature.groups.ui.CreateGroupRoute as CreateGroupScreen
import com.wherever.mobile.feature.groups.ui.CreateVoteRoute as CreateVoteScreen
import com.wherever.mobile.feature.groups.ui.GroupAdminNavigation
import com.wherever.mobile.feature.groups.ui.GroupAdminRoute as GroupAdminScreen
import com.wherever.mobile.feature.groups.ui.GroupChatRoute as GroupChatScreen
import com.wherever.mobile.feature.groups.ui.GroupDetailNavigation
import com.wherever.mobile.feature.groups.ui.GroupDetailRoute as GroupDetailScreen
import com.wherever.mobile.feature.groups.ui.InvitePlanRoute as InvitePlanScreen
import com.wherever.mobile.feature.groups.ui.MeetingPointRoute as MeetingPointScreen
import com.wherever.mobile.feature.groups.ui.MyGroupsRoute as MyGroupsScreen
import com.wherever.mobile.feature.groups.ui.VoteRoute as VoteScreen
import com.wherever.mobile.feature.help.ui.HelpRoute as HelpScreen
import com.wherever.mobile.feature.home.ui.HomeNavigation
import com.wherever.mobile.feature.home.ui.HomeRouteScreen
import com.wherever.mobile.feature.memories.ui.AlbumNavigation
import com.wherever.mobile.feature.memories.ui.AlbumRoute as AlbumScreen
import com.wherever.mobile.feature.memories.ui.CameraRoute as CameraScreen
import com.wherever.mobile.feature.memories.ui.CreateMomentNavigation
import com.wherever.mobile.feature.memories.ui.CreateMomentRoute as CreateMomentScreen
import com.wherever.mobile.feature.memories.ui.PostcardDetailRoute as PostcardDetailScreen
import com.wherever.mobile.feature.memories.ui.PostcardEditorRoute as PostcardEditorScreen
import com.wherever.mobile.feature.notifications.ui.NotificationsRoute as NotificationsScreen
import com.wherever.mobile.feature.places.ui.ExploreMapNavigation
import com.wherever.mobile.feature.places.ui.ExploreMapRoute as ExploreMapScreen
import com.wherever.mobile.feature.places.ui.ExploreRoute as ExploreScreen
import com.wherever.mobile.feature.places.ui.FavoritesRoute as FavoritesScreen
import com.wherever.mobile.feature.places.ui.PlaceDetailRoute as PlaceDetailScreen
import com.wherever.mobile.feature.places.ui.PlaceMenuRoute as PlaceMenuScreen
import com.wherever.mobile.feature.places.ui.PlacePostcardsRoute as PlacePostcardsScreen
import com.wherever.mobile.feature.places.ui.SealRoute as SealScreen
import com.wherever.mobile.feature.plans.ui.ArrivalTarget
import com.wherever.mobile.feature.plans.ui.CreatePlanRoute as CreatePlanScreen
import com.wherever.mobile.feature.plans.ui.ManualPlanRoute as ManualPlanScreen
import com.wherever.mobile.feature.plans.ui.MyPlansRoute as MyPlansScreen
import com.wherever.mobile.feature.plans.ui.PlanArriveRoute as PlanArriveScreen
import com.wherever.mobile.feature.plans.ui.PlanBookingNavigation
import com.wherever.mobile.feature.plans.ui.PlanBookingRoute as PlanBookingScreen
import com.wherever.mobile.feature.plans.ui.PlanDetailRoute as PlanDetailScreen
import com.wherever.mobile.feature.plans.ui.PlanMapRoute as PlanMapScreen
import com.wherever.mobile.feature.plans.ui.PlanNavigateRoute as PlanNavigateScreen
import com.wherever.mobile.feature.plans.ui.PlanTripRoute as PlanTripScreen
import com.wherever.mobile.feature.plans.ui.SharedPlanRoute as SharedPlanScreen
import com.wherever.mobile.feature.plans.ui.TRIP_ADVANCE_KEY
import com.wherever.mobile.feature.profile.ui.BadgesRoute as BadgesScreen
import com.wherever.mobile.feature.profile.ui.EditProfileRoute as EditProfileScreen
import com.wherever.mobile.feature.profile.ui.ProfileEditorRoute as ProfileEditorScreen
import com.wherever.mobile.feature.profile.ui.ProfileNavigation
import com.wherever.mobile.feature.profile.ui.ProfileRoute as ProfileScreen
import com.wherever.mobile.feature.reservations.ui.MyReservationsRoute as MyReservationsScreen
import com.wherever.mobile.feature.reservations.ui.PaymentRoute as PaymentScreen
import com.wherever.mobile.feature.reservations.ui.ReservationRoute as ReservationScreen
import com.wherever.mobile.feature.reservations.ui.ReserveRoute as ReserveScreen
import com.wherever.mobile.feature.reviews.domain.PendingReview
import com.wherever.mobile.feature.reviews.ui.MyReviewsRoute as MyReviewsScreen
import com.wherever.mobile.feature.reviews.ui.PendingReviewsRoute as PendingReviewsScreen
import com.wherever.mobile.feature.reviews.ui.PlaceReviewsRoute as PlaceReviewsScreen
import com.wherever.mobile.feature.reviews.ui.ReviewFormNavigation
import com.wherever.mobile.feature.reviews.ui.ReviewFormRoute as ReviewFormScreen
import com.wherever.mobile.feature.search.ui.SearchActions
import com.wherever.mobile.feature.search.ui.SearchRoute as SearchScreen
import com.wherever.mobile.feature.search.ui.SemanticSearchActions
import com.wherever.mobile.feature.search.ui.SemanticSearchRoute as SemanticSearchScreen
import com.wherever.mobile.feature.settings.ui.DeleteAccountRoute as DeleteAccountScreen
import com.wherever.mobile.feature.settings.ui.NotificationChannelsRoute as NotificationChannelsScreen
import com.wherever.mobile.feature.settings.ui.PrivacyRoute as PrivacyScreen
import com.wherever.mobile.feature.settings.ui.SessionsRoute as SessionsScreen
import com.wherever.mobile.feature.settings.ui.SettingsNavigation
import com.wherever.mobile.feature.settings.ui.SettingsRoute as SettingsScreen
import com.wherever.mobile.feature.tastes.ui.TastesRoute as TastesScreen
import com.wherever.mobile.feature.vaca.ui.AddExpenseRoute as AddExpenseScreen
import com.wherever.mobile.feature.vaca.ui.MyDebtsRoute as MyDebtsScreen
import com.wherever.mobile.feature.vaca.ui.VacaRoute as VacaScreen
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun WhereverNavHost(
    start: StartDestination,
    rootEvents: Flow<RootEvent>,
    pushes: Flow<PushDestination>,
    sharedPlans: Flow<String> = emptyFlow()
) {
    val navController = rememberNavController()
    LaunchedEffect(navController) {
        rootEvents.collect { event ->
            when (event) {
                RootEvent.SESSION_EXPIRED -> navController.navigate(LoginRoute) { clearStack(navController) }
                RootEvent.ACCOUNT_DELETED -> navController.navigate(WelcomeRoute) { clearStack(navController) }
            }
        }
    }
    LaunchedEffect(navController) {
        pushes.collect { push ->
            navController.navigate(push.route()) {
                popUpTo<HomeRoute> { inclusive = false }
                launchSingleTop = true
            }
        }
    }
    LaunchedEffect(navController) {
        // Enlace de un plan compartido (specs/nv-75): se abre sobre Inicio, como un push.
        sharedPlans.collect { code ->
            navController.navigate(SharedPlanRoute(code)) {
                popUpTo<HomeRoute> { inclusive = false }
                launchSingleTop = true
            }
        }
    }
    val destination = navController.currentBackStackEntryAsState().value?.destination
    SystemBarIcons(
        lightStatusIcons = destination?.hasRoute<WelcomeRoute>() == true || destination?.hasRoute<HomeRoute>() == true
    )
    val startRoute: Any = when (start) {
        StartDestination.WELCOME -> WelcomeRoute
        StartDestination.HOME -> HomeRoute
    }
    val motion = LocalMotionEnabled.current
    NavHost(
        navController = navController,
        startDestination = startRoute,
        enterTransition = { NavMotion.forwardEnter(motion) },
        exitTransition = { NavMotion.forwardExit(motion) },
        popEnterTransition = { NavMotion.backEnter(motion) },
        popExitTransition = { NavMotion.backExit(motion) }
    ) {
        composable<WelcomeRoute> { e ->
            WelcomeScreen(
                onCreateAccount = { navController.navigateFrom(e, RegisterRoute) },
                onHaveAccount = { navController.navigateFrom(e, LoginRoute) }
            )
        }
        composable<LoginRoute> { e ->
            LoginScreen(
                onBack = {
                    // Tras cerrar sesión, Login es la raíz de la pila.
                    if (e.isActive() && !navController.popBackStack()) navController.navigate(WelcomeRoute)
                },
                onForgotPassword = { navController.navigateFrom(e, RecoverRoute) },
                onCreateAccount = { navController.navigateFrom(e, RegisterRoute) },
                onLoggedIn = { destination ->
                    navController.navigateOnResult(e, destination.route()) { clearStack(navController) }
                },
                onHelp = { navController.navigateFrom(e, HelpRoute) }
            )
        }
        composable<RegisterRoute> { e ->
            RegisterScreen(
                onBack = { navController.popFrom(e) },
                // Con correo y contraseña se verifica el correo antes de Gustos (specs/nv-97); Google llega verificado.
                onRegistered = { email ->
                    navController.navigateOnResult(e, CheckEmailRoute(email, onboarding = true)) {
                        clearStack(navController)
                    }
                },
                // Entrar con Google desde 05_Registro sigue el destino del login (specs/nv-70).
                onGoogleSignedIn = { destination ->
                    navController.navigateOnResult(e, destination.route()) { clearStack(navController) }
                },
                onHelp = { navController.navigateFrom(e, HelpRoute) }
            )
        }
        composable<RecoverRoute> { e ->
            RecoverScreen(
                onBack = { navController.popFrom(e) },
                onSent = { email -> navController.navigateOnResult(e, NewPasswordRoute(email)) }
            )
        }
        checkEmail(navController, motion)
        composable<NewPasswordRoute> { e ->
            NewPasswordScreen(
                onBack = { navController.popFrom(e) },
                onDone = { destination ->
                    navController.navigateOnResult(e, destination.route()) { clearStack(navController) }
                }
            )
        }
        composable<TastesRoute> { e ->
            TastesScreen(
                onBack = { navController.popFrom(e) },
                onFinished = {
                    if (navController.previousBackStackEntry != null) {
                        navController.popOnResult(e)
                    } else {
                        // Alta: Gustos → Permisos (paso 3 de 3); "atrás" en Permisos regresa a Gustos.
                        navController.navigateOnResult(e, PermissionsRoute)
                    }
                }
            )
        }
        composable<PermissionsRoute> { e ->
            PermissionsScreen(
                onBack = { navController.popFrom(e) },
                onFinished = { navController.navigateOnResult(e, HomeRoute) { clearStack(navController) } }
            )
        }
        composable<HomeRoute> { e ->
            HomeRouteScreen(
                HomeNavigation(
                    onTab = { navController.openTab(e, it) },
                    onCreate = { navController.openCreate(e, it) },
                    onSearch = { navController.navigateFrom(e, SearchRoute()) },
                    onPlan = { navController.navigateFrom(e, PlanRoute(it)) },
                    onCategory = { navController.openExplore(e, ExploreRoute(category = it)) },
                    onPlace = { navController.navigateFrom(e, PlaceRoute(it, origin = "inicio")) },
                    onNotifications = { navController.navigateFrom(e, NotificationsRoute) },
                    onMoment = { navController.navigateFrom(e, MomentRoute(it)) },
                    onFriendPlan = { navController.navigateFrom(e, FriendPlanRoute(it)) },
                    onPerson = { navController.navigateFrom(e, PersonRoute(it)) },
                    onAddFriends = { navController.navigateFrom(e, AddFriendRoute) },
                    onStory = { navController.navigateFrom(e, StoryRoute(it)) },
                    onEvent = { navController.navigateFrom(e, EventRoute(it)) },
                    onJoinFriendPlan = { navController.navigateFrom(e, FriendPlanRoute(it, join = true)) },
                    onMessages = { navController.navigateFrom(e, MessagesRoute) },
                    onVote = { navController.navigateFrom(e, VoteRoute(it)) }
                )
            )
        }
        composable<EventRoute> { e ->
            EventDetailScreen(
                onBack = { navController.popFrom(e) },
                onPlace = { navController.navigateFrom(e, PlaceRoute(it, origin = "inicio")) }
            )
        }
        composable<StoryRoute> { e ->
            StoryViewerScreen(
                StoryViewerNavigation(
                    onClose = { navController.popOnResult(e) },
                    onMoment = { navController.navigateFrom(e, MomentRoute(it)) },
                    onPlan = { navController.navigateFrom(e, FriendPlanRoute(it)) },
                    onPlanFromPlace = { navController.navigateFrom(e, CreatePlanRoute(phrase = it)) }
                )
            )
        }
        composable<MomentRoute> { e ->
            MomentDetailRoute(
                MomentNavigation(
                    onBack = { navController.popFrom(e) },
                    onPlace = { navController.navigateFrom(e, PlaceRoute(it, origin = "inicio")) },
                    onPlan = { navController.navigateFrom(e, FriendPlanRoute(it)) },
                    onPerson = { navController.navigateFrom(e, PersonRoute(it)) }
                )
            )
        }
        composable<FriendPlanRoute> { e ->
            FriendPlanScreen(
                FriendPlanNavigation(
                    onBack = { navController.popFrom(e) },
                    onMyCopy = { navController.navigateFrom(e, PlanRoute(it)) },
                    onPerson = { navController.navigateFrom(e, PersonRoute(it)) }
                )
            )
        }
        composable<SharedPlanRoute> { e ->
            SharedPlanScreen(
                onBack = { navController.popFrom(e) },
                onJoined = { groupId ->
                    navController.navigateFrom(e, GroupChatRoute(groupId)) {
                        popUpTo<SharedPlanRoute> { inclusive = true }
                    }
                }
            )
        }
        composable<SearchRoute> { e ->
            SearchScreen(
                SearchActions(
                    onBack = { navController.popFrom(e) },
                    onPlace = { navController.navigateFrom(e, PlaceRoute(it, origin = "busqueda")) },
                    onPerson = { navController.navigateFrom(e, PersonRoute(it)) },
                    onPlan = { navController.navigateFrom(e, PlanRoute(it)) },
                    onAskAi = { navController.navigateFrom(e, CreatePlanRoute(phrase = it)) },
                    onExplore = { navController.openTab(e, MainTab.EXPLORE) },
                    onSemantic = { navController.navigateFrom(e, SemanticSearchRoute(it)) }
                )
            )
        }
        composable<SemanticSearchRoute> { e ->
            SemanticSearchScreen(
                SemanticSearchActions(
                    onBack = { navController.popFrom(e) },
                    onPlace = { navController.navigateFrom(e, PlaceRoute(it, origin = "busqueda")) },
                    // 19_Buscar con el texto de aquí, en lugar del 19_Buscar de donde se llegó.
                    onByName = {
                        navController.navigateFrom(e, SearchRoute(it)) {
                            popUpTo<SearchRoute> { inclusive = true }
                        }
                    }
                )
            )
        }
        composable<ExploreRoute> { e ->
            ExploreScreen(
                onTab = { navController.openTab(e, it) },
                onCreate = { navController.openCreate(e, it) },
                onPlace = { navController.navigateFrom(e, PlaceRoute(it, origin = "busqueda")) },
                onMap = { navController.navigateFrom(e, ExploreMapRoute) }
            )
        }
        composable<ExploreMapRoute> { e ->
            ExploreMapScreen(
                ExploreMapNavigation(
                    onBack = { navController.popFrom(e) },
                    onPlace = { navController.navigateFrom(e, PlaceRoute(it, origin = "mapa")) },
                    onPlan = { navController.navigateFrom(e, CreatePlanRoute(phrase = it)) }
                )
            )
        }
        composable<PlaceRoute> { e ->
            PlaceDetailScreen(
                onBack = { navController.popFrom(e) },
                onReserve = { id, name -> navController.navigateFrom(e, ReserveRoute(id, name)) },
                onReviews = { id, name -> navController.navigateFrom(e, PlaceReviewsRoute(id, name)) },
                onSeal = { navController.navigateFrom(e, SealRoute) },
                onMenu = { id, name -> navController.navigateFrom(e, PlaceMenuRoute(id, name)) },
                onArrive = { id, name -> navController.navigateFrom(e, ArrivalRoute(id, name)) },
                onPostcards = { id, name -> navController.navigateFrom(e, PlacePostcardsRoute(id, name)) }
            )
        }
        composable<PlaceMenuRoute> { e -> PlaceMenuScreen(onBack = { navController.popFrom(e) }) }
        composable<PlacePostcardsRoute> { e -> PlacePostcardsScreen(onBack = { navController.popFrom(e) }) }
        composable<SealRoute> { e ->
            SealScreen(
                onBack = { navController.popFrom(e) },
                onPlace = { navController.navigateFrom(e, PlaceRoute(it, origin = "busqueda")) },
                onSeeAll = { navController.openExplore(e, ExploreRoute(seal = true)) }
            )
        }
        composable<PlaceReviewsRoute> { e -> PlaceReviewsScreen(onBack = { navController.popFrom(e) }) }
        memoriesGraph(navController)
        composable<PendingReviewsRoute> { e ->
            PendingReviewsScreen(
                onBack = { navController.popFrom(e) },
                onReview = { navController.navigateFrom(e, it.formRoute()) }
            )
        }
        composable<MyReviewsRoute> { e ->
            MyReviewsScreen(
                onBack = { navController.popFrom(e) },
                onEdit = { navController.navigateFrom(e, ReviewFormRoute(placeId = it.placeId, reviewId = it.id)) },
                onReview = { navController.navigateFrom(e, it.formRoute()) }
            )
        }
        composable<ReviewFormRoute> { e ->
            ReviewFormScreen(
                ReviewFormNavigation(
                    onClose = { navController.popFrom(e) },
                    onMyReviews = {
                        navController.navigateOnResult(e, MyReviewsRoute) {
                            popUpTo<ReviewFormRoute> { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onHome = { navController.openTab(e, MainTab.HOME) },
                    onRepeat = { place ->
                        navController.navigateOnResult(e, CreatePlanRoute(place)) {
                            popUpTo<ReviewFormRoute> { inclusive = true }
                        }
                    }
                )
            )
        }
        composable<ReserveRoute> { e ->
            ReserveScreen(
                onBack = { navController.popFrom(e) },
                // 403 `correo_no_verificado` (specs/nv-97): el correo lo toma 04_RevisaCorreo del perfil.
                onVerifyEmail = { navController.navigateFrom(e, CheckEmailRoute()) },
                // La confirmación (o la pasarela, con anticipo) reemplaza a Reservar: regresar vuelve a la ficha.
                onCreated = { id, pay ->
                    navController.navigateOnResult(e, if (pay) PaymentRoute(id) else ReservationRoute(id)) {
                        popUpTo<ReserveRoute> { inclusive = true }
                    }
                }
            )
        }
        composable<ReservationRoute> { e ->
            ReservationScreen(
                onBack = { navController.popFrom(e) },
                onPay = { navController.navigateFrom(e, PaymentRoute(it)) },
                onArrive = { id, name -> navController.navigateFrom(e, ArrivalRoute(id, name)) }
            )
        }
        composable<PaymentRoute> { e ->
            PaymentScreen(
                onBack = { navController.popFrom(e) },
                // 23_Confirmacion: el detalle nuevo reemplaza a la pasarela y al detalle viejo, si se vino de él.
                onOpenReservation = { id ->
                    val fromDetail = navController.previousBackStackEntry?.destination?.hasRoute<ReservationRoute>()
                    navController.navigateOnResult(e, ReservationRoute(id)) {
                        if (fromDetail == true) {
                            popUpTo<ReservationRoute> { inclusive = true }
                        } else {
                            popUpTo<PaymentRoute> { inclusive = true }
                        }
                    }
                }
            )
        }
        composable<MyReservationsRoute> { e ->
            MyReservationsScreen(
                onBack = { navController.popFrom(e) },
                onReservation = { navController.navigateFrom(e, ReservationRoute(it)) }
            )
        }
        composable<CreatePlanRoute> { e ->
            CreatePlanScreen(
                onBack = { navController.popFrom(e) },
                onManual = { navController.navigateFrom(e, ManualPlanRoute) },
                onSaved = { id ->
                    navController.navigateOnResult(e, PlanRoute(id)) { popUpTo<CreatePlanRoute> { inclusive = true } }
                }
            )
        }
        composable<ManualPlanRoute> { e ->
            ManualPlanScreen(
                onBack = { navController.popFrom(e) },
                onCreated = { id ->
                    navController.navigateOnResult(e, PlanRoute(id)) { popUpTo<ManualPlanRoute> { inclusive = true } }
                }
            )
        }
        composable<PlanMapRoute> { e ->
            val route = e.toRoute<PlanMapRoute>()
            PlanMapScreen(
                onBack = { navController.popFrom(e) },
                onFull = { navController.navigateFrom(e, PlanMapRoute(route.id, full = true)) },
                onArrive = { stopId -> navController.navigateFrom(e, PlanArriveRoute(route.id, stopId)) },
                onNavigate = { stopId, mode ->
                    navController.navigateFrom(e, PlanNavigateRoute(route.id, stopId, mode.apiValue))
                }
            )
        }
        composable<PlanArriveRoute> { e ->
            val route = e.toRoute<PlanArriveRoute>()
            PlanArriveScreen(
                onBack = { navController.popFrom(e) },
                onNavigate = { mode ->
                    navController.navigateFrom(e, PlanNavigateRoute(route.id, route.stopId, mode.apiValue))
                }
            )
        }
        composable<PlanNavigateRoute> { e ->
            PlanNavigateScreen(
                onExit = { navController.popFrom(e) },
                onArrived = { target -> navController.navigateFrom(e, target.toRoute()) },
                onFinish = { navController.finishTrip(e) }
            )
        }
        composable<PlanTripRoute> { e ->
            val route = e.toRoute<PlanTripRoute>()
            PlanTripScreen(
                onBack = { navController.popFrom(e) },
                onStart = { stopId, mode ->
                    navController.navigateFrom(e, PlanNavigateRoute(route.id, stopId, mode.apiValue, trip = true))
                }
            )
        }
        composable<PlanRoute> { e ->
            PlanDetailScreen(
                onBack = { navController.popOnResult(e) },
                onOpenPlan = { id -> navController.navigateOnResult(e, PlanRoute(id)) },
                onInviteFriends = { navController.navigateFrom(e, CreateGroupRoute(it, fromPlan = true)) },
                onMap = { navController.navigateFrom(e, PlanMapRoute(it)) },
                onStartPlan = { navController.navigateFrom(e, PlanTripRoute(it)) },
                onDirections = { planId, stopId -> navController.navigateFrom(e, PlanArriveRoute(planId, stopId)) },
                onBookPlan = { navController.navigateFrom(e, PlanBookingRoute(it, book = true)) },
                onMemories = { navController.navigateFrom(e, AlbumRoute(byPlan = true)) },
                onPerson = { navController.navigateFrom(e, PersonRoute(it)) },
                onArrived = { target ->
                    navController.navigateFrom(
                        e,
                        ArrivalRoute(
                            target.placeId,
                            target.placeName,
                            target.planId,
                            target.nextName.orEmpty(),
                            target.nextMinutes ?: 0
                        )
                    )
                }
            )
        }
        composable<PlanBookingRoute> { e ->
            PlanBookingScreen(
                PlanBookingNavigation(
                    onBack = { navController.popFrom(e) },
                    onPay = { navController.navigateFrom(e, PaymentRoute(it)) },
                    onReservation = { navController.navigateFrom(e, ReservationRoute(it)) }
                )
            )
        }
        composable<ArrivalRoute> { e ->
            val route = e.toRoute<ArrivalRoute>()
            ArrivalScreen(
                ArrivalNavigation(
                    onBack = { navController.popFrom(e) },
                    onPostcard = {
                        navController.navigateFrom(e, CameraRoute(route.placeId, route.placeName, route.planId))
                    },
                    onNext = { navController.continueTrip(e) }
                )
            )
        }
        composable<MyPlansRoute> { e ->
            MyPlansScreen(
                onTab = { navController.openTab(e, it) },
                onCreateOption = { navController.openCreate(e, it) },
                onPlan = { navController.navigateFrom(e, PlanRoute(it)) },
                onCreate = { navController.navigateFrom(e, CreatePlanRoute()) },
                onGroups = { navController.navigateFrom(e, MyGroupsRoute) }
            )
        }
        composable<MyGroupsRoute> { e ->
            MyGroupsScreen(
                onBack = { navController.popFrom(e) },
                onGroup = { navController.navigateFrom(e, GroupChatRoute(it)) },
                // Un grupo nace de un plan (POST /grupos con plan_id): 43_CrearGrupo pide elegirlo primero.
                onNewGroup = { navController.navigateFrom(e, CreateGroupRoute(planId = "")) },
                onMyDebts = { navController.navigateFrom(e, MyDebtsRoute) }
            )
        }
        composable<MyDebtsRoute> { e ->
            MyDebtsScreen(
                onBack = { navController.popFrom(e) },
                onVaca = { navController.navigateFrom(e, VacaRoute(it)) }
            )
        }
        composable<GroupChatRoute> { e ->
            GroupChatScreen(
                onBack = { navController.popFrom(e) },
                onPlan = { navController.navigateFrom(e, PlanRoute(it)) },
                onPlanBooking = { navController.navigateFrom(e, PlanBookingRoute(it)) },
                onGone = { navController.popOnResult(e) },
                onVaca = { navController.navigateFrom(e, VacaRoute(it)) },
                onDetails = { navController.navigateFrom(e, GroupRoute(it)) }
            )
        }
        composable<GroupRoute> { e ->
            GroupDetailScreen(
                GroupDetailNavigation(
                    onBack = { navController.popFrom(e) },
                    onPlan = { navController.navigateFrom(e, PlanRoute(it)) },
                    onVotes = { navController.navigateFrom(e, VoteRoute(it)) },
                    onVaca = { navController.navigateFrom(e, VacaRoute(it)) },
                    onMeetingPoint = { navController.navigateFrom(e, MeetingPointRoute(it)) },
                    onInvite = { plan, group -> navController.navigateFrom(e, CreateGroupRoute(plan, group)) },
                    onAdmin = { navController.navigateFrom(e, GroupAdminRoute(it)) },
                    onGone = { navController.leaveGroup(e) }
                )
            )
        }
        composable<GroupAdminRoute> { e ->
            GroupAdminScreen(
                GroupAdminNavigation(
                    onBack = { navController.popFrom(e) },
                    onInvite = { plan, group -> navController.navigateFrom(e, CreateGroupRoute(plan, group)) },
                    onGone = { navController.leaveGroup(e) }
                )
            )
        }
        composable<VoteRoute> { e ->
            VoteScreen(
                onBack = { navController.popFrom(e) },
                onPropose = { navController.navigateFrom(e, CreateVoteRoute(e.toRoute<VoteRoute>().id)) }
            )
        }
        composable<CreateVoteRoute> { e ->
            CreateVoteScreen(onBack = { navController.popFrom(e) }, onCreated = { navController.popFrom(e) })
        }
        composable<MeetingPointRoute> { e ->
            MeetingPointScreen(onBack = { navController.popFrom(e) })
        }
        composable<CreateGroupRoute> { e ->
            CreateGroupScreen(
                onBack = { navController.popFrom(e) },
                onDone = { groupId -> navController.groupReady(e, groupId) },
                onAddFriends = { navController.navigateFrom(e, AddFriendRoute) },
                onCreatePlan = { navController.navigateFrom(e, CreatePlanRoute()) },
                // Sin amigos no hay a quién invitar: Agregar amigos toma su lugar y atrás vuelve al plan.
                onNoFriends = {
                    navController.navigateFrom(e, AddFriendRoute) { popUpTo<CreateGroupRoute> { inclusive = true } }
                }
            )
        }
        composable<InvitePlanRoute> { e ->
            InvitePlanScreen(
                onBack = { navController.popFrom(e) },
                onCreatePlan = { navController.navigateFrom(e, CreatePlanRoute()) },
                onGroup = { groupId ->
                    navController.navigateFrom(e, GroupChatRoute(groupId)) {
                        popUpTo<InvitePlanRoute> { inclusive = true }
                    }
                },
                onShared = { navController.popOnResult(e) }
            )
        }
        composable<MessagesRoute> { e ->
            MessagesScreen(
                onBack = { navController.popFrom(e) },
                onOpen = { navController.navigateFrom(e, DirectChatRoute(it.personId, it.personName)) },
                onFriends = { navController.navigateFrom(e, FriendsRoute) }
            )
        }
        composable<DirectChatRoute> { e ->
            DirectChatScreen(
                onBack = { navController.popFrom(e) },
                onPlan = { navController.navigateFrom(e, PlanRoute(it)) },
                onInvitePlan = { id, name, conversation ->
                    navController.navigateFrom(e, InvitePlanRoute(id, name, conversation))
                },
                onGone = { navController.popOnResult(e) }
            )
        }
        composable<VacaRoute> { e ->
            VacaScreen(
                onBack = { navController.popFrom(e) },
                onAddExpense = { id, mode -> navController.navigateFrom(e, AddExpenseRoute(id, mode)) },
                onEditExpense = { id, expense ->
                    navController.navigateFrom(e, AddExpenseRoute(id, expenseId = expense))
                }
            )
        }
        composable<AddExpenseRoute> { e ->
            AddExpenseScreen(onBack = { navController.popFrom(e) }, onSaved = { navController.popOnResult(e) })
        }
        composable<FavoritesRoute> { e ->
            FavoritesScreen(
                onBack = { navController.popFrom(e) },
                onPlace = { navController.navigateFrom(e, PlaceRoute(it)) }
            )
        }
        composable<NotificationsRoute> { e ->
            NotificationsScreen(
                onBack = { navController.popFrom(e) },
                onOpen = { push ->
                    val route = push.route()
                    if (route != NotificationsRoute) navController.navigateFrom(e, route)
                }
            )
        }
        composable<FriendsRoute> { e ->
            FriendsScreen(
                onBack = { navController.popFrom(e) },
                onAdd = { navController.navigateFrom(e, AddFriendRoute) },
                onPerson = { navController.navigateFrom(e, PersonRoute(it)) },
                onGroups = { navController.navigateFrom(e, MyGroupsRoute) },
                onMessage = { id, name -> navController.navigateFrom(e, DirectChatRoute(id, name)) }
            )
        }
        composable<AddFriendRoute> { e ->
            AddFriendScreen(
                onBack = { navController.popFrom(e) },
                onPerson = { navController.navigateFrom(e, PersonRoute(it)) },
                onMyCode = { scan -> navController.navigateFrom(e, MyCodeRoute(scan)) },
                onContacts = { navController.navigateFrom(e, FindFriendsRoute) }
            )
        }
        composable<FindFriendsRoute> { e ->
            FindFriendsScreen(
                onBack = { navController.popFrom(e) },
                onPerson = { navController.navigateFrom(e, PersonRoute(it)) }
            )
        }
        composable<MyCodeRoute> { e ->
            MyCodeScreen(
                onBack = { navController.popFrom(e) },
                onPerson = { navController.navigateFrom(e, PersonRoute(it)) }
            )
        }
        composable<PersonRoute> { e ->
            PersonScreen(
                onBack = { navController.popFrom(e) },
                onBlocked = { navController.popOnResult(e) },
                onInvitePlan = { id, name -> navController.navigateFrom(e, InvitePlanRoute(id, name)) },
                onMessage = { id, name -> navController.navigateFrom(e, DirectChatRoute(id, name)) },
                content = PersonContentNavigation(
                    onMoment = { navController.navigateFrom(e, MomentRoute(it)) },
                    onPlan = { navController.navigateFrom(e, FriendPlanRoute(it)) },
                    onPlace = { navController.navigateFrom(e, PlaceRoute(it)) }
                )
            )
        }
        composable<ProfileRoute> { e ->
            ProfileScreen(
                ProfileNavigation(
                    onTab = { navController.openTab(e, it) },
                    onCreate = { navController.openCreate(e, it) },
                    onEdit = { navController.navigateFrom(e, ProfileEditorRoute) },
                    onSettings = { navController.navigateFrom(e, SettingsRoute) },
                    onNotifications = { navController.navigateFrom(e, NotificationsRoute) },
                    onMyCode = { navController.navigateFrom(e, MyCodeRoute()) },
                    onFriends = { navController.navigateFrom(e, FriendsRoute) },
                    onBadges = { navController.navigateFrom(e, BadgesRoute) },
                    onReservations = { navController.navigateFrom(e, MyReservationsRoute) },
                    onFavorites = { navController.navigateFrom(e, FavoritesRoute) },
                    onMemories = { navController.navigateFrom(e, AlbumRoute()) },
                    onMyReviews = { navController.navigateFrom(e, MyReviewsRoute) },
                    onCoupons = { navController.navigateFrom(e, CouponsRoute) },
                    onPendingReviews = { navController.navigateFrom(e, PendingReviewsRoute) },
                    onVerifyEmail = { email -> navController.navigateFrom(e, CheckEmailRoute(email)) },
                    onPostcard = { navController.navigateFrom(e, PostcardRoute(it)) },
                    onPlan = { navController.navigateFrom(e, PlanRoute(it)) },
                    onPlace = { navController.navigateFrom(e, PlaceRoute(it)) }
                )
            )
        }
        composable<CouponsRoute> { e ->
            CouponsScreen(
                onBack = { navController.popFrom(e) },
                onOpen = { navController.navigateFrom(e, CouponDetailRoute(it.id)) },
                onExplore = { navController.openTab(e, MainTab.EXPLORE) }
            )
        }
        composable<CouponDetailRoute> { e ->
            CouponDetailScreen(
                onBack = { navController.popFrom(e) },
                onReserve = { navController.navigateFrom(e, ReserveRoute(it.placeId, it.placeName, it.title)) },
                onPlace = { navController.navigateFrom(e, PlaceRoute(it.placeId, origin = "cupon")) }
            )
        }
        composable<BadgesRoute> { e ->
            BadgesScreen(onBack = { navController.popFrom(e) })
        }
        composable<EditProfileRoute> { e ->
            EditProfileScreen(
                onBack = { navController.popFrom(e) },
                onVerifyEmail = { navController.navigateFrom(e, CheckEmailRoute(it)) },
                onDeleteAccount = { navController.navigateFrom(e, DeleteAccountRoute) }
            )
        }
        composable<ProfileEditorRoute> { e ->
            ProfileEditorScreen(
                onBack = { navController.popFrom(e) },
                onTastes = { navController.navigateFrom(e, TastesRoute(fromSettings = true)) },
                onPrivacy = { navController.navigateFrom(e, PrivacyRoute) }
            )
        }
        composable<SettingsRoute> { e ->
            SettingsScreen(
                SettingsNavigation(
                    onBack = { navController.popFrom(e) },
                    onPersonalData = { navController.navigateFrom(e, EditProfileRoute) },
                    onTastes = { navController.navigateFrom(e, TastesRoute(fromSettings = true)) },
                    onSessions = { navController.navigateFrom(e, SessionsRoute) },
                    onChangeEmail = { navController.navigateFrom(e, ChangeEmailRoute) },
                    onChangePassword = { navController.navigateFrom(e, ChangePasswordRoute) },
                    onPrivacy = { navController.navigateFrom(e, PrivacyRoute) },
                    onRegisterBusiness = { navController.navigateFrom(e, BusinessOnboardingRoute) },
                    onHelp = { navController.navigateFrom(e, HelpRoute) },
                    onChannels = { navController.navigateFrom(e, NotificationChannelsRoute) },
                    onBusinessMode = { navController.navigateFrom(e, BusinessHomeRoute) },
                    onLoggedOut = { navController.navigateOnResult(e, LoginRoute) { clearStack(navController) } }
                )
            )
        }
        composable<BusinessOnboardingRoute> { e ->
            BusinessOnboardingScreen(
                OnboardingNavigation(
                    onExit = { navController.popFrom(e) },
                    onPanel = {
                        navController.navigateFrom(e, BusinessHomeRoute) {
                            popUpTo<BusinessOnboardingRoute> { inclusive = true }
                        }
                    }
                )
            )
        }
        composable<BusinessHomeRoute> { e ->
            BusinessHomeScreen(
                onOnboarding = {
                    navController.navigateOnResult(e, BusinessOnboardingRoute) {
                        popUpTo<BusinessHomeRoute> { inclusive = true }
                    }
                },
                onExplore = { navController.navigateOnResult(e, HomeRoute) { clearStack(navController) } },
                onLoggedOut = { navController.navigateOnResult(e, LoginRoute) { clearStack(navController) } }
            )
        }
        composable<SessionsRoute> { e ->
            SessionsScreen(
                onBack = { navController.popFrom(e) },
                onAllClosed = { navController.navigateOnResult(e, LoginRoute) { clearStack(navController) } }
            )
        }
        composable<NotificationChannelsRoute> { e ->
            NotificationChannelsScreen(onBack = { navController.popFrom(e) })
        }
        composable<PrivacyRoute> { e ->
            PrivacyScreen(
                onBack = { navController.popFrom(e) },
                onMyData = { navController.navigateFrom(e, MyDataRoute) }
            )
        }
        composable<ChangePasswordRoute> { e -> ChangePasswordScreen(onBack = { navController.popFrom(e) }) }
        composable<ChangeEmailRoute> { e -> ChangeEmailScreen(onBack = { navController.popFrom(e) }) }
        composable<HelpRoute> { e -> HelpScreen(onBack = { navController.popFrom(e) }) }
        composable<MyDataRoute> { e -> MyDataScreen(onBack = { navController.popFrom(e) }) }
        composable<DeleteAccountRoute> { e ->
            DeleteAccountScreen(
                onBack = { navController.popFrom(e) },
                onDeleted = { navController.navigateOnResult(e, WelcomeRoute) { clearStack(navController) } },
                onBusiness = { navController.navigateFrom(e, BusinessHomeRoute) }
            )
        }
    }
}

/** Hoja 15_Crear: solo navegan las opciones que ya tienen pantalla. */
private fun NavHostController.openCreate(from: NavBackStackEntry, option: CreateOption) {
    val route: Any = when (option) {
        CreateOption.AI_PLAN -> CreatePlanRoute()
        // Un grupo nace de un plan (POST /grupos con plan_id): Mis grupos explica cómo crearlo.
        CreateOption.WITH_FRIENDS -> MyGroupsRoute
        CreateOption.MOMENT -> CreateMomentRoute()
        CreateOption.REVIEW -> PendingReviewsRoute
        CreateOption.MANUAL_PLAN -> ManualPlanRoute
    }
    navigateFrom(from, route)
}

/** Las pestañas comparten la raíz Inicio y guardan su estado (scroll, filtros) al cambiar. */
/** Salí del grupo (o ya no es mío): se cierra también su chat y se vuelve a Mis grupos. */
private fun NavHostController.leaveGroup(from: NavBackStackEntry) {
    if (currentBackStackEntry?.id == from.id && !popBackStack<MyGroupsRoute>(inclusive = false)) popBackStack()
}

/** 43_CrearGrupo terminó: al invitar se regresa al grupo; al crear se abre su chat en su lugar. */
private fun NavHostController.groupReady(from: NavBackStackEntry, groupId: String) {
    if (from.toRoute<CreateGroupRoute>().groupId.isNotEmpty()) {
        popOnResult(from)
    } else {
        navigateOnResult(from, GroupChatRoute(groupId)) { popUpTo<CreateGroupRoute> { inclusive = true } }
    }
}

private fun NavHostController.openTab(from: NavBackStackEntry, tab: MainTab) {
    val route: Any = when (tab) {
        MainTab.HOME -> HomeRoute
        MainTab.EXPLORE -> ExploreRoute()
        MainTab.PLANS -> MyPlansRoute
        MainTab.PROFILE -> ProfileRoute
    }
    navigateFrom(from, route) {
        popUpTo<HomeRoute> { saveState = true }
        launchSingleTop = true
        // Perfil abre siempre su pantalla principal, no la última que se vio dentro (specs/nv-101, D-101e).
        restoreState = tab != MainTab.PROFILE
    }
}

/**
 * Explorar con filtros desde otra pantalla (specs/nv-101): cambia a la pestaña Explorar en vez de apilarla. Apilada
 * dentro de Perfil, la pestaña guardaba Explorar encima y al volver a Perfil se abría Explorar.
 */
private fun NavHostController.openExplore(from: NavBackStackEntry, route: ExploreRoute) {
    navigateFrom(from, route) {
        popUpTo<HomeRoute> { saveState = true }
        launchSingleTop = true
    }
}

/** 04_RevisaCorreo (specs/nv-58, nv-97): en el alta, verificar o «Hacerlo después» sigue a Gustos como raíz. */
private fun NavGraphBuilder.checkEmail(navController: NavHostController, motion: Boolean) {
    composable<CheckEmailRoute>(
        enterTransition = { NavMotion.resultEnter(motion) },
        exitTransition = { NavMotion.resultExit(motion) },
        popEnterTransition = { NavMotion.resultEnter(motion) },
        popExitTransition = { NavMotion.resultExit(motion) }
    ) { e ->
        val onboarding = e.toRoute<CheckEmailRoute>().onboarding
        // En el alta, verificar o «Hacerlo después» sigue a Gustos como raíz (paso 1 de 3).
        val toTastes = { navController.navigateOnResult(e, TastesRoute()) { clearStack(navController) } }
        CheckEmailScreen(
            onBack = { navController.popFrom(e) },
            onVerified = { if (onboarding) toTastes() else navController.popOnResult(e) },
            onLater = { if (onboarding) toTastes() else navController.popFrom(e) }
        )
    }
}

/** Al entrar o salir de sesión no debe quedar nada atrás. */
private fun NavOptionsBuilder.clearStack(navController: NavHostController) {
    popUpTo(navController.graph.id) { inclusive = true }
    launchSingleTop = true
}

private fun PostAuthDestination.route(): Any = when (this) {
    PostAuthDestination.HOME -> HomeRoute
    PostAuthDestination.TASTES -> TastesRoute()
}

/** Reseñar una visita pendiente (77_ResPend y la pestaña Por reseñar de 79_MisRes). */
private fun PendingReview.formRoute() = ReviewFormRoute(
    checkinId = checkinId,
    placeId = placeId,
    placeName = placeName,
    day = day
)

/** Recuerdos y postales (specs/nv-31): álbum, cámara, postal, detalle y Nuevo momento. */
private fun NavGraphBuilder.memoriesGraph(navController: NavHostController) {
    composable<AlbumRoute> { e ->
        AlbumScreen(
            AlbumNavigation(
                onBack = { navController.popFrom(e) },
                onPostcard = { navController.navigateFrom(e, PostcardRoute(it)) },
                onCamera = { navController.navigateFrom(e, CameraRoute()) },
                onPlans = { navController.openTab(e, MainTab.PLANS) }
            )
        )
    }
    composable<CameraRoute> { e ->
        val route = e.toRoute<CameraRoute>()
        CameraScreen(
            placeName = route.placeName,
            onClose = { navController.popFrom(e) },
            onPicked = { source ->
                val editor =
                    PostcardEditorRoute(
                        source,
                        route.placeId,
                        route.placeName,
                        route.planId,
                        LocalDate.now().toString()
                    )
                navController.navigateOnResult(e, editor) { popUpTo<CameraRoute> { inclusive = true } }
            }
        )
    }
    composable<PostcardEditorRoute> { e ->
        PostcardEditorScreen(
            onBack = { navController.popFrom(e) },
            onSaved = {
                navController.navigateOnResult(e, AlbumRoute()) {
                    popUpTo<PostcardEditorRoute> { inclusive = true }
                    launchSingleTop = true
                }
            }
        )
    }
    composable<PostcardRoute> { e -> PostcardDetailScreen(onBack = { navController.popFrom(e) }) }
    composable<CreateMomentRoute> { e ->
        CreateMomentScreen(
            CreateMomentNavigation(
                onCancel = { navController.popFrom(e) },
                onPublished = { navController.popFrom(e) },
                onCamera = { navController.navigateFrom(e, CameraRoute()) },
                onReviews = { navController.navigateFrom(e, PendingReviewsRoute) }
            )
        )
    }
}

/** «Llegué» de 18_Navegando abre la misma llegada que «Ya llegué» de 39_Plan. */
/** «Terminar plan» (specs/nv-94) vuelve a 39_Plan, no a «Tu recorrido». */
private fun NavHostController.finishTrip(from: NavBackStackEntry) {
    if (from.isActive() && !popBackStack<PlanTripRoute>(inclusive = true)) popBackStack()
}

/** «Ir a la siguiente parada» de 26_CheckinOk: en modo plan 18_Navegando pasa sola a la siguiente (D-94d). */
private fun NavHostController.continueTrip(from: NavBackStackEntry) {
    if (from.isActive()) previousBackStackEntry?.savedStateHandle?.set(TRIP_ADVANCE_KEY, true)
    popFrom(from)
}

private fun ArrivalTarget.toRoute() = ArrivalRoute(placeId, placeName, planId, nextName.orEmpty(), nextMinutes ?: 0)
