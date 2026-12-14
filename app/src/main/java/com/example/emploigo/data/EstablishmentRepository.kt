package com.example.emploigo.data

import com.example.emploigo.AppGraph
import com.example.emploigo.data.model.EstablishmentDetail
import com.example.emploigo.data.model.EstablishmentName
import com.example.emploigo.data.model.EstablishmentPage
import com.example.emploigo.data.model.EstablishmentSummary
import com.example.emploigo.data.model.EstablishmentPoint
import com.example.emploigo.data.model.MapFilters
import com.example.emploigo.data.remote.jobLabels
import com.example.emploigo.data.remote.EstablishmentApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.asSharedFlow
import org.maplibre.spatialk.geojson.BoundingBox

/** Un favori ajouté ou retiré, confirmé par l'API. */
data class FavoriteChange(val siret: String, val isFavorite: Boolean)

/**
 * Accès aux entreprises. Une seule instance pour toute l'app ([AppGraph.establishments]) : ainsi un
 * favori changé quelque part (fiche, aperçu, liste) se voit partout, par [favorites] et [favoriteChanges].
 */
class EstablishmentRepository(
    private val api: EstablishmentApi = EstablishmentApi(AppGraph.session),
) : MapSource {
    private val _favoriteChanges = MutableSharedFlow<FavoriteChange>(extraBufferCapacity = 16)
    override val favoriteChanges: SharedFlow<FavoriteChange> = _favoriteChanges.asSharedFlow()

    private val _favorites = MutableStateFlow<Set<String>>(emptySet())

    /** SIRET des favoris du jeune, tels que l'app les connaît (chargés par [loadFavorites]). */
    override val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    /** Les points de la zone visible qui correspondent aux filtres (aucun filtre = toutes les entreprises). */
    override suspend fun points(box: BoundingBox, filters: MapFilters): Result<List<EstablishmentPoint>> {
        return try{
             Result.success(api.points(box, filters).items.map { it.toModel() })
        }
        catch (e : CancellationException){
            throw e
        }
        catch (e : Exception){
            Result.failure(e)
        }
    }
    override suspend fun names(sirets: List<String>): Result<List<EstablishmentName>> {
        if (sirets.isEmpty()) return Result.success(emptyList())
        return try {
            Result.success(api.summaries(sirets.take(50)).items.map { it.toModel() })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * La fiche d'une entreprise. Ne lève jamais d'exception (sauf l'annulation de la coroutine) :
     * un échec arrive en [Result.failure], à classer avec [toLoadFailure] (hors-ligne, délai, introuvable…).
     */
    override suspend fun detail(siret: String): Result<EstablishmentDetail> =
        load { api.detail(siret).toModel() }.onSuccess { mark(siret, it.isFavorite) }

    /** Une page de la liste de la zone visible (filtrée), les plus proches du centre d'abord. */
    override suspend fun page(
        box: BoundingBox,
        page: Int,
        pageSize: Int,
        filters: MapFilters,
    ): Result<EstablishmentPage> = load { api.page(box, filters, page, pageSize).toModel() }

    /** Métiers proposés pour le texte tapé ; liste vide sous 2 lettres, sans appeler l'API. */
    override suspend fun suggestJobs(text: String): Result<List<String>> {
        val typed = text.trim()
        if (typed.length < MIN_SUGGESTION_LENGTH) return Result.success(emptyList())
        return load { api.suggestions(typed).jobLabels() }
    }

    /** Recharge les favoris depuis l'API et met [favorites] à jour. */
    override suspend fun loadFavorites(): Result<List<EstablishmentSummary>> =
        load { api.favorites().items.filter { it.favorite }.map { it.establishment.toModel() } }
            .onSuccess { list -> _favorites.value = list.map { it.siret }.toSet() }

    /**
     * Ajoute ou retire l'entreprise des favoris ; renvoie l'état confirmé par l'API.
     * [favorites] change tout de suite (cœur rempli sans attendre) et revient en arrière en cas d'échec.
     */
    override suspend fun setFavorite(siret: String, favorite: Boolean): Result<Boolean> {
        val before = siret in _favorites.value
        mark(siret, favorite)
        return load { api.setFavorite(siret, favorite).favorite }
            .onSuccess {
                mark(siret, it)
                _favoriteChanges.tryEmit(FavoriteChange(siret, it))
            }
            .onFailure { mark(siret, before) }
    }

    private fun mark(siret: String, favorite: Boolean) {
        _favorites.update { if (favorite) it + siret else it - siret }
    }

    companion object {
        /** Taille d'une page de la liste (l'API en accepte 50 au plus). */
        const val PAGE_SIZE = 20

        /** L'API ne suggère rien sous 2 lettres. */
        const val MIN_SUGGESTION_LENGTH = 2
    }

    private suspend fun <T> load(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}