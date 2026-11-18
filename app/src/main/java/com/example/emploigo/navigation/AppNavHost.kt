package com.example.emploigo.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.emploigo.ui.map.MapScreen
import com.example.emploigo.ui.login.LoginScreen
import com.example.emploigo.ui.theme.AppTheme

@Composable
fun AppNavHost(appTheme: AppTheme,
               onThemeChange: (AppTheme) -> Unit,
){
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.LOGIN) {
        composable(Routes.LOGIN) {
            LoginScreen(
                appTheme = appTheme,
                onThemeChange = onThemeChange,
                onLoginClick = {
                navController.navigate(Routes.MAP) {
                    popUpTo(Routes.LOGIN) { inclusive = true }
                }
            })
        }
        composable(Routes.MAP) {
            MapScreen(
                appTheme = appTheme,
                onThemeChange = onThemeChange,
                onLogoutClick = {
                navController.navigate(Routes.LOGIN){
                    popUpTo(Routes.MAP) { inclusive = true }
                }
            })
        }
    }
}