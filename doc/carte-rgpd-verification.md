# Carte interactive : vérification RGPD

Vérification faite le 6 décembre 2026, sur le code de `emploigo claude ver` (application Android + API).
Objectif : prouver que la carte ne conserve aucune position précise du jeune.

## Résultat

| # | Point vérifié | Résultat | Preuve |
|---|---|---|---|
| 1 | La carte charge les entreprises par **zone visible**, jamais par position du jeune | ✅ Conforme | `data/remote/EstablishmentApi.kt` : seul l'en-tête `Search-Bounds` (rectangle affiché) est envoyé. L'en-tête `Search-Area` (position + rayon) existe dans l'API mais l'app ne l'envoie pas. |
| 2 | La géolocalisation, si elle est acceptée, **reste sur l'appareil** | ✅ Conforme | `ui/map/MapScreen.kt`, effet `CenterOnUser` : la dernière position sert uniquement à déplacer la caméra. Elle n'est ni mise dans l'état (`MapUiState` n'a aucun champ de position du jeune), ni envoyée, ni écrite. |
| 3 | Aucune position stockée côté serveur | ✅ Conforme | Aucune colonne de position dans les tables des jeunes (`002_accounts.sql`, `008_logbook.sql`). Test automatique `test/logbook.test.js` « ne conserve aucune position » (vérifie le schéma). |
| 4 | Les journaux de l'API n'enregistrent pas de coordonnées liées à un compte | ✅ Conforme | `src/logger.js` : en-têtes `Authorization`, `Search-Area`, `Search-Bounds`, `Place-Query` remplacés par `[masqué]`. Les coordonnées ne passent jamais dans l'URL (l'URL est journalisée, pas les en-têtes masqués). |
| 5 | La permission de localisation n'est demandée **qu'à l'usage** | ✅ Conforme | `MapViewModel` : `Recenter` → `RequestLocationPermission` seulement si la permission manque. Au démarrage, `LocationPermissionSynced` lit l'état sans rien demander. Refus définitif : retour sur Dijon, l'app reste utilisable. |
| 6 | Pas d'outil de crash ou d'analyse qui enverrait des positions | ✅ Conforme | Aucune dépendance Firebase, Crashlytics, Sentry ou analytics (`app/build.gradle.kts`). Pas de plugin `Logging` Ktor, pas de `Log.*` sur des positions. |
| 7 | Les données d'entreprises (SIRENE) ne contiennent pas de données personnelles inutiles | ✅ Conforme | `src/import/sirene/` : les établissements en diffusion partielle (statut `P`, personne opposée à la diffusion) ne sont jamais téléchargés ; un entrepreneur individuel sans enseigne n'est pas importé (son nom serait celui d'une personne) ; seuls les champs utiles sont lus (`SOURCE_FIELDS`). |
| 8 | Le géocodage se fait côté serveur, jamais depuis l'app | ✅ Conforme | Géocodage IGN uniquement dans le script d'import. L'app ne contient aucun appel de géocodeur. |

## Points de vigilance (à discuter avec l'équipe)

1. **Tuiles OpenFreeMap (tiers)** : pour afficher le fond de carte, l'appareil télécharge les tuiles de la zone regardée chez `tiles.openfreemap.org`. Ce service voit donc l'adresse IP et la zone consultée, comme tout fournisseur de cartes. Ce n'est pas une position GPS, mais c'est un transfert vers un tiers à **mentionner dans la politique de confidentialité**. Option plus protectrice : héberger les tuiles (OpenFreeMap est auto-hébergeable).
2. **Zone visible envoyée à l'API** : la zone regardée peut indiquer où se trouve le jeune. Elle n'est ni stockée ni journalisée (points 3 et 4), mais un proxy placé devant l'API ne doit pas journaliser les en-têtes : à vérifier avec l'équipe OPS lors du déploiement.
3. **Google Play Services Location** (`play-services-location`) : la position est fournie par le système Android / Google. EmploiGo ne la transmet pas, mais la mention « position traitée sur l'appareil » doit rester exacte si une autre bibliothèque est ajoutée.
4. **Historique des consultations** (`consultation_history`) : il garde les SIRET consultés, pas de position. Le jeune peut l'effacer et l'exporter (`/api/history`, `/api/me/export`).

## Références CNIL et RGPD utilisées

- CNIL, *Guide RGPD de l'équipe de développement* (cité dans la note de cadrage) : fiches « Minimiser les données », « Gérer les durées de conservation », « Journalisation », « Sécuriser les données ».
- CNIL, *Recommandations sur les applications mobiles* (2024) : demander les permissions au moment où elles servent, informer sur les tiers contactés par l'application.
- RGPD, article 5.1.c (minimisation) et article 25 (protection des données dès la conception et par défaut).
- Licence Ouverte 2.0 (Etalab) pour les données SIRENE de l'INSEE : réutilisation libre avec mention de la source.

## Comment refaire la vérification

```powershell
# API : le test « ne conserve aucune position » et les tests de la carte (base de TEST uniquement)
npm test
```

Dans l'app : rechercher `Search-Area`, `lastLocation` et `requestPermission` dans `app/src/main/java` ; chaque occurrence doit correspondre au tableau ci-dessus.
