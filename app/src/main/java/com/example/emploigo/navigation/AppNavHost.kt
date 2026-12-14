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
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.emploigo.AppGraph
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
        if (!signedIn && !Routes.isPublic(navController.currentDestination?.route)) navController.goToLogin()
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
    }
}

/** Arrivée sur la carte : connexion et inscription sont retirées de la pile (retour = quitter l'app). */
private fun NavHostController.goToMap() = navigate(Routes.MAP) {
    popUpTo(graph.id) { inclusive = true }
}

private fun NavHostController.goToLogin() = navigate(Routes.LOGIN) {
    popUpTo(graph.id) { inclusive = true }
}
