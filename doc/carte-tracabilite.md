# Carte interactive : traçabilité Deck ↔ tickets ↔ pull requests

Les dépôts sont hébergés sur **Azure DevOps** (`DIIAGE1-P2-G1/DI1-P2-G1`, dépôts `DI1-P2-G1` pour
Android et `emploiGo.API` pour l'API), pas sur GitHub. Les tickets sont donc à créer dans
**Azure Boards** (ou sur GitHub si l'équipe y migre). Rien n'a encore été créé : la liste ci-dessous
est prête à être saisie.

Règle de liaison proposée :
- chaque ticket contient le lien de sa carte Deck, et la carte Deck le lien du ticket ;
- chaque pull request cite son ticket (`AB#<numéro>` dans le titre ou la description sur Azure
  DevOps, ce qui crée le lien automatiquement) et le lien de la carte Deck ;
- la carte Deck passe en « Terminé » quand la pull request est fusionnée.

## Tickets

| # | Titre | Dépôt | État dans `emploigo claude ver` | Carte Deck |
|---|---|---|---|---|
| 1 | Carte MapLibre (styles, 3D, caméra, contrôles, permission de position) | Android | Terminé (avant cette session) | à lier |
| 2 | Points chargés selon la zone visible (`Search-Bounds`) | Android + API | Terminé (avant cette session) | à lier |
| 3 | Importer les entreprises SIRENE et géocoder les adresses | API | **Terminé** : `npm run import:sirene`, 8 541 établissements, journal des rejets, relançable | à lier |
| 4 | Regroupement en clusters avec compteur et zoom au toucher | Android | **Fait, compile, non testé sur téléphone** | à lier |
| 5 | Erreur de chargement de la carte (hors-ligne) sans bloquer l'app | Android | **Fait, compile, testé en JVM, non testé sur téléphone** | à lier |
| 6 | Documentation : OpenAPI, vérification RGPD, traçabilité | API + doc | **Fait** (sauf création des tickets) | à lier |
| 7 | UX : maquetter le cluster et l'état d'erreur de la carte | Figma | **À faire** : absent des écrans 10 / 10 bis ; le code reprend le style des contrôles et des étiquettes | à lier |
| 8 | Aperçu d'une entreprise au toucher d'un point | Android | À faire : le toucher envoie déjà `EstablishmentTapped(siret)` et centre la carte | à lier |

## Détail des tickets 3 à 6 (texte à copier)

**3. Importer les entreprises SIRENE et géocoder les adresses**
Source : copie Opendatasoft du stock SIRENE (INSEE, Licence Ouverte 2.0), déjà géolocalisée par l'INSEE.
Filtre : 23 communes de Dijon Métropole, établissements actifs, employeurs, diffusibles.
Adresses sans coordonnées : Géoplateforme IGN, envoi CSV, seuil 0,7, rejets dans `logs/sirene-import-<date>.csv`.
Table : `establishments` existante (index GIST sur `location`), pas de nouvelle table `companies`.
Fichiers : `scripts/import-sirene.js`, `src/import/sirene/*`, `test/sirene-mapping.test.js`.

**4. Clusters**
Source GeoJSON `cluster = true`, rayon 50 dp, regroupement jusqu'au zoom 16 : le centre de Dijon est trop dense pour arrêter plus tôt. Étiquettes dès 16,5, pour les 8 entreprises les plus proches du centre de l'écran.
Fond de carte épuré : boussole, logo et bouton d'attribution de MapLibre retirés (mention OpenStreetMap gardée en petit, obligatoire) ; icônes de commerces et d'arrêts du style masquées.
Correctif : chaque effet caméra tourne dans sa propre coroutine (un geste qui annulait une animation bloquait tous les boutons).
Compteur en « Noto Sans Regular » (présente dans les glyphes de `fiord` et `liberty`).
Toucher un groupe : `getClusterExpansionZoom` (MapLibre Compose 0.20.0) → intent `ClusterTapped` → effet `GoTo`.
Fichiers : `ui/map/MapScreen.kt`, `MapContract.kt`, `MapViewModel.kt`, `PointsGeoJson.kt`.

**5. Erreur de chargement**
`MapUiState` : `basemapFailed`, `companiesFailure`, `isOnline`, propriété calculée `error: MapError?` (`BASEMAP` / `COMPANIES`).
Fond de carte : `style.loadState` de MapLibre. Entreprises : exceptions Ktor classées en `OFFLINE` / `TIMEOUT` / `SERVER`.
« Réessayer » : intent `Retry`. Retour du réseau : `ConnectivityManager` → intent `ConnectivityChanged`.
Une zone vide n'est jamais une erreur (test `MapErrorStateTest`).
Composants réutilisables : `ui/components/ErrorBanner.kt`, `ui/components/MapControlButton.kt`.

**6. Documentation**
`openapi/openapi.yaml` (route `/api/establishments/points`, exemples zone remplie / vide, codes 400 à 503),
`doc/carte-rgpd-verification.md`, ce fichier.
