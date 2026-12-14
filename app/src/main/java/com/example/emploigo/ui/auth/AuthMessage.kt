package com.example.emploigo.ui.auth

import android.annotation.SuppressLint
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.example.emploigo.R
import com.example.emploigo.data.LoadFailure
import com.example.emploigo.data.auth.AuthFailure
import com.example.emploigo.domain.account.FailureReason

/**
 * Un texte à afficher, choisi par le ViewModel et traduit par l'écran (le ViewModel ne connaît pas Context).
 * Avec [quantity], [id] désigne un `<plurals>` et [arg] le nombre à insérer.
 */
data class AuthMessage(@StringRes val id: Int, val arg: Any? = null, val quantity: Int? = null) {
    companion object {
        /** Texte au pluriel selon [count] (« Encore 1 essai » / « Encore 2 essais »). */
        @SuppressLint("ResourceType")
        fun plural(@PluralsRes id: Int, count: Int) = AuthMessage(id, count, quantity = count)
    }
}

// Avec quantity, id est un R.plurals : l'annotation @StringRes ne peut pas le dire, d'où la suppression.
@SuppressLint("ResourceType")
@Composable
fun AuthMessage.text(): String = when {
    quantity != null -> pluralStringResource(id, quantity, arg ?: quantity)
    arg == null -> stringResource(id)
    else -> stringResource(id, arg)
}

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

/** Même rôle que [genericMessage], pour les écrans qui ne voient que le domain (sécurité du compte). */
fun FailureReason.message() = AuthMessage(
    when (this) {
        FailureReason.OFFLINE -> R.string.auth_error_offline
        FailureReason.TIMEOUT -> R.string.auth_error_timeout
        FailureReason.RATE_LIMITED -> R.string.auth_error_rate_limited
        // Session perdue : AppNavHost renvoie à la connexion ; le message ne reste qu'un instant.
        FailureReason.SERVER, FailureReason.SIGNED_OUT -> R.string.auth_error_server
    },
)
