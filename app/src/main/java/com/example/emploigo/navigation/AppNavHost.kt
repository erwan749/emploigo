package com.example.emploigo.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.emploigo.ui.company.CompanyDetailScreen
import com.example.emploigo.ui.companylist.CompanyListScreen
import com.example.emploigo.ui.login.LoginScreen
import com.example.emploigo.ui.map.MapScreen
import com.example.emploigo.ui.theme.AppTheme

/**
 * Graphe de navigation : associe chaque route de [Routes] à son écran.
 *
 * Les écrans ne connaissent pas le NavController : ils reçoivent des callbacks (`onBackClick`...)
 * et c'est ici qu'on décide où ils mènent. Ils restent ainsi testables et prévisualisables.
 */
@Composable
fun AppNavHost(
    appTheme: AppTheme,
    onThemeChange: (AppTheme) -> Unit,
) {
    // Garde la pile des écrans ouverts (l'historique du bouton retour).
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.LOGIN) {
        composable(Routes.LOGIN) {
            LoginScreen(
                appTheme = appTheme,
                onThemeChange = onThemeChange,
                onLoginClick = {
                    // popUpTo inclusive : la connexion sort de la pile, le retour depuis la carte quitte l'app.
                    navController.navigate(Routes.MAP) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.MAP) {
            MapScreen(
                appTheme = appTheme,
                onThemeChange = onThemeChange,
                onLogoutClick = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.MAP) { inclusive = true }
                    }
                },
                // Provisoire : la liste remplace les marqueurs de la carte tant qu'ils n'existent pas.
                onCompanyListClick = { navController.navigate(Routes.COMPANY_LIST) { launchSingleTop = true } },
            )
        }

        // Liste provisoire des entreprises : un clic ouvre la fiche.
        composable(Routes.COMPANY_LIST) {
            CompanyListScreen(
                onCompanyClick = { companyId -> navController.openCompany(companyId) },
                onBackClick = { navController.popBackStack() },
            )
        }

        // Fiche d'informations de l'entreprise. L'identifiant est lu par le ViewModel (SavedStateHandle).
        // Pour l'ouvrir (carte, liste, favoris) : navController.openCompany(id), voir en bas du fichier.
        composable(
            route = Routes.COMPANY_DETAIL,
            // Déclare l'argument {companyId} de la route ; Navigation le range dans le SavedStateHandle.
            arguments = listOf(navArgument(Routes.COMPANY_ID_ARG) { type = NavType.StringType }),
        ) {
            CompanyDetailScreen(
                // L'écran précédent reste dans la pile : on le retrouve tel qu'on l'a laissé.
                onBackClick = { navController.popBackStack() },
            )
        }
    }
}

/**
 * Ouvre la fiche d'une entreprise. À brancher sur les clics de la carte, de la liste et des favoris.
 * `launchSingleTop` : un double tap n'empile pas deux fiches.
 */
fun NavController.openCompany(companyId: String) {
    navigate(Routes.companyDetail(companyId)) {
        launchSingleTop = true
    }
}
