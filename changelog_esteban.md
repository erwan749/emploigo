# Journal des modifications (Changelog) - Fiche d'informations de l'entreprise

## User Story : Accès à la fiche d'informations de l'entreprise

### Fichiers créés dans le dossier séparé (`scratch/`) :

1. **`model/Company.kt`**
   - **Description** : Modèle de données principal pour une entreprise (`Company`) ainsi que les sous-modèles `InclusivityInfo` et `ContactInfo`.
   - **Critères couverts** : Nom, adresse, secteur, métiers, inclusivité (équité H/F, PMR), moyens d'accès optionnels, et statut favori.

2. **`data/CompanyRepository.kt`**
   - **Description** : Repository mocké fournissant une source de données locale réactive (`StateFlow`) avec des exemples d'entreprises (avec des cas nominaux et des cas de données manquantes pour tester le "Non renseigné").
   - **Gestion des favoris** : Fonction `toggleFavorite` pour ajouter/retirer une entreprise des favoris.

3. **`ui/company/CompanyDetailViewModel.kt`**
   - **Description** : ViewModel gérant l'état UI (`CompanyDetailUiState`: `Loading`, `Success`, `Error`).
   - **Gestion des erreurs** : Capture des exceptions et message d'erreur clair garantissant que l'application ne plante pas et continue de fonctionner normalement.

4. **`ui/company/CompanyDetailScreen.kt`**
   - **Description** : Écran Jetpack Compose (`CompanyDetailScreen` et `CompanyDetailContent`).
   - **Fonctionnalités UI** :
     - Barre supérieure avec bouton retour et bouton favori dynamique (cœur plein / cœur vide).
     - Affichage de toutes les informations avec mention explicite « Non renseigné » si une information est absente.
     - Gestion du défilement (`verticalScroll`) et de l'état de chargement / erreur.

---
*Date de génération : Février 2026*
*Projet : EmploiGo (DI1 P2)*
