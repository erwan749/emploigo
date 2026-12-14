package com.example.emploigo.data

import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ResponseException
import io.ktor.http.HttpStatusCode
import java.io.IOException
import java.net.SocketTimeoutException

/**
 * Raison d'un échec de chargement, telle que l'interface doit l'expliquer.
 * Le détail technique (exception) reste dans la couche données.
 */
enum class LoadFailure {
    /** Pas de connexion internet (mode avion, réseau coupé, serveur injoignable). */
    OFFLINE,

    /** Le serveur n'a pas répondu à temps. */
    TIMEOUT,

    /** Le serveur a répondu par une erreur (4xx / 5xx). */
    SERVER,

    /** Ce qui est demandé n'existe pas (404), par exemple une entreprise retirée de la carte. */
    NOT_FOUND,
}

/** Classe une exception de Ktor / OkHttp dans une [LoadFailure]. */
fun Throwable.toLoadFailure(): LoadFailure = when (this) {
    is HttpRequestTimeoutException, is SocketTimeoutException -> LoadFailure.TIMEOUT
    is ClientRequestException ->
        if (response.status == HttpStatusCode.NotFound) LoadFailure.NOT_FOUND else LoadFailure.SERVER
    is ResponseException -> LoadFailure.SERVER
    is IOException -> LoadFailure.OFFLINE // UnknownHost, ConnectException… sont des IOException
    else -> LoadFailure.SERVER
}
