package com.example.emploigo.ui.forgot

import com.example.emploigo.domain.account.PasswordPolicy
import com.example.emploigo.ui.auth.AuthMessage

/** Écran 05 « Mot de passe oublié » : état, intentions et effets (MVI). */
data class ForgotPasswordUiState(
    val email: String = "",
    val emailTouched: Boolean = false,
    val loading: Boolean = false,
    /** Demande prise en compte : même message que l'adresse ait un compte ou non. */
    val sent: Boolean = false,
    val error: AuthMessage? = null,
) {
    val emailMissing get() = emailTouched && email.isBlank()
    val emailInvalid get() = emailTouched && email.isNotBlank() && !PasswordPolicy.emailValid(email)
    val canSubmit get() = PasswordPolicy.emailValid(email) && !loading

    /** L'adresse n'apparaît jamais dans un log (donnée personnelle). */
    override fun toString() = "ForgotPasswordUiState(loading=$loading, sent=$sent, error=$error)"
}

sealed interface ForgotPasswordIntent {
    data class EmailChanged(val value: String) : ForgotPasswordIntent
    data object EmailLeft : ForgotPasswordIntent
    data object Submit : ForgotPasswordIntent
}
