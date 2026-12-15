package com.example.emploigo.domain.account

import java.time.Instant
import java.time.LocalDate

/**
 * Pourquoi un appel du compte n'a pas abouti, du point de vue du jeune.
 * Le détail technique (exception, code HTTP) reste dans la couche data.
 */
enum class FailureReason {
    /** Pas de connexion internet. */
    OFFLINE,

    /** Le serveur n'a pas répondu à temps. */
    TIMEOUT,

    /** Erreur du serveur, ou réponse illisible. */
    SERVER,

    /** Trop de requêtes d'affilée (limiteur de l'API). */
    RATE_LIMITED,

    /** Plus de session valable : l'app renvoie à la connexion. */
    SIGNED_OUT,
}

/** Résultat d'un changement de mot de passe (écran 21 ter). */
sealed interface PasswordChangeResult {
    /** Mot de passe changé ; la nouvelle session est déjà enregistrée. */
    data object Success : PasswordChangeResult

    /** Mot de passe actuel vide : rien n'est envoyé. */
    data object MissingCurrentPassword : PasswordChangeResult

    /** Confirmation différente du nouveau mot de passe : rien n'est envoyé. */
    data object ConfirmationMismatch : PasswordChangeResult

    /** Le nouveau mot de passe ne respecte pas les règles (vérifié ici, puis par l'API). */
    data object WeakPassword : PasswordChangeResult

    /** Nouveau mot de passe identique à l'actuel (`SAME_PASSWORD`). */
    data object SamePassword : PasswordChangeResult

    /** Mot de passe actuel faux (`INVALID_CREDENTIALS`) ; essais restants s'ils sont connus. */
    data class WrongCurrentPassword(val remainingAttempts: Int?) : PasswordChangeResult

    /** Trop d'échecs : modification bloquée jusqu'à [until] (`PASSWORD_LOCKED`). */
    data class Locked(val until: Instant) : PasswordChangeResult

    /** L'API a refusé la saisie sans raison plus précise (`INVALID_INPUT`). */
    data object InvalidInput : PasswordChangeResult

    data class Failed(val reason: FailureReason) : PasswordChangeResult
}

/** Résultat d'une demande de suppression du compte (feuille 21 bis). */
sealed interface DeletionResult {
    /** Demande enregistrée : effacement définitif le [erasureDate] ; la session locale est déjà effacée. */
    data class Scheduled(val erasureDate: LocalDate) : DeletionResult

    /** Mot de passe vide : rien n'est envoyé. */
    data object MissingPassword : DeletionResult

    /** Case « Je comprends… » non cochée : rien n'est envoyé. */
    data object NotAcknowledged : DeletionResult

    /** Mot de passe refusé par l'API : le compte reste intact. */
    data object WrongPassword : DeletionResult

    /** Rien n'est enregistré : le compte reste actif. */
    data class Failed(val reason: FailureReason) : DeletionResult
}

/** Message à montrer sur l'écran de connexion après une fin de session voulue. */
sealed interface SessionEndNotice {
    data class AccountDeletionScheduled(val erasureDate: LocalDate) : SessionEndNotice

    /** Mot de passe changé par le lien « Mot de passe oublié » : se connecter avec le nouveau. */
    data object PasswordReset : SessionEndNotice
}
