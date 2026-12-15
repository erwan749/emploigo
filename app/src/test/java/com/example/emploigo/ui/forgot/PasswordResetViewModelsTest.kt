package com.example.emploigo.ui.forgot

import androidx.lifecycle.SavedStateHandle
import com.example.emploigo.R
import com.example.emploigo.domain.account.FailureReason
import com.example.emploigo.domain.account.PasswordResetRepository
import com.example.emploigo.domain.account.PasswordResetResult
import com.example.emploigo.domain.account.RequestPasswordResetLink
import com.example.emploigo.domain.account.ResetLinkResult
import com.example.emploigo.domain.account.ResetPassword
import com.example.emploigo.fakes.MainDispatcherRule
import com.example.emploigo.ui.auth.AuthMessage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val EMAIL = "neo@exemple.fr"
private const val TOKEN = "jeton-du-lien"
private const val NEW = "Soleil-Dijon-2026"

class ForgotPasswordViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val sentTo = mutableListOf<String>()
    private var answer: ResetLinkResult = ResetLinkResult.Sent
    private fun viewModel() = ForgotPasswordViewModel(RequestPasswordResetLink { email -> sentTo += email; answer })

    @Test
    fun `critere - meme message que l'adresse ait un compte ou non`() = runTest(main.dispatcher) {
        val vm = viewModel()
        vm.onIntent(ForgotPasswordIntent.EmailChanged(" $EMAIL "))
        vm.onIntent(ForgotPasswordIntent.Submit)

        assertTrue(vm.state.value.sent)
        assertNull(vm.state.value.error)
        assertEquals(listOf(EMAIL), sentTo)
    }

    @Test
    fun `une adresse mal formee n'est pas envoyee`() = runTest(main.dispatcher) {
        val vm = viewModel()
        vm.onIntent(ForgotPasswordIntent.EmailChanged("neo@"))
        assertFalse(vm.state.value.canSubmit)
        vm.onIntent(ForgotPasswordIntent.Submit)

        assertTrue(vm.state.value.emailInvalid)
        assertTrue(sentTo.isEmpty())
    }

    @Test
    fun `critere - erreur reseau ou serveur, message pour reessayer`() = runTest(main.dispatcher) {
        answer = ResetLinkResult.Failed(FailureReason.OFFLINE)
        val vm = viewModel()
        vm.onIntent(ForgotPasswordIntent.EmailChanged(EMAIL))
        vm.onIntent(ForgotPasswordIntent.Submit)

        assertFalse(vm.state.value.sent)
        assertEquals(AuthMessage(R.string.auth_error_offline), vm.state.value.error)
        assertEquals(EMAIL, vm.state.value.email)
    }

    @Test
    fun `l'adresse n'apparait pas dans les logs`() {
        val vm = viewModel()
        vm.onIntent(ForgotPasswordIntent.EmailChanged(EMAIL))
        assertFalse(vm.state.value.toString().contains(EMAIL))
    }
}

class ResetPasswordViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private var answer: PasswordResetResult = PasswordResetResult.Success
    private var calls = 0
    private val repository = PasswordResetRepository { _, _, _ -> calls++; answer }
    private fun viewModel(token: String? = TOKEN) =
        ResetPasswordViewModel(SavedStateHandle(mapOf(ResetPasswordViewModel.ARG_TOKEN to token)), ResetPassword(repository))

    private fun ResetPasswordViewModel.fill(password: String = NEW, confirmation: String = password) {
        onIntent(ResetPasswordIntent.PasswordChanged(password))
        onIntent(ResetPasswordIntent.ConfirmationChanged(confirmation))
        onIntent(ResetPasswordIntent.ConfirmationLeft)
    }

    @Test
    fun `critere - le lien ouvre un ecran de nouveau mot de passe avec sa confirmation`() {
        val vm = viewModel()
        assertNull(vm.state.value.linkProblem)
        vm.fill(confirmation = "$NEW!")
        assertTrue(vm.state.value.confirmationMismatch)
        assertFalse(vm.state.value.canSubmit)
    }

    @Test
    fun `critere - 12 caracteres dont majuscule, minuscule, chiffre et caractere special`() {
        val vm = viewModel()
        listOf("Soleil-2026", "soleil-dijon-2026", "SOLEIL-DIJON-2026", "Soleil-Dijon-Ete", "SoleilDijon2026").forEach { weak ->
            vm.fill(weak)
            assertFalse(weak, vm.state.value.canSubmit)
        }
        vm.fill(NEW)
        assertTrue(vm.state.value.canSubmit)
    }

    @Test
    fun `critere - une fois modifie, retour a la connexion`() = runTest(main.dispatcher) {
        val vm = viewModel().apply { fill() }
        vm.onIntent(ResetPasswordIntent.Submit)
        assertEquals(ResetPasswordEffect.Done, vm.effects.first())
        assertEquals(1, calls)
    }

    @Test
    fun `critere - lien expire ou deja utilise, message clair et nouvelle demande`() = runTest(main.dispatcher) {
        mapOf(
            PasswordResetResult.ExpiredLink to LinkProblem.EXPIRED,
            PasswordResetResult.UsedLink to LinkProblem.USED,
            PasswordResetResult.InvalidLink to LinkProblem.INVALID,
        ).forEach { (result, problem) ->
            answer = result
            val vm = viewModel().apply { fill() }
            vm.onIntent(ResetPasswordIntent.Submit)
            assertEquals(problem, vm.state.value.linkProblem)
            assertEquals("la saisie est oubliée", "", vm.state.value.password)

            vm.onIntent(ResetPasswordIntent.NewLinkClicked)
            assertEquals(ResetPasswordEffect.RequestNewLink, vm.effects.first())
        }
    }

    @Test
    fun `un lien sans jeton est invalide, sans appel`() {
        val vm = viewModel(token = null)
        assertEquals(LinkProblem.INVALID, vm.state.value.linkProblem)
        vm.fill()
        vm.onIntent(ResetPasswordIntent.Submit)
        assertEquals(0, calls)
    }

    @Test
    fun `critere - erreur reseau ou serveur, message pour reessayer`() = runTest(main.dispatcher) {
        answer = PasswordResetResult.Failed(FailureReason.SERVER)
        val vm = viewModel().apply { fill() }
        vm.onIntent(ResetPasswordIntent.Submit)
        assertEquals(AuthMessage(R.string.auth_error_server), vm.state.value.banner)
        assertEquals("la saisie est gardée", NEW, vm.state.value.password)
        assertTrue(vm.state.value.canSubmit)
    }

    @Test
    fun `les mots de passe n'apparaissent pas dans les logs`() {
        val vm = viewModel().apply { fill() }
        assertFalse(vm.state.value.toString().contains(NEW))
    }
}
