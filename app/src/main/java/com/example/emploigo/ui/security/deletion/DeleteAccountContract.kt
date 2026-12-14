package com.example.emploigo.ui.security.deletion

import com.example.emploigo.ui.auth.AuthMessage
import java.time.LocalDate

/** Feuille 21 bis « Supprimer ton compte ? » : état, intentions et effets (MVI). */
data class DeleteAccountUiState(
    val password: String = "",
    val acknowledged: Boolean = false,
    val loading: Boolean = false,
    /** Sous le champ : « Mot de passe incorrect ». */
    val passwordError: AuthMessage? = null,
    /** Hors ligne, serveur : rien n'est enregistré, la saisie reste. */
    val banner: AuthMessage? = null,
) {
    val canSubmit get() = password.isNotEmpty() && acknowledged && !loading

    override fun toString() =
        "DeleteAccountUiState(acknowledged=$acknowledged, loading=$loading, passwordError=$passwordError, banner=$banner)"
}

sealed interface DeleteAccountIntent {
    data class PasswordChanged(val value: String) : DeleteAccountIntent
    data class AcknowledgedChanged(val value: Boolean) : DeleteAccountIntent
    data object Submit : DeleteAccountIntent
    /** Feuille fermée par « Annuler » : la saisie est oubliée (sauf pendant l'envoi). */
    data object Cancel : DeleteAccountIntent
}

sealed interface DeleteAccountEffect {
    /** Demande enregistrée : la session est déjà fermée, l'app passe à la connexion. */
    data class Scheduled(val erasureDate: LocalDate) : DeleteAccountEffect
}
