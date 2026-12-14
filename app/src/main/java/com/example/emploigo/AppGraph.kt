package com.example.emploigo

import android.content.Context
import com.example.emploigo.data.EstablishmentRepository
import com.example.emploigo.data.auth.AuthApi
import com.example.emploigo.data.auth.AuthRepository
import com.example.emploigo.data.filters.FiltersStore
import com.example.emploigo.data.filters.PrefsFiltersStore
import com.example.emploigo.data.session.KeystoreSessionStore
import com.example.emploigo.data.session.SessionManager

/**
 * Les objets partagés par toute l'app, créés une fois au démarrage ([EmploiGoApp]).
 * Un simple « conteneur » à la main : pas besoin d'une bibliothèque d'injection pour 4 objets.
 */
object AppGraph {
    lateinit var session: SessionManager
        private set
    lateinit var auth: AuthRepository
        private set
    lateinit var establishments: EstablishmentRepository
        private set
    /** Filtres de la carte, gardés sur l'appareil (US #33). */
    lateinit var filters: FiltersStore
        private set

    fun init(context: Context) {
        val authApi = AuthApi()
        session = SessionManager(KeystoreSessionStore(context), authApi)
        auth = AuthRepository(authApi, session)
        establishments = EstablishmentRepository()
        filters = PrefsFiltersStore(context)
    }
}
