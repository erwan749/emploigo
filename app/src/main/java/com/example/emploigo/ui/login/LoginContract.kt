package com.example.emploigo.ui.login

import com.example.emploigo.ui.auth.AuthMessage

/** Écran 04 « Connexion » : état, intentions et effets (MVI). */
data class LoginUiState(
    val identifier: String = "",
    val password: String = "",
    val remember: Boolean = false,
    val identifierTouched: Boolean = false,
    val passwordTouched: Boolean = false,
    val loading: Boolean = false,
    val googleLoading: Boolean = false,
    val error: AuthMessage? = null,
    /** Information après une fin de session voulue (suppression demandée, mot de passe réinitialisé), lue une seule fois. */
    val notice: AuthMessage? = null,
    /** Titre de [notice]. */
    val noticeTitle: AuthMessage? = null,
) {
    val identifierMissing get() = identifierTouched && identifier.isBlank()
    val passwordMissing get() = passwordTouched && password.isEmpty()
    val canSubmit get() = identifier.isNotBlank() && password.isNotEmpty() && !loading && !googleLoading
}

sealed interface LoginIntent {
    data class IdentifierChanged(val value: String) : LoginIntent
    data class PasswordChanged(val value: String) : LoginIntent
    data object IdentifierLeft : LoginIntent
    data object PasswordLeft : LoginIntent
    data class RememberChanged(val value: Boolean) : LoginIntent
    data object Submit : LoginIntent
    data object GoogleClicked : LoginIntent
    /** Résultat de la fenêtre Google : un idToken, ou null si l'utilisateur a annulé. */
    data class GoogleResult(val idToken: String?, val error: AuthMessage? = null) : LoginIntent
    data object SignupClicked : LoginIntent
    data object ForgotClicked : LoginIntent
}

sealed interface LoginEffect {
    data object GoToMap : LoginEffect
    data object GoToSignup : LoginEffect
    /** Écran 05 « Mot de passe oublié ». */
    data object GoToForgotPassword : LoginEffect
    /** Premier passage Google : compléter le profil (écran 08). */
    data class GoToGoogleProfile(val registrationId: String) : LoginEffect
    /** Ouvrir la fenêtre « Se connecter avec Google » (Credential Manager, besoin de l'Activity). */
    data object LaunchGoogle : LoginEffect
}
