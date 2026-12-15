package com.example.emploigo.data.search

import com.example.emploigo.data.history.toFailureReason
import com.example.emploigo.data.remote.EstablishmentApi
import com.example.emploigo.domain.search.CompanyResult
import com.example.emploigo.domain.search.CompanySearch
import com.example.emploigo.domain.search.CompanySearchResult
import kotlinx.coroutines.CancellationException

/** Recherche d'entreprises via `GET /api/establishments?q=` (sans accent ni casse, fautes tolérées). */
class CompanySearchImpl(private val api: EstablishmentApi) : CompanySearch {
    override suspend fun search(text: String): CompanySearchResult = try {
        val page = api.search(text, PAGE_SIZE)
        CompanySearchResult.Found(
            companies = page.items.map { CompanyResult(it.siret, it.name, it.sector, it.commune?.takeIf(String::isNotBlank)) },
            total = page.total,
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        CompanySearchResult.Failed(e.toFailureReason())
    }

    companion object {
        /** Les 30 plus pertinentes : au-delà, il vaut mieux préciser la recherche. */
        const val PAGE_SIZE = 30
    }
}
