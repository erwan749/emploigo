package com.example.emploigo.data.account

import com.example.emploigo.domain.account.AccountDeletionRepository
import com.example.emploigo.domain.account.DeletionResult
import com.example.emploigo.domain.account.FailureReason
import com.example.emploigo.domain.account.PasswordChangeRepository
import com.example.emploigo.domain.account.PasswordChangeResult
import com.example.emploigo.fakes.FakeAccountRepository
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.UnknownHostException
import java.time.Instant
import java.time.LocalDate

/** Situations que tout repository du compte doit savoir rendre (principe L, design D2). */
enum class Scenario { SUCCESS, WRONG_CURRENT, LOCKED, SAME, WEAK, OFFLINE, SCHEDULED, WRONG_PASSWORD, SERVER }

private val EXPECTED_PASSWORD = mapOf(
    Scenario.SUCCESS to PasswordChangeResult.Success,
    Scenario.WRONG_CURRENT to PasswordChangeResult.WrongCurrentPassword(2),
    Scenario.LOCKED to PasswordChangeResult.Locked(Instant.parse("2026-12-14T13:32:00Z")),
    Scenario.SAME to PasswordChangeResult.SamePassword,
    Scenario.WEAK to PasswordChangeResult.WeakPassword,
    Scenario.OFFLINE to PasswordChangeResult.Failed(FailureReason.OFFLINE),
)

private val EXPECTED_DELETION = mapOf(
    Scenario.SCHEDULED to DeletionResult.Scheduled(LocalDate.of(2026, 12, 24)),
    Scenario.WRONG_PASSWORD to DeletionResult.WrongPassword,
    Scenario.SERVER to DeletionResult.Failed(FailureReason.SERVER),
    Scenario.OFFLINE to DeletionResult.Failed(FailureReason.OFFLINE),
)

/** Les mêmes tests de contrat, lancés sur chaque implémentation ci-dessous. */
abstract class AccountRepositoryContract {
    abstract fun passwordRepository(scenario: Scenario): PasswordChangeRepository
    abstract fun deletionRepository(scenario: Scenario): AccountDeletionRepository

    @Test
    fun `changement de mot de passe - chaque situation rend le meme resultat`() = runTest {
        EXPECTED_PASSWORD.forEach { (scenario, expected) ->
            assertEquals(scenario.name, expected, passwordRepository(scenario).changePassword("Actuel-2026!", "Soleil-Dijon-2026", "Soleil-Dijon-2026"))
        }
    }

    @Test
    fun `suppression - chaque situation rend le meme resultat`() = runTest {
        EXPECTED_DELETION.forEach { (scenario, expected) ->
            assertEquals(scenario.name, expected, deletionRepository(scenario).requestDeletion("Actuel-2026!"))
        }
    }
}

class FakeAccountRepositoryContractTest : AccountRepositoryContract() {
    override fun passwordRepository(scenario: Scenario) = FakeAccountRepository(passwordResult = EXPECTED_PASSWORD.getValue(scenario))
    override fun deletionRepository(scenario: Scenario) = FakeAccountRepository(deletionResult = EXPECTED_DELETION.getValue(scenario))
}

class AccountRepositoryImplContractTest : AccountRepositoryContract() {
    private fun answering(scenario: Scenario) = repositoryAnswering { _ ->
        when (scenario) {
            Scenario.SUCCESS -> json(HttpStatusCode.OK, SESSION_BODY)
            Scenario.WRONG_CURRENT -> json(HttpStatusCode.Unauthorized, WRONG_CURRENT_BODY)
            Scenario.LOCKED -> json(HttpStatusCode.TooManyRequests, LOCKED_BODY)
            Scenario.SAME -> json(HttpStatusCode.BadRequest, SAME_BODY)
            Scenario.WEAK -> json(HttpStatusCode.BadRequest, WEAK_BODY)
            Scenario.OFFLINE -> throw UnknownHostException("api")
            Scenario.SCHEDULED -> json(HttpStatusCode.Accepted, SCHEDULED_BODY)
            Scenario.WRONG_PASSWORD -> json(HttpStatusCode.Unauthorized, WRONG_PASSWORD_BODY)
            Scenario.SERVER -> json(HttpStatusCode.InternalServerError, SERVER_BODY)
        }
    }

    override fun passwordRepository(scenario: Scenario) = answering(scenario)
    override fun deletionRepository(scenario: Scenario) = answering(scenario)
}
