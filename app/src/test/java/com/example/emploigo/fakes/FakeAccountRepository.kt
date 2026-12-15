package com.example.emploigo.fakes

import com.example.emploigo.domain.account.AccountDeletionRepository
import com.example.emploigo.domain.account.DeletionResult
import com.example.emploigo.domain.account.PasswordChangeRepository
import com.example.emploigo.domain.account.PasswordChangeResult
import kotlinx.coroutines.CompletableDeferred

/**
 * Faux repository du compte pour les tests : rend le résultat demandé et compte les appels.
 * [gate] permet de garder un appel « en cours » pour tester l'état de chargement et le double envoi.
 */
class FakeAccountRepository(
    var passwordResult: PasswordChangeResult = PasswordChangeResult.Success,
    var deletionResult: DeletionResult = DeletionResult.WrongPassword,
) : PasswordChangeRepository, AccountDeletionRepository {
    var passwordCalls = 0
        private set
    var deletionCalls = 0
        private set
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun changePassword(currentPassword: String, newPassword: String, confirmation: String): PasswordChangeResult {
        passwordCalls++
        gate?.await()
        return passwordResult
    }

    override suspend fun requestDeletion(password: String): DeletionResult {
        deletionCalls++
        gate?.await()
        return deletionResult
    }
}
