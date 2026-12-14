package com.example.emploigo.ui.security.password

import com.example.emploigo.domain.account.PasswordPolicy
import com.example.emploigo.domain.account.PasswordPolicy.PasswordCriterion
import com.example.emploigo.ui.auth.AuthMessage
import java.time.Instant

/** Écran 21 ter « Mot de passe » : état, intentions et effets (MVI). Les mots de passe ne quittent pas cet état. */
data class ChangePasswordUiState(
    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmation: String = "",
    val confirmationTouched: Boolean = false,
    /** Erreur rendue par l'API sous « Mot de passe actuel » (mot de passe faux, essais restants). */
    val currentError: AuthMessage? = null,
    /** Erreur rendue par l'API sous « Nouveau mot de passe » (identique, trop faible). */
    val newError: AuthMessage? = null,
    val loading: Boolean = false,
    /** Fin du blocage après 3 échecs ; null si la saisie est permise. */
    val lockedUntil: Instant? = null,
    /** Bannière en haut du formulaire : blocage, hors ligne, serveur. */
    val banner: AuthMessage? = null,
) {
    val passwordMet: Set<PasswordCriterion> get() = PasswordPolicy.passwordMet(newPassword)
    val confirmationMismatch get() = confirmationTouched && confirmation.isNotEmpty() && confirmation != newPassword
    val locked get() = lockedUntil != null
    val canSubmit
        get() = currentPassword.isNotEmpty() && PasswordPolicy.passwordValid(newPassword) &&
            confirmation == newPassword && !loading && !locked

    /** Les mots de passe n'apparaissent jamais dans un log, même par accident. */
    override fun toString() =
        "ChangePasswordUiState(loading=$loading, lockedUntil=$lockedUntil, currentError=$currentError, newError=$newError, banner=$banner)"
}

sealed interface ChangePasswordIntent {
    data class CurrentChanged(val value: String) : ChangePasswordIntent
    data class NewChanged(val value: String) : ChangePasswordIntent
    data class ConfirmationChanged(val value: String) : ChangePasswordIntent
    data object ConfirmationLeft : ChangePasswordIntent
    data object Submit : ChangePasswordIntent
}

sealed interface ChangePasswordEffect {
    /** Mot de passe changé : retour à l'écran 21, qui affiche la confirmation. */
    data object Done : ChangePasswordEffect
}
