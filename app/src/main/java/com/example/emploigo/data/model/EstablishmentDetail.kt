package com.example.emploigo.data.model

/**
 * Fiche d'une entreprise (écrans 12 « Aperçu » et 13 « Page entreprise »).
 * Une information absente vaut `null` (ou une liste vide) : l'écran cache alors la ligne
 * ou affiche « Non renseigné », il n'invente jamais de valeur.
 */
data class EstablishmentDetail(
    val siret: String,
    val name: String,
    /** Code du secteur (ex. `IT_DIGITAL`), traduit par l'interface. */
    val sector: String,
    /** Activité principale (libellé NAF). */
    val activity: String?,
    /** Rue, ex. « 12 rue des Godrans ». */
    val address: String?,
    /** Commune, ex. « Dijon ». */
    val commune: String?,
    val longitude: Double?,
    val latitude: Double?,
    val description: String?,
    val imageUrl: String?,
    /** Page de l'entreprise ouverte par « Contacter l'entreprise ». */
    val contactUrl: String?,
    /** Métiers exercés dans l'entreprise. */
    val jobs: List<String>,
    /** Effectif en clair, ex. « 20 à 49 salariés ». */
    val headcount: String?,
    val nearestStop: NearestStop?,
    /** Note EmploiGo : null tant que ses critères ne sont pas définis. */
    val rating: Rating?,
    /** L'entreprise est dans les favoris du jeune connecté. */
    val isFavorite: Boolean,
)

/** Arrêt Divia le plus proche de l'entreprise. */
data class NearestStop(val name: String, val mode: TransitMode, val distanceMeters: Int)

/** Mêmes valeurs que le champ `mode` de l'API ; [UNKNOWN] si l'API en ajoute un autre. */
enum class TransitMode { TRAM, BUS, UNKNOWN }

/** Note EmploiGo sur 5 et le détail par critère (bloc « Note EmploiGo » de l'écran 13). */
data class Rating(val score: Double, val criteria: List<RatingCriterion>)

data class RatingCriterion(val label: String, val score: Double)
