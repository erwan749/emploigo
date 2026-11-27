package com.example.emploigo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.emploigo.navigation.AppNavHost
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme

/**
 * Seule activité de l'app : elle pose le thème, une surface de fond et le graphe de navigation.
 * Les écrans eux-mêmes sont dans `ui/` et sont choisis par [AppNavHost].
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge() // l'app dessine aussi sous la barre d'état et la barre de navigation
        setContent {
            // Thème choisi par l'utilisateur. rememberSaveable : il survit à une rotation de l'écran.
            var appTheme by rememberSaveable { mutableStateOf(AppTheme.V2_SOMBRE) }
            EmploiGoTheme(appTheme = appTheme) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppNavHost(appTheme = appTheme, onThemeChange = { appTheme = it })
                }
            }
        }
    }
}