package com.example.emploigo

import android.app.Application
import com.example.emploigo.data.AppContainer

/**
 * Point d'entrée de l'application, créé par Android avant tout écran (déclaré dans
 * AndroidManifest.xml avec `android:name=".EmploiGoApplication"`).
 *
 * Il ne vit qu'une fois par lancement : c'est donc ici qu'on garde les objets partagés
 * par tous les écrans (le repository des entreprises), via [AppContainer].
 */
class EmploiGoApplication : Application() {
    /** `lazy` : le conteneur est créé au premier accès, pas au démarrage de l'app. */
    val container: AppContainer by lazy { AppContainer(this) }
}