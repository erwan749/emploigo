package com.example.emploigo.ui.signup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.emploigo.AppGraph
import com.example.emploigo.R
import com.example.emploigo.domain.account.PasswordPolicy
import com.example.emploigo.data.auth.AuthFailure
import com.example.emploigo.data.auth.AuthRepository
import com.example.emploigo.data.auth.authFailure
import com.example.emploigo.ui.auth.AuthMessage
import com.example.emploigo.ui.auth.genericMessage
import com.example.emploigo.ui.components.Avatar
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Délai entre deux envois de code (règle de l'API : au plus un par minute). */
private const val RESEND_DELAY_SECONDS = 60

class SignupViewModel(private val auth: AuthRepository = AppGraph.auth) : ViewModel() {
    private val _state = MutableStateFlow(SignupUiState())
    val state: StateFlow<SignupUiState> = _state.asStateFlow()

    private val _effects = Channel<SignupEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private var countdown: Job? = null

    fun onIntent(intent: SignupIntent) {
        when (intent) {
            // Changer l'adresse ou le mot de passe après l'envoi du code abandonne l'inscription ouverte.
            is SignupIntent.EmailChanged -> _state.update { it.copy(email = intent.value, error = null, registrationId = null) }
            is SignupIntent.PasswordChanged -> _state.update { it.copy(password = intent.value, error = null, registrationId = null) }
            is SignupIntent.ConfirmationChanged -> _state.update { it.copy(confirmation = intent.value, error = null) }
            is SignupIntent.TermsChanged -> _state.update { it.copy(termsAccepted = intent.value) }
            SignupIntent.EmailLeft -> _state.update { it.copy(emailTouched = true) }
            SignupIntent.PasswordLeft -> _state.update { it.copy(passwordTouched = true) }
            SignupIntent.ConfirmationLeft -> _state.update { it.copy(confirmationTouched = true) }
            SignupIntent.SubmitCredentials -> submitCredentials()

            is SignupIntent.CodeChanged -> _state.update {
                it.copy(code = PasswordPolicy.codeDigits(intent.value), codeError = null, error = null)
            }
            SignupIntent.SubmitCode -> submitCode()
            SignupIntent.ResendCode -> resendCode()
            SignupIntent.ChangeEmail -> {
                countdown?.cancel()
                // L'inscription en cours est abandonnée : « Continuer » en ouvrira une nouvelle.
                _state.update { it.copy(registrationId = null, code = "", codeError = null, codeInfo = null, resendSecondsLeft = 0) }
                send(SignupEffect.BackToCredentials)
            }

            is SignupIntent.UsernameChanged -> _state.update { it.copy(username = intent.value, usernameError = null, error = null) }
            SignupIntent.UsernameLeft -> _state.update { it.copy(usernameTouched = true) }
            SignupIntent.OpenAvatarPicker -> {
                _state.update { it.copy(pendingAvatar = it.avatar) }
                send(SignupEffect.GoToAvatarPicker)
            }
            SignupIntent.CreateAccount -> createAccount()
            is SignupIntent.StartFromGoogle -> _state.update {
                if (it.registrationId == intent.registrationId) it
                else SignupUiState(registrationId = intent.registrationId, fromGoogle = true)
            }

            is SignupIntent.AvatarPicked -> _state.update { it.copy(pendingAvatar = intent.avatar) }
            SignupIntent.RandomAvatar -> _state.update { state ->
                state.copy(pendingAvatar = Avatar.entries.filter { it != state.pendingAvatar }.random())
            }
            SignupIntent.ConfirmAvatar -> {
                _state.update { it.copy(avatar = it.pendingAvatar) }
                send(SignupEffect.BackToProfile)
            }
        }
    }

    // --- Écran 06 ------------------------------------------------------------------------------

    private fun submitCredentials() {
        val current = _state.value
        if (!current.canSubmitCredentials) {
            _state.update { it.copy(emailTouched = true, passwordTouched = true, confirmationTouched = true) }
            return
        }
        // Retour depuis l'écran 07 sans changer l'adresse : l'inscription ouverte reste valable.
        if (current.registrationId != null) {
            send(SignupEffect.GoToCode)
            return
        }
        launchLoading {
            auth.signup(current.email, current.password, current.confirmation)
                .onSuccess { registrationId ->
                    _state.update { it.copy(registrationId = registrationId, code = "", codeInfo = null) }
                    startResendCountdown()
                    send(SignupEffect.GoToCode)
                }
                .onFailure { error ->
                    val failure = error.authFailure
                    val message = when ((failure as? AuthFailure.Api)?.code) {
                        "WEAK_PASSWORD" -> AuthMessage(R.string.signup_error_weak_password)
                        "INVALID_INPUT" -> AuthMessage(R.string.signup_error_invalid_input)
                        else -> failure.genericMessage()
                    }
                    _state.update { it.copy(error = message) }
                }
        }
    }

    // --- Écran 07 ------------------------------------------------------------------------------

    private fun submitCode() {
        val current = _state.value
        val registrationId = current.registrationId ?: return send(SignupEffect.BackToCredentials)
        if (!current.canSubmitCode) return
        launchLoading {
            auth.verifyCode(registrationId, current.code)
                .onSuccess { send(SignupEffect.GoToProfile) }
                .onFailure { error -> onRegistrationFailure(error.authFailure, codeScreen = true) }
        }
    }

    private fun resendCode() {
        val registrationId = _state.value.registrationId ?: return
        if (_state.value.resendSecondsLeft > 0 || _state.value.loading) return
        launchLoading {
            auth.resendCode(registrationId)
                .onSuccess {
                    _state.update { it.copy(code = "", codeError = null, codeInfo = AuthMessage(R.string.code_resent)) }
                    startResendCountdown()
                }
                .onFailure { error -> onRegistrationFailure(error.authFailure, codeScreen = true) }
        }
    }

    private fun startResendCountdown() {
        countdown?.cancel()
        countdown = viewModelScope.launch {
            for (left in RESEND_DELAY_SECONDS downTo 0) {
                _state.update { it.copy(resendSecondsLeft = left) }
                if (left > 0) delay(1_000)
            }
        }
    }

    // --- Écran 08 ------------------------------------------------------------------------------

    private fun createAccount() {
        val current = _state.value
        val registrationId = current.registrationId ?: return send(SignupEffect.BackToCredentials)
        if (!current.canCreateAccount) {
            _state.update { it.copy(usernameTouched = true) }
            return
        }
        launchLoading {
            auth.confirm(registrationId, current.username, current.avatar.id, acceptedTerms = if (current.fromGoogle) true else null)
                .onSuccess { send(SignupEffect.GoToMap) }
                .onFailure { error ->
                    val failure = error.authFailure
                    when ((failure as? AuthFailure.Api)?.code) {
                        "USERNAME_UNAVAILABLE" -> _state.update { it.copy(usernameError = AuthMessage(R.string.profile_error_username_taken)) }
                        "INVALID_USERNAME" -> _state.update { it.copy(usernameError = AuthMessage(R.string.profile_username_rule)) }
                        "ACCOUNT_ALREADY_EXISTS" -> _state.update { it.copy(error = AuthMessage(R.string.profile_error_account_exists)) }
                        else -> onRegistrationFailure(failure, codeScreen = false)
                    }
                }
        }
    }

    // --- Commun --------------------------------------------------------------------------------

    private fun onRegistrationFailure(failure: AuthFailure, codeScreen: Boolean) {
        val api = failure as? AuthFailure.Api
        when (api?.code) {
            "INVALID_CODE" -> _state.update {
                it.copy(codeError = AuthMessage(R.string.code_error_invalid, api.remainingAttempts ?: 0))
            }
            "CODE_EXPIRED" -> _state.update { it.copy(codeError = AuthMessage(R.string.code_error_expired)) }
            "CODE_ATTEMPTS_EXCEEDED" -> _state.update { it.copy(codeError = AuthMessage(R.string.code_error_attempts)) }
            "MAIL_RECENTLY_SENT" -> _state.update { it.copy(codeInfo = AuthMessage(R.string.code_error_recently_sent)) }
            "NO_PENDING_REGISTRATION" -> {
                // Inscription expirée (24 h) ou supprimée : on repart de l'écran 06, champs remplis.
                _state.update { it.copy(registrationId = null, code = "", error = AuthMessage(R.string.signup_error_expired)) }
                send(SignupEffect.BackToCredentials)
            }
            "EMAIL_NOT_VERIFIED" -> send(SignupEffect.GoToCode)
            else -> _state.update {
                if (codeScreen) it.copy(codeError = failure.genericMessage()) else it.copy(error = failure.genericMessage())
            }
        }
    }

    private fun launchLoading(block: suspend () -> Unit) {
        if (_state.value.loading) return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                block()
            } finally {
                _state.update { it.copy(loading = false) }
            }
        }
    }

    private fun send(effect: SignupEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }
}
