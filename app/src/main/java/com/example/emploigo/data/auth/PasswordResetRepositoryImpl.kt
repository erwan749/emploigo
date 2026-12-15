package com.example.emploigo.data.auth

import com.example.emploigo.data.account.toFailureReason
import com.example.emploigo.data.session.SessionManager
import com.example.emploigo.domain.account.FailureReason
import com.example.emploigo.domain.account.PasswordResetLinkRepository
import com.example.emploigo.domain.account.PasswordResetRepository
import com.example.emploigo.domain.account.PasswordResetResult
import com.example.emploigo.domain.account.ResetLinkResult
import com.example.emploigo.domain.account.SessionEndNotice
import kotlinx.coroutines.CancellationException

/**
 * « Mot de passe oublié » côté API : traduit les réponses de /api/auth/password en résultats du domain.
 * Après un changement réussi, l'API a fermé toutes les sessions : celle de l'appareil (s'il y en a
 * une) est effacée ici, et l'écran de connexion dira de se connecter avec le nouveau mot de passe.
 * Ni l'adresse, ni le jeton du lien, ni les mots de passe ne sont journalisés.
 */
class PasswordResetRepositoryImpl(
    private val api: AuthApi,
    private val session: SessionManager,
) : PasswordResetLinkRepository, PasswordResetRepository {

    override suspend fun requestLink(email: String): ResetLinkResult = call(
        block = { api.forgotPassword(email); ResetLinkResult.Sent },
        network = { ResetLinkResult.Failed(it) },
        api = { failure ->
            when {
                failure.status == 429 -> ResetLinkResult.Failed(FailureReason.RATE_LIMITED)
                failure.status == 400 -> ResetLinkResult.InvalidEmail
                else -> ResetLinkResult.Failed(FailureReason.SERVER)
            }
        },
    )

    override suspend fun resetPassword(token: String, password: String, confirmation: String): PasswordResetResult = call(
        block = {
            api.resetPassword(ResetPasswordRequest(token, password, confirmation))
            session.endLocally(SessionEndNotice.PasswordReset)
            PasswordResetResult.Success
        },
        network = { PasswordResetResult.Failed(it) },
        api = { failure ->
            when {
                failure.code == "EXPIRED_LINK" -> PasswordResetResult.ExpiredLink
                failure.code == "USED_LINK" -> PasswordResetResult.UsedLink
                failure.code == "INVALID_LINK" -> PasswordResetResult.InvalidLink
                failure.code == "WEAK_PASSWORD" -> PasswordResetResult.WeakPassword
                failure.status == 429 -> PasswordResetResult.Failed(FailureReason.RATE_LIMITED)
                // INVALID_INPUT : la confirmation, déjà vérifiée par le cas d'usage, ne correspond pas.
                failure.status == 400 -> PasswordResetResult.ConfirmationMismatch
                else -> PasswordResetResult.Failed(FailureReason.SERVER)
            }
        },
    )

    private suspend fun <T> call(
        block: suspend () -> T,
        network: (FailureReason) -> T,
        api: (AuthFailure.Api) -> T,
    ): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        when (val failure = e.toAuthFailure()) {
            is AuthFailure.Network -> network(failure.reason.toFailureReason())
            is AuthFailure.Api -> api(failure)
        }
    }
}
