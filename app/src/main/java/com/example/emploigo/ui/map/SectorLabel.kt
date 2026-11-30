package com.example.emploigo.ui.map

/** Libellé court en français d'un secteur de l'API, pour la ligne du dessous de l'étiquette. */
fun sectorLabel(sector: String): String = when (sector) {
    "AGRICULTURE" -> "Agriculture"
    "FOOD" -> "Alimentation"
    "INDUSTRY" -> "Industrie"
    "ENERGY_ENVIRONMENT" -> "Énergie"
    "CONSTRUCTION" -> "Bâtiment"
    "AUTOMOTIVE" -> "Automobile"
    "RETAIL" -> "Commerce"
    "TRANSPORT_LOGISTICS" -> "Logistique"
    "HOSPITALITY_TOURISM" -> "Hôtellerie"
    "IT_DIGITAL" -> "Informatique"
    "MEDIA_COMMUNICATION" -> "Communication"
    "FINANCE_REAL_ESTATE" -> "Finance"
    "BUSINESS_SERVICES" -> "Services"
    "EDUCATION_TRAINING" -> "Formation"
    "HEALTH" -> "Santé"
    "SOCIAL_PERSONAL_SERVICES" -> "Social"
    "BEAUTY_WELLNESS" -> "Beauté"
    "CULTURE_SPORT_LEISURE" -> "Loisirs"
    "PUBLIC_SERVICE" -> "Service public"
    else -> "Entreprise"
}