package com.example.emploigo.ui.forgot

import com.example.emploigo.domain.account.PasswordPolicy
import com.example.emploigo.domain.account.PasswordPolicy.PasswordCriterion
import com.example.emploigo.ui.auth.AuthMessage

/** Pourquoi le lien reçu par e-mail ne peut plus servir : il faut en demander un nouveau. */
enum class LinkProblem { INVALID, EXPIRED, USED }

/**
 * Écran « Nouveau mot de passe », ouvert par le lien de l'e-mail : état, intentions et effets (MVI).
 * Les mots de passe et le jeton du lien ne quittent pas cet état.
 */
data class ResetPasswordUiState(
    val password: String = "",
    val confirmation: String = "",
    val confirmationTouched: Boolean = false,
    /** Erreur sous « Nouveau mot de passe » (trop faible selon l'API). */
    val passwordError: AuthMessage? = null,
    /** Bannière en haut du formulaire : hors ligne, serveur. */
    val banner: AuthMessage? = null,
    /** Lien inutilisable : le formulaire laisse la place au bouton « Demander un nouveau lien ». */
    val linkProblem: LinkProblem? = null,
    val loading: Boolean = false,
) {
    val passwordMet: Set<PasswordCriterion> get() = PasswordPolicy.passwordMet(password)
    val confirmationMismatch get() = confirmationTouched && confirmation.isNotEmpty() && confirmation != password
    val canSubmit get() = PasswordPolicy.passwordValid(password) && confirmation == password && !loading && linkProblem == null

    override fun toString() =
        "ResetPasswordUiState(loading=$loading, linkProblem=$linkProblem, passwordError=$passwordError, banner=$banner)"
}

sealed interface ResetPasswordIntent {
    data class PasswordChanged(val value: String) : ResetPasswordIntent
    data class ConfirmationChanged(val value: String) : ResetPasswordIntent
    data object ConfirmationLeft : ResetPasswordIntent
    data object Submit : ResetPasswordIntent
    data object NewLinkClicked : ResetPasswordIntent
}

sealed interface ResetPasswordEffect {
    /** Mot de passe changé : écran de connexion, qui le confirme. */
    data object Done : ResetPasswordEffect

    /** Lien expiré, déjà utilisé ou invalide : écran 05 pour en demander un autre. */
    data object RequestNewLink : ResetPasswordEffect
}
