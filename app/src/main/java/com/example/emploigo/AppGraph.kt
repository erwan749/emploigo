package com.example.emploigo

import android.content.Context
import com.example.emploigo.data.account.AccountApi
import com.example.emploigo.data.account.AccountRepositoryImpl
import com.example.emploigo.data.auth.AuthApi
import com.example.emploigo.data.auth.AuthRepository
import com.example.emploigo.data.remote.client
import com.example.emploigo.data.session.KeystoreSessionStore
import com.example.emploigo.data.session.SessionManager
import com.example.emploigo.domain.account.ChangePassword
import com.example.emploigo.domain.account.PasswordLockState
import com.example.emploigo.domain.account.RequestAccountDeletion
import com.example.emploigo.domain.account.SessionEndNotices

/**
 * Les objets partagés par toute l'app, créés une fois au démarrage ([EmploiGoApp]).
 * Un simple « conteneur » à la main : pas besoin d'une bibliothèque d'injection pour si peu d'objets.
 * Les ViewModels les reçoivent par leur constructeur (valeurs par défaut lues ici).
 */
object AppGraph {
    lateinit var session: SessionManager
        private set
    lateinit var auth: AuthRepository
        private set

    /** Sécurité du compte (US 31) : le reste de l'app ne voit que ces cas d'usage du domain. */
    lateinit var changePassword: ChangePassword
        private set
    lateinit var requestAccountDeletion: RequestAccountDeletion
        private set
    val sessionNotices: SessionEndNotices get() = session

    /** Blocage du changement de mot de passe, gardé tant que l'app vit (design D4). */
    val passwordLock = PasswordLockState()

    fun init(context: Context) {
        val authApi = AuthApi()
        session = SessionManager(KeystoreSessionStore(context), authApi)
        auth = AuthRepository(authApi, session)
        val account = AccountRepositoryImpl(AccountApi(client, session), session)
        changePassword = ChangePassword(account)
        requestAccountDeletion = RequestAccountDeletion(account)
    }
}
