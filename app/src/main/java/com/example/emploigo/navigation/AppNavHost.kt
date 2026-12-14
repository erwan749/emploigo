package com.example.emploigo.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.emploigo.AppGraph
import com.example.emploigo.ui.login.LoginScreen
import com.example.emploigo.ui.map.MapScreen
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

    // Session terminée (déconnexion, jeton de rafraîchissement refusé) : retour à la connexion.
    LaunchedEffect(signedIn) {
        if (!signedIn && navController.currentDestination?.route == Routes.MAP) navController.goToLogin()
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
            MapScreen(
                appTheme = appTheme,
                onThemeChange = onThemeChange,
                onLogoutClick = { scope.launch { session.logout() } },
            )
        }
    }
}

/** Arrivée sur la carte : connexion et inscription sont retirées de la pile (retour = quitter l'app). */
private fun NavHostController.goToMap() = navigate(Routes.MAP) {
    popUpTo(graph.id) { inclusive = true }
}

private fun NavHostController.goToLogin() = navigate(Routes.LOGIN) {
    popUpTo(graph.id) { inclusive = true }
}
