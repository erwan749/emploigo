package com.example.emploigo.model

/**
 * Fiche d'une entreprise. Seuls l'identifiant et le nom sont obligatoires :
 * tout le reste peut manquer et s'affiche alors « Non renseigné ».
 */
data class Company(
    /** Identifiant unique. Avec l'API, c'est le SIRET (14 chiffres). */
    val id: String,
    val name: String,
    /** Adresse affichable (rue + commune). */
    val address: String?,
    /** Libellé du secteur, déjà traduit (ex. « Informatique et numérique »). */
    val sector: String?,
    /** Activité principale (libellé NAF). */
    val activity: String?,
    /** Métiers exercés dans l'entreprise. Liste vide = « Non renseigné ». */
    val professions: List<String>,
    val inclusivity: InclusivityInfo,
    val contactInfo: ContactInfo,
    /** Moyens d'accès : l'arrêt Divia le plus proche, ou null si inconnu. */
    val nearestStop: TransitStop? = null,
    /** Page de recrutement de l'entreprise (fournie par l'API). */
    val jobsPageUrl: String? = null,
    /** Favori du jeune connecté. Modifié uniquement par le repository (toggleFavorite). */
    val isFavorite: Boolean = false,
)

/** Critères d'inclusivité. Un `Boolean?` à trois valeurs : oui, non, ou pas d'information. */
data class InclusivityInfo(
    /** Équité H/F : true, false, ou null si non renseigné. */
    val genderEquality: Boolean?,
    /** Accessibilité PMR : true, false, ou null si non renseigné. */
    val prmAccessible: Boolean?,
)

/** Arrêt de transport en commun le plus proche de l'entreprise (réseau Divia). */
data class TransitStop(
    val name: String,
    val mode: TransitMode,
    /** Distance à vol d'oiseau entre l'arrêt et l'entreprise, en mètres. */
    val distanceMeters: Int,
)

/** Mêmes valeurs que le champ `mode` de l'API. */
enum class TransitMode { TRAM, BUS }

/** Coordonnées de contact. Chaque champ peut manquer : il s'affiche alors « Non renseigné ». */
data class ContactInfo(
    val phone: String?,
    val email: String?,
    val website: String?,
)
