package com.example.emploigo.data.model

/**
 * Les filtres de la carte (US #33, écran 14) : secteurs d'activité et métiers choisis.
 * Vide = aucun filtre, toutes les entreprises. Les deux se combinent : une entreprise doit être
 * dans un des secteurs **et** exercer un des métiers.
 *
 * @property sectors codes de secteur de l'API (voir [ALL_SECTORS]).
 * @property jobs libellés exacts de métiers ROME, tels que l'API les suggère.
 */
data class MapFilters(
    val sectors: Set<String> = emptySet(),
    val jobs: Set<String> = emptySet(),
) {
    val isEmpty: Boolean get() = sectors.isEmpty() && jobs.isEmpty()

    /** Nombre de filtres actifs, pour « Filtres · 2 ». */
    val count: Int get() = sectors.size + jobs.size

    /** Coche ou décoche un secteur. */
    fun toggleSector(code: String) = copy(sectors = if (code in sectors) sectors - code else sectors + code)

    /** Coche ou décoche un métier ; au-delà de [MAX_JOBS], un nouveau métier n'est pas ajouté. */
    fun toggleJob(label: String) = when {
        label in jobs -> copy(jobs = jobs - label)
        jobs.size >= MAX_JOBS -> this
        else -> copy(jobs = jobs + label)
    }

    companion object {
        /** Les secteurs que l'API connaît, dans l'ordre de la liste de l'écran 14. */
        val ALL_SECTORS = listOf(
            "AGRICULTURE", "FOOD", "INDUSTRY", "ENERGY_ENVIRONMENT", "CONSTRUCTION", "AUTOMOTIVE", "RETAIL",
            "TRANSPORT_LOGISTICS", "HOSPITALITY_TOURISM", "IT_DIGITAL", "MEDIA_COMMUNICATION",
            "FINANCE_REAL_ESTATE", "BUSINESS_SERVICES", "EDUCATION_TRAINING", "HEALTH",
            "SOCIAL_PERSONAL_SERVICES", "BEAUTY_WELLNESS", "CULTURE_SPORT_LEISURE", "PUBLIC_SERVICE",
        )

        /** Autant que l'API en accepte en une fois. */
        const val MAX_JOBS = 20
    }
}
