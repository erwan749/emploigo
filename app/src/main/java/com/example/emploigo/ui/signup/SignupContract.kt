package com.example.emploigo.ui.signup

import com.example.emploigo.domain.account.PasswordPolicy
import com.example.emploigo.ui.auth.AuthMessage
import com.example.emploigo.ui.components.Avatar

/**
 * Parcours d'inscription (MVI), partagé par les écrans Figma :
 * 06 « Créer un compte » → 07 « Saisis ton code » → 08 « Personnalise ton profil » (↔ 09 « Choisis ton avatar »).
 * Un seul état pour tout le parcours : revenir en arrière ne perd rien de ce qui a été saisi.
 */
data class SignupUiState(
    // Écran 06
    val email: String = "",
    val password: String = "",
    val confirmation: String = "",
    val termsAccepted: Boolean = false,
    val emailTouched: Boolean = false,
    val passwordTouched: Boolean = false,
    val confirmationTouched: Boolean = false,
    // Inscription ouverte côté API
    val registrationId: String? = null,
    /** Inscription commencée par « Continuer avec Google » : pas d'écran 06, CGU à l'écran 08. */
    val fromGoogle: Boolean = false,
    // Écran 07
    val code: String = "",
    val codeError: AuthMessage? = null,
    val resendSecondsLeft: Int = 0,
    val codeInfo: AuthMessage? = null,
    // Écrans 08 et 09
    val username: String = "",
    val usernameTouched: Boolean = false,
    val usernameError: AuthMessage? = null,
    val avatar: Avatar = Avatar.entries.random(),
    /** Avatar en cours de choix sur l'écran 09, appliqué par « Valider cet avatar ». */
    val pendingAvatar: Avatar = avatar,
    // Commun
    val loading: Boolean = false,
    val error: AuthMessage? = null,
) {
    val passwordMet get() = PasswordPolicy.passwordMet(password)
    val emailMissing get() = emailTouched && email.isBlank()
    val emailInvalid get() = emailTouched && email.isNotBlank() && !PasswordPolicy.emailValid(email)
    val passwordMissing get() = passwordTouched && password.isEmpty()
    val confirmationMissing get() = confirmationTouched && confirmation.isEmpty()
    val confirmationMismatch get() = confirmation.isNotEmpty() && confirmationTouched && confirmation != password

    /** Bouton « Continuer » de l'écran 06 : actif seulement si tous les critères sont respectés. */
    val canSubmitCredentials
        get() = PasswordPolicy.emailValid(email) && PasswordPolicy.passwordValid(password) &&
            confirmation == password && termsAccepted && !loading

    val canSubmitCode get() = code.length == 6 && !loading

    val usernameMissing get() = usernameTouched && username.isBlank()
    val usernameMet get() = PasswordPolicy.usernameMet(username)
    val usernameInvalid get() = usernameTouched && username.isNotBlank() && !PasswordPolicy.usernameValid(username)

    /** Bouton « Créer mon compte » de l'écran 08 (CGU en plus pour une inscription Google). */
    val canCreateAccount get() = PasswordPolicy.usernameValid(username) && (!fromGoogle || termsAccepted) && !loading
}

sealed interface SignupIntent {
    // 06
    data class EmailChanged(val value: String) : SignupIntent
    data class PasswordChanged(val value: String) : SignupIntent
    data class ConfirmationChanged(val value: String) : SignupIntent
    data class TermsChanged(val value: Boolean) : SignupIntent
    data object EmailLeft : SignupIntent
    data object PasswordLeft : SignupIntent
    data object ConfirmationLeft : SignupIntent
    data object SubmitCredentials : SignupIntent
    // 07
    data class CodeChanged(val value: String) : SignupIntent
    data object SubmitCode : SignupIntent
    data object ResendCode : SignupIntent
    data object ChangeEmail : SignupIntent
    // 08
    data class UsernameChanged(val value: String) : SignupIntent
    data object UsernameLeft : SignupIntent
    data object OpenAvatarPicker : SignupIntent
    data object CreateAccount : SignupIntent
    /** Arrivée depuis « Continuer avec Google » (premier passage). */
    data class StartFromGoogle(val registrationId: String) : SignupIntent
    // 09
    data class AvatarPicked(val avatar: Avatar) : SignupIntent
    data object RandomAvatar : SignupIntent
    data object ConfirmAvatar : SignupIntent
}

sealed interface SignupEffect {
    data object GoToCode : SignupEffect
    data object GoToProfile : SignupEffect
    data object GoToAvatarPicker : SignupEffect
    data object BackToProfile : SignupEffect
    /** « Modifier mon adresse e-mail », ou inscription expirée : retour à l'écran 06. */
    data object BackToCredentials : SignupEffect
    data object GoToMap : SignupEffect
}
