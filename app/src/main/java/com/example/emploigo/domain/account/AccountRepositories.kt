package com.example.emploigo.domain.account

import java.time.Instant

/**
 * Changement du mot de passe du compte connecté. Toute implémentation (API, fake de test) rend les
 * mêmes résultats pour les mêmes situations, erreurs comprises (principe L).
 */
fun interface PasswordChangeRepository {
    suspend fun changePassword(currentPassword: String, newPassword: String, confirmation: String): PasswordChangeResult
}

/** Demande de suppression du compte connecté, effective 10 jours plus tard côté serveur. */
fun interface AccountDeletionRepository {
    suspend fun requestDeletion(password: String): DeletionResult
}

/** Le message de fin de session à lire une seule fois par l'écran de connexion. */
fun interface SessionEndNotices {
    fun consumeNotice(): SessionEndNotice?
}

/**
 * Blocage en cours du changement de mot de passe, gardé tant que l'app vit : quitter puis rouvrir
 * l'écran 21 ter ne le lève pas. Après un redémarrage, le prochain envoi le rétablit (`429`).
 */
class PasswordLockState {
    @Volatile
    var until: Instant? = null
        private set

    fun lockUntil(instant: Instant) {
        until = instant
    }

    fun clear() {
        until = null
    }

    /** L'heure de fin si le blocage dure encore à [now], sinon null (et le blocage est levé). */
    fun activeAt(now: Instant): Instant? {
        val end = until ?: return null
        return if (end.isAfter(now)) end else null.also { clear() }
    }
}
