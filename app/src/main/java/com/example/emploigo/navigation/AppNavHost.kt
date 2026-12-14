package com.example.emploigo.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.emploigo.AppGraph
import com.example.emploigo.ui.establishment.EstablishmentRoute
import com.example.emploigo.ui.establishment.EstablishmentViewModel
import com.example.emploigo.ui.logbook.FavoritesRoute
import com.example.emploigo.ui.logbook.LogbookRoute
import com.example.emploigo.ui.login.LoginScreen
import com.example.emploigo.ui.map.MapScreen
import com.example.emploigo.ui.security.SecurityScreen
import com.example.emploigo.ui.security.password.ChangePasswordScreen
import com.example.emploigo.ui.settings.SettingsSheet
import com.example.emploigo.ui.theme.AppTheme
import kotlinx.coroutines.launch

@Composable
fun AppNavHost(appTheme: AppTheme,
               onThemeChange: (AppTheme) -> Unit,
){
    val navController = rememberNavController()
    val session = AppGraph.session
    val signedIn by session.signedIn.collectAsState()
    val scope = rememberCoroutineScope()
    // Session gardée (« Se souvenir de moi » ou compte tout juste créé) : on va droit à la carte.
    val startDestination = remember { if (session.signedIn.value) Routes.MAP else Routes.LOGIN }

    // Session terminée (déconnexion, jeton refusé, suppression demandée) : retour à la connexion,
    // depuis tout écran qui demande une session (design D6).
    LaunchedEffect(signedIn) {
        // Tout écran hors connexion et inscription demande une session.
        val route = navController.currentDestination?.route
        val public = route == null || route == Routes.LOGIN || route.startsWith(Routes.SIGNUP)
        if (!signedIn && !public) navController.goToLogin()
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.LOGIN) {
            LoginScreen(
                onSignedIn = { navController.goToMap() },
                onSignup = { navController.navigate(Routes.SIGNUP) },
                onGoogleProfileRequired = { registrationId -> navController.navigate(Routes.googleProfile(registrationId)) },
            )
        }
        signupGraph(navController, onSignedIn = { navController.goToMap() })
        composable(Routes.MAP) {
            var showSettings by rememberSaveable { mutableStateOf(false) }
            MapScreen(
                appTheme = appTheme,
                onThemeChange = onThemeChange,
                onLogoutClick = { scope.launch { session.logout() } },
                onOpenEstablishment = { siret, lat, lng ->
                    navController.navigate(Routes.establishment(siret, lat, lng)) { launchSingleTop = true }
                },
                onOpenLogbook = { lat, lng -> navController.navigate(Routes.logbook(lat, lng)) { launchSingleTop = true } },
                onSettingsClick = { showSettings = true },
            )
            if (showSettings) {
                SettingsSheet(
                    onDismiss = { showSettings = false },
                    onSecurity = {
                        showSettings = false
                        navController.navigate(Routes.SECURITY)
                    },
                    onLogout = {
                        showSettings = false
                        scope.launch { session.logout() }
                    },
                )
            }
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
