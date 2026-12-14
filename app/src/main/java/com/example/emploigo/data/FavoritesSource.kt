package com.example.emploigo.data

import com.example.emploigo.data.model.EstablishmentSummary
import kotlinx.coroutines.flow.StateFlow

/**
 * Ce dont le Carnet de bord (écran 15) et Mes favoris (écran 17) ont besoin dans la couche Data.
 * [EstablishmentRepository] le fournit ; les tests des ViewModels le remplacent par un faux.
 */
interface FavoritesSource {
    /** SIRET des favoris, à jour partout dans l'app (un cœur touché ailleurs se voit ici). */
    val favorites: StateFlow<Set<String>>

    /** Recharge les favoris depuis l'API, les plus récents d'abord. */
    suspend fun loadFavorites(): Result<List<EstablishmentSummary>>

    /** Ajoute ou retire un favori ; [favorites] change tout de suite et revient en arrière si l'API refuse. */
    suspend fun setFavorite(siret: String, favorite: Boolean): Result<Boolean>
}
