package com.example.emploigo

import android.content.Context
import com.example.emploigo.data.auth.AuthApi
import com.example.emploigo.data.auth.AuthRepository
import com.example.emploigo.data.session.KeystoreSessionStore
import com.example.emploigo.data.session.SessionManager

/**
 * Les objets partagés par toute l'app, créés une fois au démarrage ([EmploiGoApp]).
 * Un simple « conteneur » à la main : pas besoin d'une bibliothèque d'injection pour 3 objets.
 */
object AppGraph {
    lateinit var session: SessionManager
        private set
    lateinit var auth: AuthRepository
        private set

    fun init(context: Context) {
        val authApi = AuthApi()
        session = SessionManager(KeystoreSessionStore(context), authApi)
        auth = AuthRepository(authApi, session)
    }
}
