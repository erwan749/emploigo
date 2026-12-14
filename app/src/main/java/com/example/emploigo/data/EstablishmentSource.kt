package com.example.emploigo.data

import com.example.emploigo.data.model.EstablishmentDetail

/**
 * Ce dont la fiche entreprise a besoin dans la couche Data. [EstablishmentRepository] le fournit ;
 * les tests du ViewModel le remplacent par un faux, sans réseau.
 */
interface EstablishmentSource {
    suspend fun detail(siret: String): Result<EstablishmentDetail>
    suspend fun setFavorite(siret: String, favorite: Boolean): Result<Boolean>
}
