package com.example.emploigo.ui.auth

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.emploigo.BuildConfig
import com.example.emploigo.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

private const val TAG = "GoogleSignIn"

/** Résultat de la fenêtre Google : un idToken à envoyer à l'API, ou un message (null = annulé). */
data class GoogleSignInResult(val idToken: String?, val error: AuthMessage?)

/**
 * Ouvre « Se connecter avec Google » (Credential Manager) et renvoie l'idToken.
 * L'app ne garde rien de Google : elle transmet le jeton à `POST /api/auth/google`, qui le vérifie.
 * Doit être appelée avec le Context d'une Activity (la fenêtre s'affiche par-dessus).
 */
suspend fun requestGoogleIdToken(context: Context): GoogleSignInResult {
    val clientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
    if (clientId.isBlank()) return GoogleSignInResult(null, AuthMessage(R.string.google_not_configured))
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(GetSignInWithGoogleOption.Builder(clientId).build())
        .build()
    return try {
        val credential = CredentialManager.create(context).getCredential(context, request).credential
        if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            GoogleSignInResult(GoogleIdTokenCredential.createFrom(credential.data).idToken, null)
        } else {
            GoogleSignInResult(null, AuthMessage(R.string.google_error_refused))
        }
    } catch (e: GetCredentialCancellationException) {
        GoogleSignInResult(null, null)
    } catch (e: NoCredentialException) {
        GoogleSignInResult(null, AuthMessage(R.string.google_error_no_account))
    } catch (e: GoogleIdTokenParsingException) {
        Log.w(TAG, "Jeton Google illisible", e)
        GoogleSignInResult(null, AuthMessage(R.string.google_error_refused))
    } catch (e: GetCredentialException) {
        // Ex. « [28444] Developer console is not set up correctly » : empreinte SHA-1 absente côté Google Cloud.
        Log.w(TAG, "Fenêtre Google en échec : ${e.type} ${e.message}", e)
        GoogleSignInResult(null, AuthMessage(R.string.google_error_refused))
    }
}
