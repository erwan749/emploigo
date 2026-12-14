package com.example.emploigo.ui.security.password

import com.example.emploigo.R
import com.example.emploigo.domain.account.ChangePassword
import com.example.emploigo.domain.account.FailureReason
import com.example.emploigo.domain.account.PasswordChangeResult
import com.example.emploigo.domain.account.PasswordLockState
import com.example.emploigo.domain.account.PasswordPolicy.PasswordCriterion
import com.example.emploigo.fakes.FakeAccountRepository
import com.example.emploigo.fakes.MainDispatcherRule
import com.example.emploigo.fakes.SchedulerClock
import com.example.emploigo.ui.auth.AuthMessage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

private const val CURRENT = "Actuel-2026!"
private const val NEW = "Soleil-Dijon-2026"

/** 14 h 17 à Dijon (13 h 17 UTC) ; le blocage finit 15 minutes plus tard, à 14 h 32. */
private val NOW = Instant.parse("2026-12-14T13:17:00Z")
private val LOCK_END = Instant.parse("2026-12-14T13:32:00Z")

@OptIn(ExperimentalCoroutinesApi::class)
class ChangePasswordViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val repository = FakeAccountRepository()
    private val lock = PasswordLockState()
    private fun viewModel() = ChangePasswordViewModel(ChangePassword(repository), lock, SchedulerClock(main.dispatcher.scheduler, NOW))

    private fun ChangePasswordViewModel.fill(current: String = CURRENT, new: String = NEW, confirmation: String = new) {
        onIntent(ChangePasswordIntent.CurrentChanged(current))
        onIntent(ChangePasswordIntent.NewChanged(new))
        onIntent(ChangePasswordIntent.ConfirmationChanged(confirmation))
        onIntent(ChangePasswordIntent.ConfirmationLeft)
    }

    @Test
    fun `critere - le formulaire demande l'ancien mot de passe, le nouveau et sa confirmation`() {
        val vm = viewModel()
        assertFalse(vm.state.value.canSubmit)
        vm.onIntent(ChangePasswordIntent.NewChanged(NEW))
        vm.onIntent(ChangePasswordIntent.ConfirmationChanged(NEW))
        assertFalse("sans mot de passe actuel", vm.state.value.canSubmit)
        vm.onIntent(ChangePasswordIntent.CurrentChanged(CURRENT))
        assertTrue(vm.state.value.canSubmit)
    }

    @Test
    fun `critere - mot de passe actuel incorrect, avec les essais restants`() = runTest(main.dispatcher) {
        repository.passwordResult = PasswordChangeResult.WrongCurrentPassword(remainingAttempts = 2)
        val vm = viewModel().apply { fill() }
        vm.onIntent(ChangePasswordIntent.Submit)
        assertEquals(AuthMessage.plural(R.plurals.password_error_current_remaining, 2), vm.state.value.currentError)
        assertEquals(NEW, vm.state.value.newPassword)
    }

    @Test
    fun `critere - memes regles que lors de la creation de compte`() {
        val vm = viewModel()
        vm.onIntent(ChangePasswordIntent.NewChanged("Soleil"))
        assertEquals(setOf(PasswordCriterion.UPPERCASE, PasswordCriterion.LOWERCASE), vm.state.value.passwordMet)
        vm.fill(new = "Soleil")
        assertFalse(vm.state.value.canSubmit)
        vm.onIntent(ChangePasswordIntent.Submit)
        assertEquals(0, repository.passwordCalls)
        vm.fill()
        assertEquals(PasswordCriterion.entries.toSet(), vm.state.value.passwordMet)
    }

    @Test
    fun `critere - identique a l'ancien`() = runTest(main.dispatcher) {
        repository.passwordResult = PasswordChangeResult.SamePassword
        val vm = viewModel().apply { fill() }
        vm.onIntent(ChangePasswordIntent.Submit)
        assertEquals(AuthMessage(R.string.password_error_same), vm.state.value.newError)
    }

    @Test
    fun `critere - nouveau et confirmation differents`() {
        val vm = viewModel().apply { fill(confirmation = "$NEW-x") }
        assertTrue(vm.state.value.confirmationMismatch)
        assertFalse(vm.state.value.canSubmit)
        vm.onIntent(ChangePasswordIntent.Submit)
        assertEquals(0, repository.passwordCalls)
    }

    @Test
    fun `critere - apres 3 tentatives echouees, saisie bloquee pendant 15 minutes`() = runTest(main.dispatcher) {
        repository.passwordResult = PasswordChangeResult.Locked(LOCK_END)
        val vm = viewModel().apply { fill() }
        vm.onIntent(ChangePasswordIntent.Submit)

        assertEquals(LOCK_END, vm.state.value.lockedUntil)
        assertEquals(AuthMessage(R.string.password_error_locked, "14 h 32"), vm.state.value.banner)
        assertFalse(vm.state.value.canSubmit)

        // En revenant sur l'écran pendant le blocage, il est toujours là.
        assertEquals(LOCK_END, viewModel().state.value.lockedUntil)

        advanceTimeBy(15 * 60_000L - 1)
        assertTrue(vm.state.value.locked)
        advanceTimeBy(2)
        runCurrent()
        assertNull(vm.state.value.lockedUntil)
        assertNull(vm.state.value.banner)
        assertTrue(vm.state.value.canSubmit)
        assertNull(lock.until)
    }

    @Test
    fun `critere - lorsque la modification reussit, l'ecran revient avec un message de confirmation`() = runTest(main.dispatcher) {
        val vm = viewModel().apply { fill() }
        vm.onIntent(ChangePasswordIntent.Submit)
        assertEquals(ChangePasswordEffect.Done, vm.effects.first())
        assertEquals(ChangePasswordUiState(), vm.state.value) // mots de passe effacés
    }

    @Test
    fun `erreur reseau, les champs sont conserves`() = runTest(main.dispatcher) {
        repository.passwordResult = PasswordChangeResult.Failed(FailureReason.OFFLINE)
        val vm = viewModel().apply { fill() }
        vm.onIntent(ChangePasswordIntent.Submit)
        assertEquals(AuthMessage(R.string.auth_error_offline), vm.state.value.banner)
        assertEquals(CURRENT, vm.state.value.currentPassword)
        assertEquals(NEW, vm.state.value.newPassword)
        assertTrue(vm.state.value.canSubmit)
    }

    @Test
    fun `double envoi impossible`() = runTest(main.dispatcher) {
        repository.gate = CompletableDeferred()
        val vm = viewModel().apply { fill() }
        vm.onIntent(ChangePasswordIntent.Submit)
        assertTrue(vm.state.value.loading)
        vm.onIntent(ChangePasswordIntent.Submit)
        repository.gate!!.complete(Unit)
        runCurrent()
        assertEquals(1, repository.passwordCalls)
        assertNotNull(vm.effects.first())
    }

    @Test
    fun `l'etat ne montre jamais les mots de passe`() {
        val vm = viewModel().apply { fill() }
        assertFalse(vm.state.value.toString().contains(CURRENT))
        assertFalse(vm.state.value.toString().contains(NEW))
    }
}
