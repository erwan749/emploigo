package com.example.emploigo.ui.auth

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.emploigo.R
import com.example.emploigo.data.LoadFailure
import com.example.emploigo.data.auth.AuthFailure

/** Un texte à afficher, choisi par le ViewModel et traduit par l'écran (le ViewModel ne connaît pas Context). */
data class AuthMessage(@StringRes val id: Int, val arg: Any? = null)

@Composable
fun AuthMessage.text(): String = if (arg == null) stringResource(id) else stringResource(id, arg)

/** Message des échecs réseau ou serveur, communs à tous les écrans de compte. */
fun AuthFailure.Network.message() = AuthMessage(
    when (reason) {
        LoadFailure.OFFLINE -> R.string.auth_error_offline
        LoadFailure.TIMEOUT -> R.string.auth_error_timeout
        LoadFailure.SERVER, LoadFailure.NOT_FOUND -> R.string.auth_error_server
    },
)

/** Repli pour un code d'erreur de l'API que l'écran ne traite pas lui-même. */
fun AuthFailure.genericMessage(): AuthMessage = when (this) {
    is AuthFailure.Network -> message()
    is AuthFailure.Api -> if (status == 429) AuthMessage(R.string.auth_error_rate_limited) else AuthMessage(R.string.auth_error_server)
}
