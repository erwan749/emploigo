package com.example.emploigo.domain.account

/**
 * Changer son mot de passe. Les règles sont revérifiées ici avant tout appel : elles ne reposent
 * pas seulement sur l'écran (l'API les vérifie une troisième fois et fait foi).
 */
class ChangePassword(private val repository: PasswordChangeRepository) {
    suspend operator fun invoke(currentPassword: String, newPassword: String, confirmation: String): PasswordChangeResult = when {
        currentPassword.isEmpty() -> PasswordChangeResult.MissingCurrentPassword
        !PasswordPolicy.passwordValid(newPassword) -> PasswordChangeResult.WeakPassword
        confirmation != newPassword -> PasswordChangeResult.ConfirmationMismatch
        else -> repository.changePassword(currentPassword, newPassword, confirmation)
    }
}

/** Demander la suppression de son compte : mot de passe saisi et case cochée, sinon rien ne part. */
class RequestAccountDeletion(private val repository: AccountDeletionRepository) {
    suspend operator fun invoke(password: String, acknowledged: Boolean): DeletionResult = when {
        password.isEmpty() -> DeletionResult.MissingPassword
        !acknowledged -> DeletionResult.NotAcknowledged
        else -> repository.requestDeletion(password)
    }
}
