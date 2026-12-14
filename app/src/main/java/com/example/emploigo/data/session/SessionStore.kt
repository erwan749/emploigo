package com.example.emploigo.data.session

import android.content.Context
import androidx.core.content.edit

/**
 * Où vit le jeton de rafraîchissement entre deux lancements de l'app : un fichier de
 * préférences privé, jeton chiffré par [TokenCipher]. Le jeton d'accès, lui, reste en mémoire.
 * Le fichier est exclu des sauvegardes (res/xml/backup_rules.xml et data_extraction_rules.xml).
 */
interface SessionStore {
    fun readRefreshToken(): String?
    fun saveRefreshToken(token: String)
    fun clear()
}

class KeystoreSessionStore(context: Context) : SessionStore {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override fun readRefreshToken(): String? = prefs.getString(KEY, null)?.let(TokenCipher::decrypt)

    override fun saveRefreshToken(token: String) = prefs.edit { putString(KEY, TokenCipher.encrypt(token)) }

    override fun clear() = prefs.edit { remove(KEY) }

    companion object {
        const val FILE = "session"
        private const val KEY = "refresh_token"
    }
}

/** Session non gardée (« Se souvenir de moi » décoché) ou tests : rien n'est écrit sur le disque. */
class MemorySessionStore : SessionStore {
    private var token: String? = null
    override fun readRefreshToken() = token
    override fun saveRefreshToken(token: String) { this.token = token }
    override fun clear() { token = null }
}
