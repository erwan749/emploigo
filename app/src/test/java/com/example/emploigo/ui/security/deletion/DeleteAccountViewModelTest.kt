package com.example.emploigo.ui.security.deletion

import com.example.emploigo.R
import com.example.emploigo.data.account.SCHEDULED_BODY
import com.example.emploigo.data.account.SERVER_BODY
import com.example.emploigo.data.account.TestSession
import com.example.emploigo.data.account.json
import com.example.emploigo.data.account.repositoryAnswering
import com.example.emploigo.domain.account.DeletionResult
import com.example.emploigo.domain.account.FailureReason
import com.example.emploigo.domain.account.RequestAccountDeletion
import com.example.emploigo.domain.account.SessionEndNotice
import com.example.emploigo.fakes.FakeAccountRepository
import com.example.emploigo.fakes.MainDispatcherRule
import com.example.emploigo.ui.auth.AuthMessage
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

private const val PASSWORD = "Actuel-2026!"
private val ERASURE = LocalDate.of(2026, 12, 24)

@OptIn(ExperimentalCoroutinesApi::class)
class DeleteAccountViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val repository = FakeAccountRepository(deletionResult = DeletionResult.Scheduled(ERASURE))
    private fun viewModel() = DeleteAccountViewModel(RequestAccountDeletion(repository))

    private fun DeleteAccountViewModel.fill(password: String = PASSWORD, acknowledged: Boolean = true) {
        onIntent(DeleteAccountIntent.PasswordChanged(password))
        onIntent(DeleteAccountIntent.AcknowledgedChanged(acknowledged))
    }

    @Test
    fun `critere - sans mot de passe correct ou sans case cochee, la suppression est refusee`() = runTest(main.dispatcher) {
        val vm = viewModel()
        vm.fill(acknowledged = false)
        assertFalse(vm.state.value.canSubmit)
        vm.onIntent(DeleteAccountIntent.Submit)
        vm.fill(password = "")
        assertFalse(vm.state.value.canSubmit)
        vm.onIntent(DeleteAccountIntent.Submit)
        assertEquals(0, repository.deletionCalls)

        repository.deletionResult = DeletionResult.WrongPassword
        vm.fill(password = "faux")
        vm.onIntent(DeleteAccountIntent.Submit)
        assertEquals(AuthMessage(R.string.delete_error_password), vm.state.value.passwordError)
        assertEquals("faux", vm.state.value.password)
    }

    @Test
    fun `critere - une fois confirmee, la demande deconnecte immediatement et le message indique la date`() = runTest(main.dispatcher) {
        val testSession = TestSession(remember = true)
        val api = repositoryAnswering(testSession) { json(HttpStatusCode.Accepted, SCHEDULED_BODY) }
        val vm = DeleteAccountViewModel(RequestAccountDeletion(api)).apply { fill() }

        vm.onIntent(DeleteAccountIntent.Submit)
        val effect = vm.effects.first()

        assertEquals(DeleteAccountEffect.Scheduled(ERASURE), effect)
        assertFalse(testSession.manager.signedIn.value)
        assertNull(testSession.persistent.readRefreshToken())
        assertEquals(SessionEndNotice.AccountDeletionScheduled(ERASURE), testSession.manager.consumeNotice())
        assertEquals("", vm.state.value.password)
    }

    @Test
    fun `critere - en cas d'erreur serveur, rien n'est enregistre et le compte reste actif`() = runTest(main.dispatcher) {
        val testSession = TestSession(remember = true)
        val api = repositoryAnswering(testSession) { json(HttpStatusCode.InternalServerError, SERVER_BODY) }
        val vm = DeleteAccountViewModel(RequestAccountDeletion(api)).apply { fill() }

        vm.onIntent(DeleteAccountIntent.Submit)
        // Le moteur simulé répond sur un autre thread : on attend la fin du chargement.
        val state = vm.state.first { !it.loading }

        assertEquals(AuthMessage(R.string.auth_error_server), state.banner)
        assertTrue(testSession.manager.signedIn.value)
        assertEquals("refresh-1", testSession.persistent.readRefreshToken())
        assertEquals(PASSWORD, vm.state.value.password)
    }

    @Test
    fun `hors ligne, la saisie est gardee`() = runTest(main.dispatcher) {
        repository.deletionResult = DeletionResult.Failed(FailureReason.OFFLINE)
        val vm = viewModel().apply { fill() }
        vm.onIntent(DeleteAccountIntent.Submit)
        assertEquals(AuthMessage(R.string.auth_error_offline), vm.state.value.banner)
        assertTrue(vm.state.value.acknowledged)
        assertTrue(vm.state.value.canSubmit)
    }

    @Test
    fun `double envoi impossible`() = runTest(main.dispatcher) {
        repository.gate = CompletableDeferred()
        val vm = viewModel().apply { fill() }
        vm.onIntent(DeleteAccountIntent.Submit)
        assertTrue(vm.state.value.loading)
        assertFalse(vm.state.value.canSubmit)
        vm.onIntent(DeleteAccountIntent.Submit)
        repository.gate!!.complete(Unit)
        runCurrent()
        assertEquals(1, repository.deletionCalls)
    }
}
