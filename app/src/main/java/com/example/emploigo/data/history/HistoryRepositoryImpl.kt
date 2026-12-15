package com.example.emploigo.data.history

import com.example.emploigo.data.LoadFailure
import com.example.emploigo.data.remote.NotSignedInException
import com.example.emploigo.data.toLoadFailure
import com.example.emploigo.domain.account.FailureReason
import com.example.emploigo.domain.history.HistoryChangeResult
import com.example.emploigo.domain.history.HistoryEntry
import com.example.emploigo.domain.history.HistoryLoadResult
import com.example.emploigo.domain.history.HistoryPage
import com.example.emploigo.domain.history.HistoryRepository
import io.ktor.client.plugins.ResponseException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import java.time.OffsetDateTime

/** L'historique côté API : traduit les réponses de /api/history en résultats du domain. */
class HistoryRepositoryImpl(private val api: HistoryApi) : HistoryRepository {

    override suspend fun page(page: Int, pageSize: Int): HistoryLoadResult =
        call({ HistoryLoadResult.Loaded(api.page(page, pageSize).toModel()) }, HistoryLoadResult::Failed)

    override suspend fun remove(siret: String): HistoryChangeResult =
        call({ api.remove(siret); HistoryChangeResult.Done }, HistoryChangeResult::Failed)

    override suspend fun clear(): HistoryChangeResult =
        call({ api.clear(); HistoryChangeResult.Done }, HistoryChangeResult::Failed)

    private suspend fun <T> call(block: suspend () -> T, failed: (FailureReason) -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        failed(e.toFailureReason())
    }
}

/** Erreur d'appel à l'API traduite pour le domain (partagée avec la recherche d'entreprises). */
internal fun Exception.toFailureReason(): FailureReason = when {
    this is NotSignedInException -> FailureReason.SIGNED_OUT
    this is ResponseException && response.status == HttpStatusCode.Unauthorized -> FailureReason.SIGNED_OUT
    this is ResponseException && response.status == HttpStatusCode.TooManyRequests -> FailureReason.RATE_LIMITED
    else -> when (toLoadFailure()) {
        LoadFailure.OFFLINE -> FailureReason.OFFLINE
        LoadFailure.TIMEOUT -> FailureReason.TIMEOUT
        LoadFailure.SERVER, LoadFailure.NOT_FOUND -> FailureReason.SERVER
    }
}

internal fun HistoryPageDto.toModel() = HistoryPage(
    entries = items.map { item ->
        val summary = item.establishment.toModel()
        HistoryEntry(summary.siret, summary.name, summary.sector, summary.commune, OffsetDateTime.parse(item.lastViewedAt).toInstant(), item.views)
    },
    page = page,
    total = total,
)
