package com.example.emploigo.domain.history

import com.example.emploigo.domain.account.FailureReason
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Une entreprise de l'historique : l'API l'ajoute à chaque ouverture de sa page (écran 13), sans
 * doublon (elle remonte en tête si elle est consultée de nouveau).
 */
data class HistoryEntry(
    val siret: String,
    val name: String,
    val sector: String,
    val commune: String?,
    val lastViewedAt: Instant,
    val views: Int,
)

/** Une page de l'historique, la consultation la plus récente d'abord. */
data class HistoryPage(val entries: List<HistoryEntry>, val page: Int, val total: Int) {
    fun hasMore(pageSize: Int): Boolean = (page + 1) * pageSize < total
}

sealed interface HistoryLoadResult {
    data class Loaded(val page: HistoryPage) : HistoryLoadResult
    data class Failed(val reason: FailureReason) : HistoryLoadResult
}

/** Résultat d'un effacement (une entreprise, ou tout l'historique). */
sealed interface HistoryChangeResult {
    data object Done : HistoryChangeResult
    data class Failed(val reason: FailureReason) : HistoryChangeResult
}

/**
 * L'historique des entreprises consultées. Toute implémentation (API, fake de test) rend les mêmes
 * résultats pour les mêmes situations, erreurs comprises (principe L).
 */
interface HistoryRepository {
    suspend fun page(page: Int, pageSize: Int): HistoryLoadResult
    suspend fun remove(siret: String): HistoryChangeResult
    suspend fun clear(): HistoryChangeResult
}

/** Les rubriques de l'écran Historique (Figma 24), de la plus récente à la plus ancienne. */
enum class HistoryPeriod { TODAY, THIS_WEEK, OLDER }

/** Aujourd'hui, les 6 jours d'avant, ou plus ancien, selon le jour à l'heure de l'appareil. */
fun periodOf(viewedAt: Instant, now: Instant, zone: ZoneId): HistoryPeriod {
    val today = LocalDate.ofInstant(now, zone)
    val day = LocalDate.ofInstant(viewedAt, zone)
    return when {
        !day.isBefore(today) -> HistoryPeriod.TODAY
        day.isAfter(today.minusDays(7)) -> HistoryPeriod.THIS_WEEK
        else -> HistoryPeriod.OLDER
    }
}

/** Les entrées rangées par rubrique, dans l'ordre reçu ; une rubrique vide n'apparaît pas. */
fun groupByPeriod(entries: List<HistoryEntry>, now: Instant, zone: ZoneId): List<Pair<HistoryPeriod, List<HistoryEntry>>> =
    entries.groupBy { periodOf(it.lastViewedAt, now, zone) }
        .toSortedMap()
        .map { (period, list) -> period to list }
