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

    /** Écran 13 « Page entreprise ». lat / lng : position du jeune, seulement s'il l'a partagée (distance). */
    const val ESTABLISHMENT = "establishment/{siret}?lat={lat}&lng={lng}"

    fun establishment(siret: String, latitude: Double?, longitude: Double?): String =
        withPosition("establishment/$siret", latitude, longitude)

    /** Écran 15 « Carnet de bord » (onglet de la barre du bas) ; la position passe jusqu'aux favoris. */
    const val LOGBOOK = "logbook?lat={lat}&lng={lng}"

    fun logbook(latitude: Double?, longitude: Double?): String = withPosition("logbook", latitude, longitude)

    /** Écran 17 « Mes favoris » ; lat / lng pour la distance de chaque entreprise. */
    const val FAVORITES = "favorites?lat={lat}&lng={lng}"

    fun favorites(latitude: Double?, longitude: Double?): String = withPosition("favorites", latitude, longitude)

    private fun withPosition(base: String, latitude: Double?, longitude: Double?): String =
        if (latitude == null || longitude == null) base else "$base?lat=$latitude&lng=$longitude"

    /** Écran 08 ouvert après un premier « Continuer avec Google ». */
    fun googleProfile(registrationId: String) = "$SIGNUP_PROFILE_BASE?registrationId=$registrationId"
}
