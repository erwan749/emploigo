package com.example.emploigo.data.account

import com.example.emploigo.data.LoadFailure
import com.example.emploigo.data.auth.AuthFailure
import com.example.emploigo.data.auth.toAuthFailure
import com.example.emploigo.data.remote.NotSignedInException
import com.example.emploigo.data.session.SessionManager
import com.example.emploigo.domain.account.AccountDeletionRepository
import com.example.emploigo.domain.account.DeletionResult
import com.example.emploigo.domain.account.FailureReason
import com.example.emploigo.domain.account.PasswordChangeRepository
import com.example.emploigo.domain.account.PasswordChangeResult
import com.example.emploigo.domain.account.SessionEndNotice
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.time.ZoneId

/**
 * Le compte côté API : traduit les réponses HTTP en résultats du domain, et tient la session à
 * jour (nouvelle session après un changement de mot de passe, fin de session après une demande
 * de suppression). Les mots de passe ne sont jamais journalisés.
 */
class AccountRepositoryImpl(
    private val api: AccountApi,
    private val session: SessionManager,
    private val zone: ZoneId = ZoneId.systemDefault(),
) : PasswordChangeRepository, AccountDeletionRepository {

    override suspend fun changePassword(currentPassword: String, newPassword: String, confirmation: String): PasswordChangeResult =
        try {
            val newSession = api.changePassword(ChangePasswordRequest(currentPassword, newPassword, confirmation))
            session.replace(newSession)
            PasswordChangeResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: NotSignedInException) {
            PasswordChangeResult.Failed(FailureReason.SIGNED_OUT)
        } catch (e: Exception) {
            when (val failure = e.toAuthFailure()) {
                is AuthFailure.Network -> PasswordChangeResult.Failed(failure.reason.toFailureReason())
                is AuthFailure.Api -> failure.toPasswordChangeResult()
            }
        }

    override suspend fun requestDeletion(password: String): DeletionResult =
        try {
            val response = api.requestDeletion(DeleteAccountRequest(password))
            val date = Instant.parse(response.erasureScheduledAt).atZone(zone).toLocalDate()
            // Ordre du design D6 : stockage local vidé (et notice posée) avant de rendre la main.
            session.endLocally(SessionEndNotice.AccountDeletionScheduled(date))
            DeletionResult.Scheduled(date)
        } catch (e: CancellationException) {
            throw e
        } catch (e: NotSignedInException) {
            DeletionResult.Failed(FailureReason.SIGNED_OUT)
        } catch (e: Exception) {
            when (val failure = e.toAuthFailure()) {
                is AuthFailure.Network -> DeletionResult.Failed(failure.reason.toFailureReason())
                is AuthFailure.Api -> when {
                    failure.status == 401 && failure.code == "INVALID_CREDENTIALS" -> DeletionResult.WrongPassword
                    failure.status == 401 -> DeletionResult.Failed(FailureReason.SIGNED_OUT)
                    failure.status == 429 -> DeletionResult.Failed(FailureReason.RATE_LIMITED)
                    else -> DeletionResult.Failed(FailureReason.SERVER)
                }
            }
        }

    private fun AuthFailure.Api.toPasswordChangeResult(): PasswordChangeResult = when {
        status == 401 && code == "INVALID_CREDENTIALS" -> PasswordChangeResult.WrongCurrentPassword(remainingAttempts)
        status == 401 -> PasswordChangeResult.Failed(FailureReason.SIGNED_OUT)
        status == 429 && code == "PASSWORD_LOCKED" -> lockedUntil()?.let(PasswordChangeResult::Locked)
            ?: PasswordChangeResult.Failed(FailureReason.RATE_LIMITED)
        status == 429 -> PasswordChangeResult.Failed(FailureReason.RATE_LIMITED)
        code == "WEAK_PASSWORD" -> PasswordChangeResult.WeakPassword
        code == "SAME_PASSWORD" -> PasswordChangeResult.SamePassword
        status == 400 -> PasswordChangeResult.InvalidInput
        else -> PasswordChangeResult.Failed(FailureReason.SERVER)
    }

    private fun AuthFailure.Api.lockedUntil(): Instant? =
        runCatching { Instant.parse(details?.get("lockedUntil")?.jsonPrimitive?.content) }.getOrNull()
}

internal fun LoadFailure.toFailureReason() = when (this) {
    LoadFailure.OFFLINE -> FailureReason.OFFLINE
    LoadFailure.TIMEOUT -> FailureReason.TIMEOUT
    // Pas de 404 attendu sur /account : traité comme une erreur serveur, comme dans AuthMessage.
    LoadFailure.SERVER, LoadFailure.NOT_FOUND -> FailureReason.SERVER
}
