package com.example.emploigo.data.auth

import com.example.emploigo.data.remote.client
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType

/**
 * Appels HTTP de /api/auth. Les erreurs remontent en exceptions Ktor (expectSuccess = true).
 * [http] : le client de l'app ; les tests passent un client simulé (MockEngine).
 */
class AuthApi(private val http: HttpClient = client) {
    suspend fun login(body: LoginRequest): SessionResponse = post("/api/auth/login", body).body()

    suspend fun signup(body: SignupRequest): RegistrationResponse = post("/api/auth/signup", body).body()

    suspend fun resend(registrationId: String): RegistrationResponse =
        post("/api/auth/signup/resend", RegistrationIdRequest(registrationId)).body()

    suspend fun verify(body: VerifyCodeRequest) {
        post("/api/auth/signup/verify", body)
    }

    suspend fun confirm(body: ConfirmSignupRequest): SessionResponse = post("/api/auth/signup/confirm", body).body()

    /** Connexion (200, une session) ou premier passage (202, inscription à compléter). */
    suspend fun google(idToken: String): GoogleOutcome {
        val response = post("/api/auth/google", GoogleRequest(idToken))
        return if (response.status == HttpStatusCode.Accepted) {
            GoogleOutcome.ProfileRequired(response.body<GoogleRegistrationResponse>())
        } else {
            GoogleOutcome.SignedIn(response.body<SessionResponse>())
        }
    }

    suspend fun refresh(refreshToken: String): SessionResponse = post("/api/auth/refresh", RefreshRequest(refreshToken)).body()

    suspend fun logout(refreshToken: String) {
        post("/api/auth/logout", RefreshRequest(refreshToken))
    }

    /** Écran 05 : 202, que l'adresse ait un compte ou non. */
    suspend fun forgotPassword(email: String) {
        post("/api/auth/password/forgot", ForgotPasswordRequest(email))
    }

    /** Nouveau mot de passe avec le jeton du lien : 200, ou 400 / 410 si le lien ne vaut plus. */
    suspend fun resetPassword(body: ResetPasswordRequest): ResetPasswordResponse =
        post("/api/auth/password/reset", body).body()

    private suspend inline fun <reified T> post(path: String, body: T) = http.post(path) {
        contentType(ContentType.Application.Json)
        setBody(body)
    }
}

sealed interface GoogleOutcome {
    data class SignedIn(val session: SessionResponse) : GoogleOutcome
    data class ProfileRequired(val registration: GoogleRegistrationResponse) : GoogleOutcome
}
