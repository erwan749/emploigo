package com.example.emploigo.data

import com.example.emploigo.model.Company
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Accès aux entreprises. Une seule instance pour toute l'application (voir [AppContainer]) :
 * la carte, la liste, les favoris et la fiche observent les mêmes données.
 *
 * C'est une interface : les écrans ne savent pas d'où viennent les données. Deux versions existent :
 * - [FakeCompanyRepository] : données fictives en mémoire (tests, Previews, pas de compte de test) ;
 * - [RemoteCompanyRepository] : la vraie API EmploiGo.
 *
 * Les fonctions `suspend` s'appellent depuis une coroutine (ex. `viewModelScope.launch`) :
 * elles peuvent attendre le réseau sans bloquer l'écran.
 */
interface CompanyRepository {

    /** Les entreprises de la liste. Avec l'API, ce sont des résumés : la fiche complète vient de [observeCompany]. */
    val companies: StateFlow<List<Company>>

    /** Recharge [companies]. Lève une exception si l'API ne répond pas. */
    suspend fun refreshCompanies()

    /** Suit une entreprise : émet `null` si elle n'existe pas. Le flux échoue si l'API ne répond pas. */
    fun observeCompany(id: String): Flow<Company?>

    /** Ajoute ou retire l'entreprise des favoris. Peut échouer (réseau). */
    suspend fun toggleFavorite(id: String)
}
