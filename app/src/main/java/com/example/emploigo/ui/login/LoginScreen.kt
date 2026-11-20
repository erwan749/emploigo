package com.example.emploigo.ui.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material3.Text
import androidx.compose.ui.tooling.preview.Preview
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme

@Preview
@Composable
fun LoginScreen (
    appTheme: AppTheme,
    onThemeChange: (AppTheme) -> Unit,
    onLoginClick: () -> Unit){
    Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()){
        Text("Login")
        Button(onClick = onLoginClick) {
            Text("Se connecter")
        }
    }
}

@Preview
@Composable
private fun LoginScreenPreview() {
    EmploiGoTheme{
        LoginScreen(
            appTheme = AppTheme.ML_SOMBRE,
            onThemeChange = {},
            {})
    }
}