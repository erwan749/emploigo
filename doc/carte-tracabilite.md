# Carte interactive : traçabilité tâches ↔ commits

Le suivi se fait entièrement dans **Azure DevOps** (organisation `DIIAGE1-P2-G1`, projet `DI1-P2-G1`) :

- **Azure Boards** remplace les cartes Nextcloud Deck et les issues GitHub prévues au départ : chaque
  tâche de la carte est un élément de travail, enfant de la User Story #32 ;
- chaque tâche est reliée à ses commits par un lien **« Fixed in Commit »** (onglet *Development* de
  la tâche), dans le dépôt `DI1-P2-G1` (Android) ou `emploiGo.API` (API) ;
- l'équipe pousse directement sur `feature/map`, sans pull request pour l'instant. Quand une PR sera
  ouverte, citer la tâche avec `AB#<numéro>` dans son titre ou sa description : Azure DevOps crée le
  lien tout seul ;
- une tâche passe en **Closed** quand son code est poussé et vérifié.

## User Story #32 — visualiser les entreprises sur une carte interactive (Active)

| Tâche | Titre | État | Commits liés |
|---|---|---|---|
| #40 | Afficher la carte, déplacement / zoom, boutons +, − et recentrer | Closed | App : `94b7c8f`, `b54ddfb`, `7e258c3`, `fc45865`, `bf44350` |
| #41 | Repères mis à jour selon la zone visible (debounce + Ktor), zone vide sans erreur | Closed | App : `0da64ee`, `6d00f5e` · API : `84c7e05` |
| #42 | Importer les entreprises SIRENE et géocoder les adresses | Closed | API : `3013cbf` |
| #43 | Regroupement en clusters avec compteur, zoom au toucher | Closed | App : `ddc05c2` |
| #44 | Erreur de chargement de la carte (hors-ligne) sans bloquer l'app | Closed | App : `ddc05c2` |
| #45 | Documentation : OpenAPI, vérification RGPD, traçabilité | Closed | App : `ddc05c2` (RGPD, ce fichier) · API : `3013cbf` (OpenAPI) |

La User Story reste **Active** : toucher le repère d'une entreprise doit ouvrir sa fiche, ce qui
dépend de la User Story #34 (fiche entreprise, tâches #63 à #66).

## Ce que contient chaque tâche

**#42 Import SIRENE** — `npm run import:sirene` (API).
Source : copie Opendatasoft du stock SIRENE (INSEE, Licence Ouverte 2.0), déjà géolocalisée par l'INSEE.
Filtre : 23 communes de Dijon Métropole, établissements actifs, employeurs, diffusibles.
Adresses sans coordonnées : Géoplateforme IGN, envoi CSV, seuil 0,7, rejets dans `logs/sirene-import-<date>.csv`.
Table : `establishments` existante (index GIST sur `location`), pas de nouvelle table `companies`.
Relançable sans doublon. Dernier import : 8 541 établissements écrits, 8 257 publiés.
Fichiers : `scripts/import-sirene.js`, `src/import/sirene/*`, `test/sirene-mapping.test.js`.

**#43 Clusters**
Source GeoJSON `cluster = true`, rayon 50 dp, regroupement jusqu'au zoom 16 : le centre de Dijon est trop dense pour arrêter plus tôt. Étiquettes dès 16,5, pour les 8 entreprises les plus proches du centre de l'écran.
Fond de carte épuré : boussole, logo et bouton d'attribution de MapLibre retirés (mention OpenStreetMap gardée en petit, obligatoire) ; icônes de commerces et d'arrêts du style masquées.
Correctif : chaque effet caméra tourne dans sa propre coroutine (un geste qui annulait une animation bloquait tous les boutons).
Compteur en « Noto Sans Regular » (présente dans les glyphes de `fiord` et `liberty`).
Toucher un groupe : `getClusterExpansionZoom` (MapLibre Compose 0.20.0) → intent `ClusterTapped` → effet `GoTo`.
Fichiers : `ui/map/MapScreen.kt`, `MapContract.kt`, `MapViewModel.kt`, `PointsGeoJson.kt`.

**#44 Erreur de chargement**
`MapUiState` : `basemapFailed`, `companiesFailure`, `isOnline`, propriété calculée `error: MapError?` (`BASEMAP` / `COMPANIES`).
Fond de carte : `style.loadState` de MapLibre. Entreprises : exceptions Ktor classées en `OFFLINE` / `TIMEOUT` / `SERVER`.
« Réessayer » : intent `Retry`. Retour du réseau : `ConnectivityManager` → intent `ConnectivityChanged`.
Une zone vide n'est jamais une erreur (test `MapErrorStateTest`).
Composants réutilisables : `ui/components/ErrorBanner.kt`, `ui/components/MapControlButton.kt`.

**#45 Documentation**
`openapi/openapi.yaml` (route `/api/establishments/points`, exemples zone remplie / vide, codes 400 à 503),
`doc/carte-rgpd-verification.md`, ce fichier.

## Reste à faire hors de ces tâches

- **UX** : maquetter le cluster et l'état d'erreur de la carte (absents des écrans Figma 10 / 10 bis ; le code reprend le style des contrôles et des étiquettes).
- **Aperçu d'une entreprise au toucher d'un point** : le toucher envoie déjà `EstablishmentTapped(siret)` et centre la carte ; l'écran relève de la User Story #34.
