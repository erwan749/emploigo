package com.example.emploigo.data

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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * Données en mémoire : utilisées quand aucun compte de test n'est configuré, dans les tests
 * unitaires et dans les Previews. Rien n'est sauvegardé : tout repart à zéro au lancement.
 *
 * @param initialCompanies les entreprises de départ (un test peut passer sa propre liste).
 */
class FakeCompanyRepository(
    initialCompanies: List<Company> = SAMPLE_COMPANIES,
) : CompanyRepository {

    // Convention Kotlin : `_companies` modifiable reste privé, `companies` est exposé en lecture seule.
    private val _companies = MutableStateFlow(initialCompanies)
    override val companies: StateFlow<List<Company>> = _companies.asStateFlow()

    // À chaque changement de la liste, on renvoie l'entreprise demandée ;
    // distinctUntilChanged évite de réémettre si elle n'a pas changé.
    override fun observeCompany(id: String): Flow<Company?> =
        _companies
            .map { list -> list.find { it.id == id } }
            .distinctUntilChanged()

    override suspend fun refreshCompanies() = Unit // déjà en mémoire

    // update { } : modification atomique, sans risque de perdre un changement fait en même temps.
    // copy() crée une nouvelle Company : les données restent immuables.
    override suspend fun toggleFavorite(id: String) {
        _companies.update { list ->
            list.map { company ->
                if (company.id == id) company.copy(isFavorite = !company.isFavorite) else company
            }
        }
    }

    companion object {
        /** Entreprise dont tous les champs facultatifs manquent : la fiche affiche « Non renseigné » partout. */
        const val EMPTY_COMPANY_ID = "4"

        /** Jeu de données fictif : une entreprise complète, des entreprises partielles, et une vide. */
        val SAMPLE_COMPANIES = listOf(
            Company(
                id = "1",
                name = "Tech Dijon Solutions",
                address = "12 Rue de la Liberté, 21000 Dijon",
                sector = "Numérique / IT",
                activity = "Programmation informatique",
                professions = listOf("Développeur Android", "DevOps", "UX Designer"),
                inclusivity = InclusivityInfo(genderEquality = true, prmAccessible = true),
                contactInfo = ContactInfo(
                    phone = "+33 3 80 00 00 01",
                    email = "contact@techdijon.fr",
                    website = "https://techdijon.fr",
                ),
                nearestStop = TransitStop("République", TransitMode.TRAM, 150),
                isFavorite = true,
            ),
            Company(
                id = "2",
                name = "Bourgogne Artisans & Co",
                address = "8 Rue Monge, 21000 Dijon",
                sector = "Artisanat",
                activity = null,
                professions = listOf("Menuisier", "Ébéniste"),
                inclusivity = InclusivityInfo(genderEquality = null, prmAccessible = false),
                contactInfo = ContactInfo(phone = null, email = "info@artisans-bourgogne.fr", website = null),
                nearestStop = null,
            ),
            Company(
                id = "3",
                name = "Mobilité Verte 21",
                address = "45 Avenue Raymond Poincaré, 21000 Dijon",
                sector = "Transport & Logistique",
                activity = "Affrètement et organisation des transports",
                professions = listOf("Logisticien", "Coordinateur Mobilité"),
                inclusivity = InclusivityInfo(genderEquality = true, prmAccessible = true),
                contactInfo = ContactInfo(
                    phone = "+33 3 80 55 66 77",
                    email = null,
                    website = "https://mobiliteverte21.example",
                ),
                nearestStop = TransitStop("Poincaré", TransitMode.BUS, 80),
            ),
            // Cas de test : toutes les informations facultatives manquent ("Non renseigné" partout)
            Company(
                id = EMPTY_COMPANY_ID,
                name = "Entreprise Incomplète",
                address = null,
                sector = "   ",
                activity = null,
                professions = emptyList(),
                inclusivity = InclusivityInfo(genderEquality = null, prmAccessible = null),
                contactInfo = ContactInfo(phone = null, email = "", website = null),
                nearestStop = null,
            ),
        )
    }
}
