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

    /** Écran 23 « Recherche » : onglet Recherche de la barre du bas. */
    const val SEARCH = "search?lat={lat}&lng={lng}"

    fun search(latitude: Double?, longitude: Double?): String = withPosition("search", latitude, longitude)

    /** Écran 24 « Historique » (US 77), ouvert par « Voir tout l'historique » de l'écran 23. */
    const val HISTORY = "history?lat={lat}&lng={lng}"

    fun history(latitude: Double?, longitude: Double?): String = withPosition("history", latitude, longitude)

    private fun withPosition(base: String, latitude: Double?, longitude: Double?): String =
        if (latitude == null || longitude == null) base else "$base?lat=$latitude&lng=$longitude"

    /** Écran 20 « Apparence », ouvert depuis la feuille Paramètres. */
    const val APPEARANCE = "appearance"
    const val PROFILE = "profile"

    // Sécurité du compte (US 31) : écran 21, puis 21 ter. La feuille 21 bis s'ouvre sur 21.
    const val SECURITY = "security"
    const val SECURITY_PASSWORD = "security/password"

    // Mot de passe oublié (US 76) : écran 05, puis nouveau mot de passe ouvert par le lien de l'e-mail.
    const val FORGOT = "forgot"
    const val FORGOT_RESET = "forgot/reset?token={token}"

    /** Lien de l'e-mail (RESET_PASSWORD_URL de l'API) : il ouvre [FORGOT_RESET]. */
    const val RESET_DEEP_LINK = "emploigo://reinitialiser-mot-de-passe?token={token}"

    /** Écran 08 ouvert après un premier « Continuer avec Google ». */
    fun googleProfile(registrationId: String) = "$SIGNUP_PROFILE_BASE?registrationId=$registrationId"

    /** Routes ouvertes sans session : connexion, inscription et mot de passe oublié. Les autres demandent une session. */
    fun isPublic(route: String?): Boolean = route == null || route == LOGIN || route == SIGNUP || route.startsWith("$SIGNUP/") ||
        route == FORGOT || route.startsWith("$FORGOT/")
}

/** Clé du `savedStateHandle` de l'écran 21 : vrai au retour d'une modification réussie (design D5). */
const val PASSWORD_CHANGED_KEY = "password_changed"
