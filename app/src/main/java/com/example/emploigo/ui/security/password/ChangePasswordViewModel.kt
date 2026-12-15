package com.example.emploigo.ui.security.password

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.emploigo.AppGraph
import com.example.emploigo.R
import com.example.emploigo.domain.account.ChangePassword
import com.example.emploigo.domain.account.PasswordChangeResult
import com.example.emploigo.domain.account.PasswordLockState
import com.example.emploigo.ui.auth.AuthMessage
import com.example.emploigo.ui.auth.message
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Heure de fin du blocage, au format court français : « 14 h 32 ». */
private val LOCK_TIME = DateTimeFormatter.ofPattern("H' h 'mm", Locale.FRENCH)

class ChangePasswordViewModel(
    private val changePassword: ChangePassword = AppGraph.changePassword,
    private val lock: PasswordLockState = AppGraph.passwordLock,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    private val _state = MutableStateFlow(ChangePasswordUiState())
    val state: StateFlow<ChangePasswordUiState> = _state.asStateFlow()

    private val _effects = Channel<ChangePasswordEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private var unlockJob: Job? = null

    init {
        // Blocage encore en cours depuis une visite précédente de l'écran (design D4).
        lock.activeAt(clock.instant())?.let(::startLock)
    }

    fun onIntent(intent: ChangePasswordIntent) {
        when (intent) {
            is ChangePasswordIntent.CurrentChanged ->
                _state.update { it.copy(currentPassword = intent.value, currentError = null) }
            is ChangePasswordIntent.NewChanged ->
                _state.update { it.copy(newPassword = intent.value, newError = null) }
            is ChangePasswordIntent.ConfirmationChanged ->
                _state.update { it.copy(confirmation = intent.value) }
            ChangePasswordIntent.ConfirmationLeft -> _state.update { it.copy(confirmationTouched = true) }
            ChangePasswordIntent.Submit -> submit()
        }
    }

    private fun submit() {
        val current = _state.value
        if (!current.canSubmit) {
            _state.update { it.copy(confirmationTouched = true) }
            return
        }
        _state.update { it.copy(loading = true, currentError = null, newError = null, banner = null) }
        viewModelScope.launch {
            val result = changePassword(current.currentPassword, current.newPassword, current.confirmation)
            _state.update { it.copy(loading = false) }
            handle(result)
        }
    }

    private suspend fun handle(result: PasswordChangeResult) {
        when (result) {
            PasswordChangeResult.Success -> {
                lock.clear()
                // Les mots de passe ne restent pas en mémoire une fois changés.
                _state.value = ChangePasswordUiState()
                _effects.send(ChangePasswordEffect.Done)
            }
            is PasswordChangeResult.WrongCurrentPassword -> _state.update {
                it.copy(
                    currentError = result.remainingAttempts?.let { n ->
                        AuthMessage.plural(R.plurals.password_error_current_remaining, n)
                    } ?: AuthMessage(R.string.password_error_current),
                )
            }
            is PasswordChangeResult.Locked -> {
                lock.lockUntil(result.until)
                startLock(result.until)
            }
            PasswordChangeResult.SamePassword ->
                _state.update { it.copy(newError = AuthMessage(R.string.password_error_same)) }
            PasswordChangeResult.WeakPassword ->
                _state.update { it.copy(newError = AuthMessage(R.string.signup_error_weak_password)) }
            PasswordChangeResult.ConfirmationMismatch ->
                _state.update { it.copy(confirmationTouched = true) }
            PasswordChangeResult.MissingCurrentPassword, PasswordChangeResult.InvalidInput ->
                _state.update { it.copy(banner = AuthMessage(R.string.signup_error_invalid_input)) }
            // Les champs restent remplis : le jeune réessaie sans tout retaper.
            is PasswordChangeResult.Failed -> _state.update { it.copy(banner = result.reason.message()) }
        }
    }

    /** Bloque le bouton jusqu'à [until], puis le libère tout seul. */
    private fun startLock(until: Instant) {
        val time = until.atZone(clock.zone).format(LOCK_TIME)
        _state.update { it.copy(lockedUntil = until, banner = AuthMessage(R.string.password_error_locked, time)) }
        unlockJob?.cancel()
        unlockJob = viewModelScope.launch {
            delay(Duration.between(clock.instant(), until).toMillis().coerceAtLeast(0))
            lock.clear()
            _state.update { it.copy(lockedUntil = null, banner = null) }
        }
    }
}
