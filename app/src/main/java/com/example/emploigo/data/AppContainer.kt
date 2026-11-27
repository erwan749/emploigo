package com.example.emploigo.data

import android.content.Context
import com.example.emploigo.BuildConfig
import com.example.emploigo.R
import com.example.emploigo.data.remote.EmploiGoApi

/**
 * Dépendances partagées par toute l'application, créées une seule fois dans [com.example.emploigo.EmploiGoApplication].
 *
 * Source des entreprises :
 * - un compte de test est renseigné dans `local.properties` (build debug) : la vraie API ;
 * - sinon : les fausses données de [FakeCompanyRepository].
 */
class AppContainer(context: Context) {

    // Resources de l'application (pas d'un écran) : sans risque de garder un écran en mémoire.
    private val resources = context.applicationContext.resources

    /** Vrai si l'app lit l'API. BuildConfig est généré par Gradle à partir de local.properties. */
    val usesRemoteApi: Boolean = BuildConfig.DEV_LOGIN.isNotBlank()

    val companyRepository: CompanyRepository =
        if (usesRemoteApi) {
            RemoteCompanyRepository(
                api = EmploiGoApi(
                    baseUrl = BuildConfig.API_BASE_URL,
                    login = BuildConfig.DEV_LOGIN,
                    password = BuildConfig.DEV_PASSWORD,
                ),
                // Code inconnu (nouveau secteur côté API) : on affiche le code plutôt que rien.
                sectorLabel = { code -> SECTOR_LABELS[code]?.let(resources::getString) ?: code },
            )
        } else {
            FakeCompanyRepository()
        }

    private companion object {
        /** Codes secteur de l'API (schéma `Sector` de l'OpenAPI) → libellés de strings.xml. */
        val SECTOR_LABELS = mapOf(
            "AGRICULTURE" to R.string.sector_agriculture,
            "FOOD" to R.string.sector_food,
            "INDUSTRY" to R.string.sector_industry,
            "ENERGY_ENVIRONMENT" to R.string.sector_energy_environment,
            "CONSTRUCTION" to R.string.sector_construction,
            "AUTOMOTIVE" to R.string.sector_automotive,
            "RETAIL" to R.string.sector_retail,
            "TRANSPORT_LOGISTICS" to R.string.sector_transport_logistics,
            "HOSPITALITY_TOURISM" to R.string.sector_hospitality_tourism,
            "IT_DIGITAL" to R.string.sector_it_digital,
            "MEDIA_COMMUNICATION" to R.string.sector_media_communication,
            "FINANCE_REAL_ESTATE" to R.string.sector_finance_real_estate,
            "BUSINESS_SERVICES" to R.string.sector_business_services,
            "EDUCATION_TRAINING" to R.string.sector_education_training,
            "HEALTH" to R.string.sector_health,
            "SOCIAL_PERSONAL_SERVICES" to R.string.sector_social_personal_services,
            "BEAUTY_WELLNESS" to R.string.sector_beauty_wellness,
            "CULTURE_SPORT_LEISURE" to R.string.sector_culture_sport_leisure,
            "PUBLIC_SERVICE" to R.string.sector_public_service,
        )
    }
}
