package com.example.emploigo.data

import com.example.emploigo.data.model.EstablishmentName
import com.example.emploigo.data.model.EstablishmentPage
import com.example.emploigo.data.model.EstablishmentPoint
import com.example.emploigo.data.model.MapFilters
import kotlinx.coroutines.flow.SharedFlow
import org.maplibre.spatialk.geojson.BoundingBox

/**
 * Ce dont l'écran carte a besoin dans la couche Data. [EstablishmentRepository] le fournit ;
 * les tests du MapViewModel le remplacent par un faux, sans réseau.
 */
interface MapSource : EstablishmentSource, FavoritesSource {
    /** Changements de favoris confirmés par l'API (l'aperçu ouvert se met à jour). */
    val favoriteChanges: SharedFlow<FavoriteChange>

    /** Les points de la zone visible qui correspondent aux filtres (aucun filtre = toutes les entreprises). */
    suspend fun points(box: BoundingBox, filters: MapFilters = MapFilters()): Result<List<EstablishmentPoint>>

    /** Les noms des entreprises à étiqueter sur la carte. */
    suspend fun names(sirets: List<String>): Result<List<EstablishmentName>>

    /** Une page de la liste de la zone visible (filtrée), les plus proches du centre d'abord. */
    suspend fun page(
        box: BoundingBox,
        page: Int,
        pageSize: Int = EstablishmentRepository.PAGE_SIZE,
        filters: MapFilters = MapFilters(),
    ): Result<EstablishmentPage>

    /** Métiers proposés pour le texte tapé dans « Métier » (écran 14). */
    suspend fun suggestJobs(text: String): Result<List<String>>
}
