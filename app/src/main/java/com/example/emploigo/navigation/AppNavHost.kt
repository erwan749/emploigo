package com.example.emploigo.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.emploigo.AppGraph
import com.example.emploigo.ui.appearance.AppearanceRoute
import com.example.emploigo.ui.profile.ProfileRoute
import com.example.emploigo.ui.components.BottomTab
import com.example.emploigo.ui.components.MapBottomBar
import com.example.emploigo.ui.establishment.EstablishmentRoute
import com.example.emploigo.ui.establishment.EstablishmentViewModel
import com.example.emploigo.ui.forgot.ForgotPasswordScreen
import com.example.emploigo.ui.forgot.ResetPasswordScreen
import com.example.emploigo.ui.forgot.ResetPasswordViewModel
import com.example.emploigo.ui.history.HistoryRoute
import com.example.emploigo.ui.logbook.FavoritesRoute
import com.example.emploigo.ui.logbook.LogbookRoute
import com.example.emploigo.ui.login.LoginScreen
import com.example.emploigo.ui.map.MapScreen
import com.example.emploigo.ui.search.SearchRoute
import com.example.emploigo.ui.security.SecurityScreen
import com.example.emploigo.ui.security.password.ChangePasswordScreen
import com.example.emploigo.ui.settings.SettingsSheet
import com.example.emploigo.ui.theme.AppTheme
import kotlinx.coroutines.launch

