package com.example.emploigo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.emploigo.navigation.AppNavHost
import com.example.emploigo.ui.theme.EmploiGoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Thème gardé sur l'appareil (V2 sombre par défaut) ; l'en-tête bascule clair / sombre.
            val appTheme by AppGraph.theme.theme.collectAsState()
            val accessibility by AppGraph.accessibility.settings.collectAsState()
            EmploiGoTheme(appTheme = appTheme, accessibility = accessibility) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppNavHost(appTheme = appTheme, onToggleThemeMode = AppGraph.theme::toggleMode)
                }
            }
        }
    }
}