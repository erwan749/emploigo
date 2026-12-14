package com.example.emploigo.data.auth

import com.example.emploigo.data.session.SessionManager

/**
 * Point d'entrée des écrans de connexion et d'inscription. Chaque fonction renvoie un [Result] :
 * en cas d'échec, `exceptionOrNull()?.authFailure` dit quoi afficher.
 * Une connexion réussie ouvre la session ([SessionManager.open]).
 */
class AuthRepository(
    private val api: AuthApi,
    private val session: SessionManager,
) {
    suspend fun login(identifier: String, password: String, remember: Boolean): Result<Unit> = authCall {
        session.open(api.login(LoginRequest(identifier.trim(), password)), remember)
    }

    /** Écran 06. */
    suspend fun signup(email: String, password: String, confirmation: String): Result<String> = authCall {
        api.signup(SignupRequest(email.trim(), password, confirmation, acceptedTerms = true)).registrationId
    }

    /** Écran 07. */
    suspend fun verifyCode(registrationId: String, code: String): Result<Unit> = authCall {
        api.verify(VerifyCodeRequest(registrationId, code))
    }

    suspend fun resendCode(registrationId: String): Result<Unit> = authCall { api.resend(registrationId); Unit }

    /** Écran 08 : crée le compte et garde la session (inscription = « se souvenir de moi »). */
    suspend fun confirm(registrationId: String, username: String, avatar: String, acceptedTerms: Boolean?): Result<Unit> = authCall {
        session.open(api.confirm(ConfirmSignupRequest(registrationId, username.trim(), avatar, acceptedTerms)), remember = true)
    }

    /** « Continuer avec Google » : connecté, ou inscription à compléter (écran 08). */
    suspend fun google(idToken: String): Result<GoogleRegistrationResponse?> = authCall {
        when (val outcome = api.google(idToken)) {
            is GoogleOutcome.SignedIn -> { session.open(outcome.session, remember = true); null }
            is GoogleOutcome.ProfileRequired -> outcome.registration
        }
    }
}
