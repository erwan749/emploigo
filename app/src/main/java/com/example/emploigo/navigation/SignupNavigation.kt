package com.example.emploigo.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.navArgument
import com.example.emploigo.ui.signup.AvatarPickerScreen
import com.example.emploigo.ui.signup.SignupCodeScreen
import com.example.emploigo.ui.signup.SignupCredentialsScreen
import com.example.emploigo.ui.signup.SignupEffect
import com.example.emploigo.ui.signup.SignupIntent
import com.example.emploigo.ui.signup.SignupProfileScreen
import com.example.emploigo.ui.signup.SignupUiState
import com.example.emploigo.ui.signup.SignupViewModel

/** Les écrans 06 → 07 → 08 ↔ 09, qui partagent le SignupViewModel du graphe « signup ». */
fun NavGraphBuilder.signupGraph(navController: NavHostController, onSignedIn: () -> Unit) {
    navigation(startDestination = Routes.SIGNUP_CREDENTIALS, route = Routes.SIGNUP) {
        composable(Routes.SIGNUP_CREDENTIALS) { entry ->
            SignupDestination(entry, navController, onSignedIn) { state, onIntent ->
                SignupCredentialsScreen(state, onIntent, onBack = { navController.popBackStack() }, onLogin = { navController.popBackStack(Routes.LOGIN, inclusive = false) })
            }
        }
        composable(Routes.SIGNUP_CODE) { entry ->
            SignupDestination(entry, navController, onSignedIn) { state, onIntent ->
                SignupCodeScreen(state, onIntent, onBack = { navController.popBackStack() })
            }
        }
        composable(
            Routes.SIGNUP_PROFILE,
            arguments = listOf(navArgument("registrationId") { type = NavType.StringType; nullable = true; defaultValue = null }),
        ) { entry ->
            val googleRegistration = entry.arguments?.getString("registrationId")
            SignupDestination(entry, navController, onSignedIn) { state, onIntent ->
                LaunchedEffect(googleRegistration) {
                    if (googleRegistration != null) onIntent(SignupIntent.StartFromGoogle(googleRegistration))
                }
                SignupProfileScreen(state, onIntent, onBack = { navController.popBackStack() })
            }
        }
        composable(Routes.SIGNUP_AVATAR) { entry ->
            SignupDestination(entry, navController, onSignedIn) { state, onIntent ->
                AvatarPickerScreen(state, onIntent, onBack = { navController.popBackStack() })
            }
        }
    }
}

/**
 * Récupère le ViewModel partagé (porté par l'entrée du graphe « signup ») et n'écoute ses effets
 * que lorsque cet écran est au premier plan : pendant une transition, deux écrans du parcours sont
 * affichés en même temps, un seul doit naviguer.
 */
@Composable
private fun SignupDestination(
    entry: NavBackStackEntry,
    navController: NavHostController,
    onSignedIn: () -> Unit,
    content: @Composable (SignupUiState, (SignupIntent) -> Unit) -> Unit,
) {
    val graphEntry = remember(entry) { navController.getBackStackEntry(Routes.SIGNUP) }
    val viewModel: SignupViewModel = viewModel(graphEntry)
    val state by viewModel.state.collectAsState()
    LaunchedEffect(viewModel, entry) {
        entry.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.effects.collect { effect ->
                when (effect) {
                    SignupEffect.GoToCode -> navController.navigate(Routes.SIGNUP_CODE)
                    SignupEffect.GoToProfile -> navController.navigate(Routes.SIGNUP_PROFILE_BASE)
                    SignupEffect.GoToAvatarPicker -> navController.navigate(Routes.SIGNUP_AVATAR)
                    SignupEffect.BackToProfile -> navController.popBackStack()
                    SignupEffect.BackToCredentials -> {
                        if (!navController.popBackStack(Routes.SIGNUP_CREDENTIALS, inclusive = false)) {
                            navController.navigate(Routes.SIGNUP_CREDENTIALS) { popUpTo(Routes.SIGNUP) { inclusive = false } }
                        }
                    }
                    SignupEffect.GoToMap -> onSignedIn()
                }
            }
        }
    }
    content(state, viewModel::onIntent)
}
