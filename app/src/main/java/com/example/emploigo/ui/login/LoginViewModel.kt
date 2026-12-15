package com.example.emploigo.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.emploigo.AppGraph
import com.example.emploigo.R
import com.example.emploigo.data.auth.AuthFailure
import com.example.emploigo.data.auth.AuthRepository
import com.example.emploigo.data.auth.authFailure
import com.example.emploigo.domain.account.SessionEndNotice
import com.example.emploigo.domain.account.SessionEndNotices
import com.example.emploigo.ui.auth.AuthMessage
import com.example.emploigo.ui.auth.genericMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Date d'effacement au format long français : « 24 décembre 2026 ». */
private val LONG_DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH)

private fun SessionEndNotice.message() = when (this) {
    is SessionEndNotice.AccountDeletionScheduled -> AuthMessage(R.string.login_notice_deletion, erasureDate.format(LONG_DATE))
    SessionEndNotice.PasswordReset -> AuthMessage(R.string.login_notice_reset)
}

private fun SessionEndNotice.title() = when (this) {
    is SessionEndNotice.AccountDeletionScheduled -> AuthMessage(R.string.login_notice_deletion_title)
    SessionEndNotice.PasswordReset -> AuthMessage(R.string.login_notice_reset_title)
}

class LoginViewModel(
    private val auth: AuthRepository = AppGraph.auth,
    notices: SessionEndNotices = AppGraph.sessionNotices,
) : ViewModel() {
    // La notice n'est lue qu'une fois : un second écran de connexion ne la remontre pas.
    private val _state = notices.consumeNotice().let { notice ->
        MutableStateFlow(LoginUiState(notice = notice?.message(), noticeTitle = notice?.title()))
    }
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    private val _effects = Channel<LoginEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    fun onIntent(intent: LoginIntent) {
        when (intent) {
            is LoginIntent.IdentifierChanged -> _state.update { it.copy(identifier = intent.value, error = null) }
            is LoginIntent.PasswordChanged -> _state.update { it.copy(password = intent.value, error = null) }
            LoginIntent.IdentifierLeft -> _state.update { it.copy(identifierTouched = true) }
            LoginIntent.PasswordLeft -> _state.update { it.copy(passwordTouched = true) }
            is LoginIntent.RememberChanged -> _state.update { it.copy(remember = intent.value) }
            LoginIntent.Submit -> submit()
            LoginIntent.GoogleClicked -> {
                _state.update { it.copy(googleLoading = true, error = null) }
                send(LoginEffect.LaunchGoogle)
            }
            is LoginIntent.GoogleResult -> google(intent)
            LoginIntent.SignupClicked -> send(LoginEffect.GoToSignup)
            LoginIntent.ForgotClicked -> send(LoginEffect.GoToForgotPassword)
        }
    }

    private fun submit() {
        val current = _state.value
        if (!current.canSubmit) {
            _state.update { it.copy(identifierTouched = true, passwordTouched = true) }
            return
        }
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            auth.login(current.identifier, current.password, current.remember)
                .onSuccess { send(LoginEffect.GoToMap) }
                .onFailure { error ->
                    val failure = error.authFailure
                    val message = if (failure is AuthFailure.Api && failure.code == "INVALID_CREDENTIALS") {
                        AuthMessage(R.string.login_error_credentials)
                    } else {
                        failure.genericMessage()
                    }
                    // Les champs gardent leur contenu (US : « les champs restent remplis »).
                    _state.update { it.copy(error = message) }
                }
            _state.update { it.copy(loading = false) }
        }
    }

    private fun google(result: LoginIntent.GoogleResult) {
        if (result.idToken == null) {
            _state.update { it.copy(googleLoading = false, error = result.error) }
            return
        }
        viewModelScope.launch {
            auth.google(result.idToken)
                .onSuccess { registration ->
                    send(if (registration == null) LoginEffect.GoToMap else LoginEffect.GoToGoogleProfile(registration.registrationId))
                }
                .onFailure { error ->
                    val failure = error.authFailure
                    val message = when ((failure as? AuthFailure.Api)?.code) {
                        "GOOGLE_NOT_CONFIGURED" -> AuthMessage(R.string.google_not_configured)
                        "GOOGLE_ACCOUNT_MISMATCH" -> AuthMessage(R.string.google_error_mismatch)
                        "INVALID_GOOGLE_TOKEN", "GOOGLE_EMAIL_NOT_VERIFIED" -> AuthMessage(R.string.google_error_refused)
                        else -> failure.genericMessage()
                    }
                    _state.update { it.copy(error = message) }
                }
            _state.update { it.copy(googleLoading = false) }
        }
    }

    private fun send(effect: LoginEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }
}
