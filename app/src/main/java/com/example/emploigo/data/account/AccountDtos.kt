package com.example.emploigo.data.account

import kotlinx.serialization.Serializable

// Corps des requêtes et réponses de /api/me (voir openapi/openapi.yaml de l'API).
// Les mots de passe sont masqués dans toString() : un log ou un message d'erreur ne les montre jamais.

private const val HIDDEN = "***"

@Serializable
data class ChangePasswordRequest(
    val currentPassword: String,
    val password: String,
    val confirmation: String,
) {
    override fun toString() = "ChangePasswordRequest(currentPassword=$HIDDEN, password=$HIDDEN, confirmation=$HIDDEN)"
}

@Serializable
data class DeleteAccountRequest(val password: String) {
    override fun toString() = "DeleteAccountRequest(password=$HIDDEN)"
}

/** Réponse `202` de `DELETE /api/me` (contrat de la tâche AB#73) : date ISO 8601 de l'effacement définitif. */
@Serializable
data class DeletionScheduledResponse(val erasureScheduledAt: String)
