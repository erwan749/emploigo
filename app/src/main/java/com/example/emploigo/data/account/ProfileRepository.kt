package com.example.emploigo.data.account

import com.example.emploigo.data.auth.AccountResponse
import com.example.emploigo.data.remote.authorized
import com.example.emploigo.data.session.SessionManager
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable

/** Ce que les écrans Paramètres (22) et Mon profil (18) montrent du compte. */
data class Profile(val username: String, val avatar: String)

interface ProfileSource {
    /** `GET /api/me`. */
    suspend fun profile(): Result<Profile>

    /** `PATCH /api/me` : change l'avatar (« AVATAR_1 »…) et renvoie le profil à jour. */
    suspend fun updateAvatar(avatar: String): Result<Profile>
}

@Serializable
private data class AvatarRequest(val avatar: String)

class ProfileRepository(private val client: HttpClient, private val session: SessionManager) : ProfileSource {
    override suspend fun profile(): Result<Profile> = call {
        session.authorized { auth -> client.get("/api/me") { auth() }.body() }
    }

    override suspend fun updateAvatar(avatar: String): Result<Profile> = call {
        session.authorized { auth ->
            client.patch("/api/me") {
                auth()
                contentType(ContentType.Application.Json)
                setBody(AvatarRequest(avatar))
            }.body()
        }
    }

    private suspend fun call(request: suspend () -> AccountResponse): Result<Profile> = try {
        val account = request()
        Result.success(Profile(account.username, account.avatar))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
