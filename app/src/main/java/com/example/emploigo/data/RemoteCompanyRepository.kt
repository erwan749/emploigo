package com.example.emploigo.data

import com.example.emploigo.data.remote.EmploiGoApi
import com.example.emploigo.data.remote.EstablishmentDetailDto
import com.example.emploigo.data.remote.EstablishmentSummaryDto
import com.example.emploigo.data.remote.NearestStopDto
import com.example.emploigo.model.Company
import com.example.emploigo.model.ContactInfo
import com.example.emploigo.model.InclusivityInfo
import com.example.emploigo.model.TransitMode
import com.example.emploigo.model.TransitStop
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * Les entreprises de l'API EmploiGo. L'identifiant d'une entreprise est son SIRET.
 *
 * @param api les appels HTTP vers l'API.
 * @param sectorLabel traduit un code secteur de l'API (`IT_DIGITAL`...) en libellé affichable.
 */
class RemoteCompanyRepository(
    private val api: EmploiGoApi,
    private val sectorLabel: (String) -> String?,
) : CompanyRepository {

    // Vide tant que refreshCompanies() n'a pas été appelé.
    private val _companies = MutableStateFlow<List<Company>>(emptyList())
    override val companies: StateFlow<List<Company>> = _companies.asStateFlow()

    /** Fiches déjà chargées, par SIRET : un favori changé se voit partout tout de suite. */
    private val details = MutableStateFlow<Map<String, Company>>(emptyMap())

    override suspend fun refreshCompanies() {
        // Première page seulement (50 au plus) : suffisant pour tester la fiche sans la carte.
        _companies.value = api.searchEstablishments().items.map { it.toCompany() }
    }

    override fun observeCompany(id: String): Flow<Company?> = flow {
        // À chaque ouverture (et à chaque « Réessayer »), la fiche est relue sur l'API.
        val detail = api.getEstablishment(id)
        if (detail == null) {
            emit(null)
            return@flow
        }
        details.update { it + (id to detail.toCompany()) }
        // Puis on suit le cache : un favori changé plus tard réémet la fiche à jour.
        emitAll(details.map { it[id] }.distinctUntilChanged())
    }

    // L'API renvoie l'état enregistré : on affiche celui-là, pas celui qu'on espérait.
    override suspend fun toggleFavorite(id: String) {
        val current = details.value[id] ?: _companies.value.find { it.id == id } ?: return
        val saved = api.setFavorite(id, favorite = !current.isFavorite).favorite
        details.update { map -> map[id]?.let { map + (id to it.copy(isFavorite = saved)) } ?: map }
        _companies.update { list -> list.map { if (it.id == id) it.copy(isFavorite = saved) else it } }
    }

    // Conversions JSON de l'API -> modèle de l'app. Les écrans ne voient jamais les DTO.

    /** Résumé de la liste : pas d'activité, d'adresse complète ni de favori (seulement dans la fiche). */
    private fun EstablishmentSummaryDto.toCompany() = Company(
        id = siret,
        name = name,
        address = commune,
        sector = sector?.let(sectorLabel),
        activity = null,
        professions = jobs,
        inclusivity = NOT_PROVIDED_INCLUSIVITY,
        contactInfo = NOT_PROVIDED_CONTACT,
    )

    /** Fiche complète. L'adresse réunit la rue et la commune. */
    private fun EstablishmentDetailDto.toCompany() = Company(
        id = siret,
        name = name,
        address = listOfNotNull(address, commune).filter { it.isNotBlank() }.joinToString(", ").ifBlank { null },
        sector = sector?.let(sectorLabel),
        activity = activity,
        professions = jobs,
        // L'API ne fournit pas encore l'inclusivité ni les coordonnées : « Non renseigné ».
        inclusivity = NOT_PROVIDED_INCLUSIVITY,
        contactInfo = NOT_PROVIDED_CONTACT,
        jobsPageUrl = jobsUrl,
        nearestStop = nearestStop?.toTransitStop(),
        isFavorite = logbook?.favorite ?: false,
    )

    /** Mode inconnu (ni TRAM ni BUS) : on ignore l'arrêt plutôt que de planter. */
    private fun NearestStopDto.toTransitStop(): TransitStop? {
        val transitMode = TransitMode.entries.find { it.name == mode } ?: return null
        return TransitStop(name = name, mode = transitMode, distanceMeters = distanceMeters)
    }

    private companion object {
        val NOT_PROVIDED_INCLUSIVITY = InclusivityInfo(genderEquality = null, prmAccessible = null)
        val NOT_PROVIDED_CONTACT = ContactInfo(phone = null, email = null, website = null)
    }
}
