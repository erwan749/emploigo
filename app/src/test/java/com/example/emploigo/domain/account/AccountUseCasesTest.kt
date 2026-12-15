package com.example.emploigo.domain.account

import com.example.emploigo.fakes.FakeAccountRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

private const val VALID = "Soleil-Dijon-2026"

class ChangePasswordTest {
    private val repository = FakeAccountRepository()
    private val changePassword = ChangePassword(repository)

    @Test
    fun `critere - le nouveau mot de passe respecte les memes regles que lors de la creation de compte`() = runTest {
        assertEquals(PasswordChangeResult.WeakPassword, changePassword("Actuel-2026!", "court", "court"))
        assertEquals(PasswordChangeResult.WeakPassword, changePassword("Actuel-2026!", "soleildijon2026!", "soleildijon2026!"))
        assertEquals(0, repository.passwordCalls)
    }

    @Test
    fun `critere - nouveau mot de passe et confirmation differents, rien n'est envoye`() = runTest {
        assertEquals(PasswordChangeResult.ConfirmationMismatch, changePassword("Actuel-2026!", VALID, "$VALID-x"))
        assertEquals(0, repository.passwordCalls)
    }

    @Test
    fun `mot de passe actuel vide, rien n'est envoye`() = runTest {
        assertEquals(PasswordChangeResult.MissingCurrentPassword, changePassword("", VALID, VALID))
        assertEquals(0, repository.passwordCalls)
    }

    @Test
    fun `formulaire valide, le resultat du repository est rendu tel quel`() = runTest {
        repository.passwordResult = PasswordChangeResult.WrongCurrentPassword(2)
        assertEquals(PasswordChangeResult.WrongCurrentPassword(2), changePassword("Actuel-2026!", VALID, VALID))
        assertEquals(1, repository.passwordCalls)
    }
}

class RequestAccountDeletionTest {
    private val repository = FakeAccountRepository(deletionResult = DeletionResult.Scheduled(LocalDate.of(2026, 12, 24)))
    private val requestDeletion = RequestAccountDeletion(repository)

    @Test
    fun `critere - sans mot de passe correct ou sans case cochee, la suppression est refusee et le compte reste intact`() = runTest {
        assertEquals(DeletionResult.MissingPassword, requestDeletion("", acknowledged = true))
        assertEquals(DeletionResult.NotAcknowledged, requestDeletion("Actuel-2026!", acknowledged = false))
        assertEquals(0, repository.deletionCalls)

        repository.deletionResult = DeletionResult.WrongPassword
        assertEquals(DeletionResult.WrongPassword, requestDeletion("faux", acknowledged = true))
        assertEquals(1, repository.deletionCalls)
    }

    @Test
    fun `mot de passe saisi et case cochee, la demande part`() = runTest {
        assertEquals(DeletionResult.Scheduled(LocalDate.of(2026, 12, 24)), requestDeletion("Actuel-2026!", acknowledged = true))
        assertEquals(1, repository.deletionCalls)
    }
}

/** Tâche 1.2 : chaque résultat se traite par un `when` exhaustif, sans branche `else`. */
class AccountResultsExhaustiveTest {
    private fun label(result: PasswordChangeResult): String = when (result) {
        PasswordChangeResult.Success -> "succes"
        PasswordChangeResult.MissingCurrentPassword -> "actuel vide"
        PasswordChangeResult.ConfirmationMismatch -> "confirmation"
        PasswordChangeResult.WeakPassword -> "faible"
        PasswordChangeResult.SamePassword -> "identique"
        is PasswordChangeResult.WrongCurrentPassword -> "actuel faux"
        is PasswordChangeResult.Locked -> "bloque"
        PasswordChangeResult.InvalidInput -> "saisie"
        is PasswordChangeResult.Failed -> label(result.reason)
    }

    private fun label(result: DeletionResult): String = when (result) {
        is DeletionResult.Scheduled -> "programmee"
        DeletionResult.MissingPassword -> "mot de passe vide"
        DeletionResult.NotAcknowledged -> "case"
        DeletionResult.WrongPassword -> "mot de passe faux"
        is DeletionResult.Failed -> label(result.reason)
    }

    private fun label(reason: FailureReason): String = when (reason) {
        FailureReason.OFFLINE -> "hors ligne"
        FailureReason.TIMEOUT -> "delai"
        FailureReason.SERVER -> "serveur"
        FailureReason.RATE_LIMITED -> "limite"
        FailureReason.SIGNED_OUT -> "deconnecte"
    }

    private fun label(notice: SessionEndNotice): String = when (notice) {
        is SessionEndNotice.AccountDeletionScheduled -> "suppression"
        SessionEndNotice.PasswordReset -> "reinitialise"
    }

    @Test
    fun `chaque cas a son libelle`() {
        assertEquals("bloque", label(PasswordChangeResult.Locked(Instant.EPOCH)))
        assertEquals("hors ligne", label(DeletionResult.Failed(FailureReason.OFFLINE)))
        assertEquals("suppression", label(SessionEndNotice.AccountDeletionScheduled(LocalDate.of(2026, 12, 24))))
    }
}

class PasswordLockTest {
    @Test
    fun `le blocage dure jusqu'a son heure de fin puis se leve`() {
        val lock = PasswordLockState()
        val end = Instant.parse("2026-12-14T14:32:00Z")
        lock.lockUntil(end)
        assertEquals(end, lock.activeAt(end.minusSeconds(60)))
        assertEquals(null, lock.activeAt(end))
        assertEquals(null, lock.until)
    }
}
