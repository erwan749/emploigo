package com.example.emploigo.navigation

object Routes {
    const val LOGIN = "login"
    const val MAP = "map"

    // Parcours d'inscription : un graphe imbriqué, pour partager un seul SignupViewModel.
    const val SIGNUP = "signup"
    const val SIGNUP_CREDENTIALS = "signup/credentials"
    const val SIGNUP_CODE = "signup/code"
    const val SIGNUP_PROFILE_BASE = "signup/profile"
    const val SIGNUP_PROFILE = "$SIGNUP_PROFILE_BASE?registrationId={registrationId}"
    const val SIGNUP_AVATAR = "signup/avatar"

    /** Écran 08 ouvert après un premier « Continuer avec Google ». */
    fun googleProfile(registrationId: String) = "$SIGNUP_PROFILE_BASE?registrationId=$registrationId"
}