@Composable
fun AppNavHost(appTheme: AppTheme, onToggleThemeMode: () -> Unit) {
    val navController = rememberNavController()
    val session = AppGraph.session
    val signedIn by session.signedIn.collectAsState()
    val scope = rememberCoroutineScope()
    // Session gardée (« Se souvenir de moi » ou compte tout juste créé) : on va droit à la carte.
    val startDestination = remember { if (session.signedIn.value) Routes.MAP else Routes.LOGIN }

    // Session terminée (déconnexion, jeton refusé, suppression demandée) : retour à la connexion,
    // depuis tout écran qui demande une session (design D6).
    LaunchedEffect(signedIn) {
        // Tout écran hors connexion, inscription et mot de passe oublié demande une session.
        if (!signedIn && !Routes.isPublic(navController.currentDestination?.route)) navController.goToLogin()
    }

    // Feuille 22 « Paramètres » : ouverte par l'onglet de la barre du bas, depuis n'importe quel écran.
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val route = navController.currentBackStackEntryAsState().value?.destination?.route
    // Barre du bas sur tous les écrans connectés. La carte la place elle-même, sous son volet.
    val showBar = signedIn && !Routes.isPublic(route) && route != Routes.MAP
    // Entrée « carte » de la pile : tant qu'elle existe, la carte reste dessinée sous les autres
    // écrans. Sans ça, elle était recréée (style et tuiles rechargés) à chaque retour.
    val backStack by navController.currentBackStack.collectAsState()
    val mapEntry = backStack.lastOrNull { it.destination.route == Routes.MAP }
    val onMap = route == Routes.MAP
    val openLogbook = { lat: Double?, lng: Double? ->
        // Onglet : on repart de la carte, pour ne pas empiler les carnets de bord.
        navController.navigate(Routes.logbook(lat, lng)) {
            popUpTo(Routes.MAP)
            launchSingleTop = true
        }
    }

    val openSearch = { lat: Double?, lng: Double? ->
        // Onglet : on repart de la carte, comme pour le carnet de bord.
        navController.navigate(Routes.search(lat, lng)) {
            popUpTo(Routes.MAP)
            launchSingleTop = true
        }
    }

    Box(Modifier.fillMaxSize()) {
    if (signedIn && mapEntry != null) {
        // Le ViewModel de la carte reste lié à son entrée : il disparaît à la déconnexion.
        CompositionLocalProvider(LocalViewModelStoreOwner provides mapEntry) {
            MapScreen(
                appTheme = appTheme,
                onToggleThemeMode = onToggleThemeMode,
                onOpenEstablishment = { siret, lat, lng ->
                    navController.navigate(Routes.establishment(siret, lat, lng)) { launchSingleTop = true }
                },
                onOpenLogbook = openLogbook,
                onOpenSearch = openSearch,
                onSettingsClick = { showSettings = true },
                visible = onMap,
            )
        }
    }
    // Un autre écran par-dessus : il capte tous les touchers, la carte dessous n'en reçoit aucun.
    Column(Modifier.fillMaxSize().then(if (onMap) Modifier else Modifier.blockTouches())) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            // Pas de fondu entre écrans : la carte (surface OpenGL) dessous clignotait pendant l'animation.
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
            // Barre affichée : c'est elle qui prend la place de la barre de navigation du système.
            modifier = Modifier.weight(1f).then(if (showBar) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier),
        ) {
            composable(Routes.LOGIN) {
                LoginScreen(
                    onSignedIn = { navController.goToMap() },
                    onSignup = { navController.navigate(Routes.SIGNUP) },
                    onGoogleProfileRequired = { registrationId -> navController.navigate(Routes.googleProfile(registrationId)) },
                    onForgotPassword = { navController.navigate(Routes.FORGOT) { launchSingleTop = true } },
                )
            }
            composable(Routes.FORGOT) {
                ForgotPasswordScreen(onBack = { navController.backToLogin() })
            }
            // Ouvert par le lien de l'e-mail, que l'app soit connectée ou non.
            composable(
                Routes.FORGOT_RESET,
                arguments = listOf(
                    navArgument(ResetPasswordViewModel.ARG_TOKEN) { type = NavType.StringType; nullable = true; defaultValue = null },
                ),
                deepLinks = listOf(navDeepLink { uriPattern = Routes.RESET_DEEP_LINK }),
            ) {
                ResetPasswordScreen(
                    onBack = { navController.backToLogin() },
                    // Les sessions sont fermées : connexion, qui confirme le changement.
                    onDone = { navController.goToLogin() },
                    onRequestNewLink = {
                        navController.navigate(Routes.FORGOT) {
                            popUpTo(Routes.FORGOT_RESET) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
            }
            signupGraph(navController, onSignedIn = { navController.goToMap() })
            // La carte est dessinée sous le NavHost (voir plus haut) : rien à afficher ici.
            composable(Routes.MAP) {}
            composable(Routes.APPEARANCE) {
                AppearanceRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.PROFILE) {
                ProfileRoute(appTheme = appTheme, onBack = { navController.popBackStack() })
            }
            composable(Routes.SECURITY) { entry ->
                val handle = entry.savedStateHandle
                val passwordChanged by handle.getStateFlow(PASSWORD_CHANGED_KEY, false).collectAsState()
                SecurityScreen(
                    onBack = { navController.popBackStack() },
                    onChangePassword = { navController.navigate(Routes.SECURITY_PASSWORD) },
                    passwordChanged = passwordChanged,
                    onPasswordChangedShown = { handle[PASSWORD_CHANGED_KEY] = false },
                )
            }
            composable(Routes.SECURITY_PASSWORD) {
                ChangePasswordScreen(
                    onBack = { navController.popBackStack() },
                    onDone = {
                        navController.previousBackStackEntry?.savedStateHandle?.set(PASSWORD_CHANGED_KEY, true)
                        navController.popBackStack()
                    },
                )
            }
            composable(Routes.LOGBOOK, arguments = positionArguments()) { entry ->
                val lat = entry.arguments?.getString(EstablishmentViewModel.ARG_LATITUDE)?.toDoubleOrNull()
                val lng = entry.arguments?.getString(EstablishmentViewModel.ARG_LONGITUDE)?.toDoubleOrNull()
                LogbookRoute(
                    viewModel = viewModel(),
                    onBack = { navController.navigateUp() },
                    onOpenFavorites = { navController.navigate(Routes.favorites(lat, lng)) { launchSingleTop = true } },
                )
            }
            composable(Routes.FAVORITES, arguments = positionArguments()) { entry ->
                val lat = entry.arguments?.getString(EstablishmentViewModel.ARG_LATITUDE)?.toDoubleOrNull()
                val lng = entry.arguments?.getString(EstablishmentViewModel.ARG_LONGITUDE)?.toDoubleOrNull()
                FavoritesRoute(
                    viewModel = viewModel(),
                    appTheme = appTheme,
                    onBack = { navController.navigateUp() },
                    onOpenEstablishment = { siret ->
                        navController.navigate(Routes.establishment(siret, lat, lng)) { launchSingleTop = true }
                    },
                )
            }
            composable(Routes.SEARCH, arguments = positionArguments()) { entry ->
                val lat = entry.arguments?.getString(EstablishmentViewModel.ARG_LATITUDE)?.toDoubleOrNull()
                val lng = entry.arguments?.getString(EstablishmentViewModel.ARG_LONGITUDE)?.toDoubleOrNull()
                SearchRoute(
                    historyViewModel = viewModel(),
                    searchViewModel = viewModel(),
                    appTheme = appTheme,
                    onBack = { navController.navigateUp() },
                    onOpenEstablishment = { siret ->
                        navController.navigate(Routes.establishment(siret, lat, lng)) { launchSingleTop = true }
                    },
                    onOpenFullHistory = { navController.navigate(Routes.history(lat, lng)) { launchSingleTop = true } },
                )
            }
            composable(Routes.HISTORY, arguments = positionArguments()) { entry ->
                val lat = entry.arguments?.getString(EstablishmentViewModel.ARG_LATITUDE)?.toDoubleOrNull()
                val lng = entry.arguments?.getString(EstablishmentViewModel.ARG_LONGITUDE)?.toDoubleOrNull()
                HistoryRoute(
                    viewModel = viewModel(),
                    appTheme = appTheme,
                    onBack = { navController.navigateUp() },
                    onOpenEstablishment = { siret ->
                        navController.navigate(Routes.establishment(siret, lat, lng)) { launchSingleTop = true }
                    },
                )
            }
            // Page entreprise empilée sur la carte : retour = la carte telle qu'on l'a laissée.
            composable(
                Routes.ESTABLISHMENT,
                arguments = listOf(
                    navArgument(EstablishmentViewModel.ARG_SIRET) { type = NavType.StringType },
                    navArgument(EstablishmentViewModel.ARG_LATITUDE) { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument(EstablishmentViewModel.ARG_LONGITUDE) { type = NavType.StringType; nullable = true; defaultValue = null },
                ),
            ) {
                EstablishmentRoute(viewModel = viewModel(), appTheme = appTheme, onBack = { navController.navigateUp() })
            }
        }
        if (showBar) {
            MapBottomBar(
                selected = bottomTabOf(route),
                onLogbook = { openLogbook(null, null) },
                // La carte est toujours au fond de la pile : on y revient en fermant les écrans au-dessus.
                onMap = { navController.popBackStack(Routes.MAP, inclusive = false) },
                onSearch = { openSearch(null, null) },
                onSettings = { showSettings = true },
            )
        }
    }
    }

    if (showSettings && signedIn) {
        SettingsSheet(
            onDismiss = { showSettings = false },
            onProfile = {
                showSettings = false
                navController.navigate(Routes.PROFILE) { launchSingleTop = true }
            },
            onAppearance = {
                showSettings = false
                navController.navigate(Routes.APPEARANCE) { launchSingleTop = true }
            },
            onSecurity = {
                showSettings = false
                navController.navigate(Routes.SECURITY) { launchSingleTop = true }
            },
            onLogout = {
                showSettings = false
                scope.launch { session.logout() }
            },
        )
    }
}

/** Onglet en couleur d'accent selon l'écran affiché. */
private fun bottomTabOf(route: String?): BottomTab? = when (route) {
    Routes.MAP -> BottomTab.MAP
    Routes.LOGBOOK, Routes.FAVORITES -> BottomTab.LOGBOOK
    Routes.SEARCH, Routes.HISTORY -> BottomTab.SEARCH
    Routes.APPEARANCE, Routes.PROFILE, Routes.SECURITY, Routes.SECURITY_PASSWORD -> BottomTab.SETTINGS
    else -> null
}

/** Rend la zone « touchable » : les touchers ne passent plus à ce qui est dessous (la carte). */
private fun Modifier.blockTouches() = pointerInput(Unit) {
    awaitPointerEventScope { while (true) awaitPointerEvent() }
}

/** lat / lng facultatifs : la position du jeune, seulement s'il l'a partagée sur la carte. */
private fun positionArguments() = listOf(
    navArgument(EstablishmentViewModel.ARG_LATITUDE) { type = NavType.StringType; nullable = true; defaultValue = null },
    navArgument(EstablishmentViewModel.ARG_LONGITUDE) { type = NavType.StringType; nullable = true; defaultValue = null },
)

/** Arrivée sur la carte : connexion et inscription sont retirées de la pile (retour = quitter l'app). */
private fun NavHostController.goToMap() = navigate(Routes.MAP) {
    popUpTo(graph.id) { inclusive = true }
}

private fun NavHostController.goToLogin() = navigate(Routes.LOGIN) {
    popUpTo(graph.id) { inclusive = true }
}

/**
 * Retour depuis le mot de passe oublié : l'écran d'en dessous (connexion, ou carte si le lien a été
 * ouvert avec une session). Rien dessous (lien ouvert app fermée) : la connexion.
 */
private fun NavHostController.backToLogin() {
    if (!popBackStack()) goToLogin()
}
