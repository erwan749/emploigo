package com.example.emploigo.domain.account

/** Demande du lien « Mot de passe oublié » (écran 05). */
fun interface PasswordResetLinkRepository {
    suspend fun requestLink(email: String): ResetLinkResult
}

/**
 * Nouveau mot de passe choisi avec le jeton du lien reçu par e-mail. Toute implémentation rend les
 * mêmes résultats pour les mêmes situations, erreurs comprises (principe L).
 */
fun interface PasswordResetRepository {
    suspend fun resetPassword(token: String, password: String, confirmation: String): PasswordResetResult
}

/** Résultat d'une demande de lien. */
sealed interface ResetLinkResult {
    /** Demande prise en compte : même réponse que l'adresse ait un compte ou non. */
    data object Sent : ResetLinkResult

    /** Adresse vide ou mal formée : rien n'est envoyé (ou l'API l'a refusée). */
    data object InvalidEmail : ResetLinkResult

    data class Failed(val reason: FailureReason) : ResetLinkResult
}

/** Résultat du choix d'un nouveau mot de passe. */
sealed interface PasswordResetResult {
    /** Mot de passe changé ; les sessions sont fermées, il faut se reconnecter. */
    data object Success : PasswordResetResult

    /** Le nouveau mot de passe ne respecte pas les règles (vérifié ici, puis par l'API). */
    data object WeakPassword : PasswordResetResult

    /** Confirmation différente du nouveau mot de passe : rien n'est envoyé. */
    data object ConfirmationMismatch : PasswordResetResult

    /** Lien inconnu ou incomplet (`INVALID_LINK`). */
    data object InvalidLink : PasswordResetResult

    /** Lien de plus de 30 minutes (`EXPIRED_LINK`). */
    data object ExpiredLink : PasswordResetResult

    /** Lien déjà utilisé une fois (`USED_LINK`). */
    data object UsedLink : PasswordResetResult

    data class Failed(val reason: FailureReason) : PasswordResetResult
}

/** Demander un lien pour choisir un nouveau mot de passe : l'adresse est vérifiée avant l'envoi. */
class RequestPasswordResetLink(private val repository: PasswordResetLinkRepository) {
    suspend operator fun invoke(email: String): ResetLinkResult =
        if (!PasswordPolicy.emailValid(email)) ResetLinkResult.InvalidEmail else repository.requestLink(email.trim())
}

/** Choisir un nouveau mot de passe : mêmes règles qu'à l'inscription, vérifiées avant tout appel. */
class ResetPassword(private val repository: PasswordResetRepository) {
    suspend operator fun invoke(token: String?, password: String, confirmation: String): PasswordResetResult = when {
        token.isNullOrBlank() -> PasswordResetResult.InvalidLink
        !PasswordPolicy.passwordValid(password) -> PasswordResetResult.WeakPassword
        confirmation != password -> PasswordResetResult.ConfirmationMismatch
        else -> repository.resetPassword(token, password, confirmation)
    }
}
