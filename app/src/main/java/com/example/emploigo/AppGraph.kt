package com.example.emploigo

import android.content.Context
import com.example.emploigo.data.EstablishmentRepository
import com.example.emploigo.data.account.AccountApi
import com.example.emploigo.data.account.ProfileRepository
import com.example.emploigo.data.account.ProfileSource
import com.example.emploigo.data.accessibility.AccessibilityRepository
import com.example.emploigo.data.accessibility.PrefsAccessibilityStore
import com.example.emploigo.data.theme.PrefsThemeStore
import com.example.emploigo.data.theme.ThemeRepository
import com.example.emploigo.data.account.AccountRepositoryImpl
import com.example.emploigo.data.auth.AuthApi
import com.example.emploigo.data.auth.AuthRepository
import com.example.emploigo.data.auth.PasswordResetRepositoryImpl
import com.example.emploigo.data.filters.FiltersStore
import com.example.emploigo.data.filters.PrefsFiltersStore
import com.example.emploigo.data.remote.client
import com.example.emploigo.data.session.KeystoreSessionStore
import com.example.emploigo.data.session.SessionManager
import com.example.emploigo.domain.account.ChangePassword
import com.example.emploigo.domain.account.PasswordLockState
import com.example.emploigo.domain.account.RequestAccountDeletion
import com.example.emploigo.domain.account.RequestPasswordResetLink
import com.example.emploigo.domain.account.ResetPassword
import com.example.emploigo.domain.account.SessionEndNotices
import com.example.emploigo.data.history.HistoryApi
import com.example.emploigo.data.history.HistoryRepositoryImpl
import com.example.emploigo.domain.history.HistoryRepository
import com.example.emploigo.data.search.CompanySearchImpl
import com.example.emploigo.data.remote.EstablishmentApi
import com.example.emploigo.domain.search.CompanySearch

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
    /** Thème de l'app (famille et mode clair / sombre), gardé sur l'appareil. */
    lateinit var theme: ThemeRepository
    lateinit var accessibility: AccessibilityRepository
        private set
    /** Pseudo et avatar du compte, pour l'écran Paramètres. */
    lateinit var profile: ProfileSource
        private set
    /** Filtres de la carte, gardés sur l'appareil (US #33). */
    lateinit var filters: FiltersStore
        private set

    /** Sécurité du compte (US 31) : le reste de l'app ne voit que ces cas d'usage du domain. */
    lateinit var changePassword: ChangePassword
        private set
    lateinit var requestAccountDeletion: RequestAccountDeletion
        private set
    /** Mot de passe oublié (US 76) : demande du lien (écran 05), puis nouveau mot de passe. */
    lateinit var requestPasswordResetLink: RequestPasswordResetLink
        private set
    lateinit var resetPassword: ResetPassword
        private set
    /** Recherche d'entreprises de l'écran 23 (US 77). */
    lateinit var companySearch: CompanySearch
        private set
    /** Historique des entreprises consultées (US 77). */
    lateinit var history: HistoryRepository
        private set
    /** Sans [init] (tests unitaires qui créent l'écran de connexion à la main), aucun message à montrer. */
    val sessionNotices: SessionEndNotices
        get() = if (::session.isInitialized) session else SessionEndNotices { null }

    /** Blocage du changement de mot de passe, gardé tant que l'app vit (design D4). */
    val passwordLock = PasswordLockState()

    fun init(context: Context) {
        val authApi = AuthApi()
        session = SessionManager(KeystoreSessionStore(context), authApi)
        auth = AuthRepository(authApi, session)
        establishments = EstablishmentRepository()
        filters = PrefsFiltersStore(context)
        theme = ThemeRepository(PrefsThemeStore(context))
        accessibility = AccessibilityRepository(PrefsAccessibilityStore(context))
        profile = ProfileRepository(client, session)
        val account = AccountRepositoryImpl(AccountApi(client, session), session)
        changePassword = ChangePassword(account)
        requestAccountDeletion = RequestAccountDeletion(account)
        val passwordReset = PasswordResetRepositoryImpl(authApi, session)
        requestPasswordResetLink = RequestPasswordResetLink(passwordReset)
        resetPassword = ResetPassword(passwordReset)
        history = HistoryRepositoryImpl(HistoryApi(client, session))
        companySearch = CompanySearchImpl(EstablishmentApi(session))
    }
}
