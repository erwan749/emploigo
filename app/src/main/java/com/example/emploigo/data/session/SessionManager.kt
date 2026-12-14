package com.example.emploigo.data.session

import com.example.emploigo.data.auth.AuthApi
import com.example.emploigo.data.auth.SessionResponse
import com.example.emploigo.domain.account.SessionEndNotice
import com.example.emploigo.domain.account.SessionEndNotices
import io.ktor.client.plugins.ResponseException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * La session de l'utilisateur, partagée par toute l'app.
 *
 * - Jeton d'accès (JWT, courte durée) : en mémoire seulement.
 * - Jeton de rafraîchissement (30 jours) : dans [SessionStore] si « Se souvenir de moi » est coché,
 *   sinon en mémoire (la session s'arrête quand l'app est tuée).
 * - [signedIn] : l'interface l'observe ; passer à false renvoie à l'écran de connexion.
 */
class SessionManager(
    private val persistentStore: SessionStore,
    private val authApi: AuthApi,
) : SessionEndNotices {
    @Volatile
    private var pendingNotice: SessionEndNotice? = null
    private val memoryStore = MemorySessionStore()
    private var store: SessionStore = persistentStore
    private var accessToken: String? = null
    private val refreshLock = Mutex()

    private val _signedIn = MutableStateFlow(persistentStore.readRefreshToken() != null)
    val signedIn: StateFlow<Boolean> = _signedIn.asStateFlow()

    /** Après connexion ou création de compte. */
    fun open(session: SessionResponse, remember: Boolean) {
        persistentStore.clear()
        memoryStore.clear()
        store = if (remember) persistentStore else memoryStore
        store.saveRefreshToken(session.refreshToken)
        accessToken = session.accessToken
        _signedIn.value = true
    }

    /** Le jeton d'accès à envoyer ; renouvelé d'abord s'il n'y en a pas encore (lancement de l'app). */
    suspend fun accessToken(): String? = accessToken ?: refresh(rejected = null)

    /**
     * Renouvelle la paire de jetons (`POST /api/auth/refresh`). [rejected] est le jeton d'accès
     * refusé par le serveur : si un autre appel l'a déjà remplacé, on garde le nouveau sans
     * rappeler le serveur (deux appels en parallèle ne consomment pas deux fois le même jeton).
     * Renvoie null et ferme la session si le serveur refuse le jeton de rafraîchissement.
     */
    suspend fun refresh(rejected: String?): String? = refreshLock.withLock {
        accessToken?.let { if (it != rejected) return it }
        val refreshToken = store.readRefreshToken() ?: return null.also { end() }
        try {
            val session = authApi.refresh(refreshToken)
            store.saveRefreshToken(session.refreshToken)
            accessToken = session.accessToken
            session.accessToken
        } catch (e: ResponseException) {
            // 401 : jeton expiré, révoqué ou réutilisé → reconnexion. Autre erreur : on réessaiera.
            if (e.response.status == HttpStatusCode.Unauthorized) end()
            null
        }
    }

    /**
     * Nouvelle session renvoyée par l'API pour cet appareil (changement de mot de passe) : elle
     * remplace l'ancienne dans le **même** stockage, sans changer le choix « Se souvenir de moi ».
     */
    fun replace(session: SessionResponse) {
        store.saveRefreshToken(session.refreshToken)
        accessToken = session.accessToken
        _signedIn.value = true
    }

    /** « Se déconnecter » : révoque la session côté serveur (au mieux), puis l'oublie ici. */
    suspend fun logout() {
        val refreshToken = store.readRefreshToken()
        end()
        if (refreshToken != null) runCatching { authApi.logout(refreshToken) }
    }

    /**
     * Fin de session décidée par le serveur (demande de suppression : toutes les sessions sont
     * déjà révoquées) : efface tout le stockage local, sans appel, et garde [notice] pour
     * l'écran de connexion. La notice est posée avant que [signedIn] passe à false.
     */
    fun endLocally(notice: SessionEndNotice) {
        pendingNotice = notice
        end()
    }

    /** Le message de fin de session, rendu une seule fois. */
    override fun consumeNotice(): SessionEndNotice? = pendingNotice.also { pendingNotice = null }

    private fun end() {
        accessToken = null
        persistentStore.clear()
        memoryStore.clear()
        store = persistentStore
        _signedIn.value = false
    }
}
