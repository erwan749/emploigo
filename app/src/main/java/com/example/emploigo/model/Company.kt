package com.example.emploigo.ui.componentssector

data class Company(

    val id: String,

    val name: String,

    val address: String,

    val sector: String,

    val professions:  List<String>,

    val inclusivity: InclusivityInfo,

    val contactInfo: ContactInfo,

    val accessDetails: String? = null, // Optionnel : Moyens d'accès (Divia API / Transports)

    val isFavorite: Boolean = false
)

data class InclusivityInfo(
    val genderEquality: Boolean?, // Équité H/F (true, false, ou null si non renseigné)
    val prmAccessible: Boolean?   // Accessibilité PMR (true, false, ou null si non renseigné)
)

data class ContactInfo(
    val phone: String?,
    val email: String?,
    val website: String?
)
