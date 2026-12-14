# Design : sécurité du compte (US 31)

## Context

Motivation et périmètre : voir proposal.md. Exigences : voir les 3 specs du change.

L'état de départ est la branche `dev` (la branche `chore/openspec-setup` est en
retard sur l'app). On y trouve déjà :

- **Client authentifié** : `SessionManager.authorized { … }` (dans
  `data/remote/ApiClient.kt`) ajoute le Bearer et rejoue l'appel une fois après un
  rafraîchissement sur `401 TOKEN_EXPIRED`. La partie Android de la tâche 68 est donc
  déjà faite.
- **Session** : `SessionManager` garde le jeton d'accès en mémoire et le jeton de
  rafraîchissement chiffré, dans `KeystoreSessionStore` (« Se souvenir de moi ») ou
  en mémoire. Il expose `signedIn: StateFlow<Boolean>` ; `AppNavHost` renvoie à la
  connexion quand la carte perd la session.
- **Composants** : `AuthTextField(isPassword = true)` (champ masqué avec œil),
  `PasswordRulesList` (les 5 règles), `AuthCheckbox`, `AuthTitle`,
  `AuthErrorMessage`, `ErrorBanner`.
- **Règles du mot de passe** : `data/auth/AccountRules`, vérifiées par
  `PasswordRuleTest` avec les cas partagés de l'API.
- **Erreurs** : `AuthFailure` (Api / Network) et `AuthMessage` (texte choisi par le
  ViewModel, rendu par l'écran). Les écrans de compte importent encore
  `data.LoadFailure` et `data.auth.*` : c'est l'écart à la règle ui -> domain <- data
  noté dans la config.
- **Pas d'écran Paramètres** : la carte a un bouton « Se déconnecter » et le
  sélecteur de thème dans l'en-tête.

**Routes OpenAPI consommées** (dépôt `../API`, `openapi/openapi.yaml`) :

| Route | Réponses traitées |
|---|---|
| `PUT /api/me/password` `{ currentPassword, password, confirmation }` | 200 `Session` ; 400 `WEAK_PASSWORD` / `SAME_PASSWORD` / `INVALID_INPUT` ; 401 `INVALID_CREDENTIALS` (`details.remainingAttempts`) ; 429 `PASSWORD_LOCKED` (`details.lockedUntil`, à documenter) |
| `DELETE /api/me` `{ password }` | **cible (tâche 73)** : 202 `{ erasureScheduledAt }` ; 401 `INVALID_CREDENTIALS` ; aujourd'hui l'API répond 204 et efface tout de suite |
| `POST /api/auth/refresh`, `POST /api/auth/logout` | déjà utilisées par `SessionManager` |

## Goals / Non-Goals

**Goals :**
- Écrans 22 (groupe Compte), 21, 21 ter et feuille 21 bis, dans les 4 thèmes.
- Premier package `domain` : la logique de compte de ce change ne dépend plus de
  `data`.
- Chaque critère d'acceptation testable par un test unitaire de ViewModel, avec un
  fake du repository, sans réseau.

**Non-Goals :**
- Migrer toute l'app vers `domain`. Seuls les types utilisés par ce change migrent ;
  la connexion, l'inscription et la carte gardent leurs imports `data` (sauf
  `AccountRules`, déplacé), à reprendre par leurs propres changes.
- Le travail côté API (tâches 68 BDD, 70 Back, 73 Back, 74 Back).
- Les autres entrées de l'écran 22 (Mon profil, Apparence, liens légaux).

## Decisions

### D1. Répartition par couche

**domain** (`domain/account`, Kotlin pur) :

| Élément | Rôle |
|---|---|
| `PasswordPolicy` | Déplacé depuis `data/auth/AccountRules` (partie mot de passe). Le reste d'`AccountRules` (pseudo, e-mail, code) rejoint aussi `domain/account`, car l'inscription l'utilise. |
| `PasswordChangeRepository` | Interface : `suspend fun changePassword(current, new, confirmation): PasswordChangeResult` |
| `AccountDeletionRepository` | Interface : `suspend fun requestDeletion(password): DeletionResult` |
| `PasswordChangeResult` | sealed : `Success` ; `WrongCurrentPassword(remainingAttempts: Int?)` ; `Locked(until: Instant)` ; `SamePassword` ; `WeakPassword` ; `Failed(reason: FailureReason)` |
| `DeletionResult` | sealed : `Scheduled(erasureDate: LocalDate)` ; `WrongPassword` ; `Failed(reason: FailureReason)` |
| `FailureReason` | enum `OFFLINE`, `TIMEOUT`, `SERVER`, `SIGNED_OUT`. Remplacera `data.LoadFailure` (le type data devient un alias de migration). |
| `ChangePassword`, `RequestAccountDeletion` | Cas d'usage. `ChangePassword` revérifie la politique et la confirmation avant d'appeler le repository : la règle ne repose pas que sur l'UI. |
| `SessionEndNotice` | sealed : `AccountDeletionScheduled(erasureDate)`. C'est le message à montrer sur l'écran de connexion après une fin de session voulue. |

**data** (`data/account`) :

| Élément | Rôle |
|---|---|
| `AccountApi` | Appels Ktor `PUT /api/me/password` et `DELETE /api/me`, via `SessionManager.authorized` |
| `AccountDtos` | `ChangePasswordRequest`, `DeleteAccountRequest`, `DeletionScheduledResponse` |
| `AccountRepositoryImpl` | Implémente les deux interfaces. Il traduit les codes HTTP et d'erreur en résultats `domain`. Après un `Success`, il remplace la session ; après un `Scheduled`, il efface la session locale. |
| `SessionManager` (modifié) | Ajouts : `replace(session)` garde le mode « se souvenir » en cours ; `endLocally(notice)` vide tout le stockage et publie un `SessionEndNotice` ; `consumeNotice()` le lit une seule fois. |
| `AccountRules` | Supprimé de `data/auth` (déplacé, voir domain). |

**ui** :

| Package | Contenu |
|---|---|
| `ui/settings` | `SettingsSheet` (feuille modale 22, sans ViewModel : elle ne fait que naviguer et déléguer la déconnexion) |
| `ui/security` | `SecurityScreen` (21), sans ViewModel : il reçoit le message de confirmation en argument de navigation |
| `ui/security/password` | `ChangePasswordContract`, `ChangePasswordViewModel`, `ChangePasswordScreen` (21 ter) |
| `ui/security/deletion` | `DeleteAccountContract`, `DeleteAccountViewModel`, `DeleteAccountSheet` (21 bis) |
| `ui/login` (modifié) | Le `LoginViewModel` lit `SessionEndNotice` au démarrage et l'affiche dans une bannière d'information. |
| `ui/map` (modifié) | Le bouton « Se déconnecter » cède la place au bouton Paramètres de l'en-tête (roue crantée, Figma 22). |

**Assemblage** : `AppGraph` crée `AccountApi` et `AccountRepositoryImpl`, puis les
cas d'usage, et expose des fabriques de ViewModel par constructeur. On n'ajoute pas
de framework d'injection : 2 ViewModels de plus restent gérables à la main.

**Règle de dépendance** : les nouveaux packages `ui/security/**` et `ui/settings`
n'importent que `domain` et `ui`. `domain` n'importe rien de `data`, de `android.*`
ni de Ktor. Une tâche le vérifie par une recherche d'imports interdits.

### D2. Principes SOLID

- **S** : un ViewModel par écran à formulaire (21 ter, 21 bis), un cas d'usage par
  action, un repository pour l'agrégat « compte ».
- **O** : les résultats sont des `sealed` traités par des `when` exhaustifs. Un
  nouveau code d'erreur ajoute une branche sans toucher aux autres.
- **L** : `AccountRepositoryImpl` et `FakeAccountRepository` (tests) rendent les
  mêmes résultats, erreurs comprises. Les mêmes tests de contrat tournent sur le fake
  et sur l'implémentation avec un `MockEngine` Ktor.
- **I** : deux interfaces étroites (`PasswordChangeRepository`,
  `AccountDeletionRepository`) plutôt qu'un `AccountRepository` fourre-tout. Le
  ViewModel 21 ter ne voit pas la suppression.
- **D** : les ViewModels dépendent des cas d'usage, qui dépendent des interfaces.
  Ni Ktor ni `Context` n'entrent dans un ViewModel.

### D3. Validation en double, comme l'inscription

Le ViewModel calcule les règles validées avec `PasswordPolicy` à chaque frappe et
n'active le bouton que si le formulaire est complet. L'API refait tous les contrôles
et fait foi. Les cas de test partagés (`password-rule-cases.json`) suivent la
politique dans `domain`, et `PasswordRuleTest` change seulement d'import.

*Alternative écartée* : valider seulement côté API. Le critère « règles qui passent
au vert » serait impossible, et chaque frappe coûterait un appel.

### D4. Blocage de 15 minutes

L'app ne compte pas les échecs : c'est l'API qui décide (`401` avec
`remainingAttempts`, puis `429 PASSWORD_LOCKED`). Le ViewModel garde `lockedUntil`
et une coroutine réactive le bouton à l'heure dite, avec une horloge injectée
(`Clock`) pour les tests. Le blocage est gardé dans un petit état partagé
(`PasswordLockState` dans `AppGraph`) pour survivre à la sortie et au retour sur
l'écran tant que l'app vit. Après un redémarrage, le premier envoi renverra `429` et
rétablira le message.

### D5. Succès du changement de mot de passe

L'API renvoie une nouvelle `Session`, et les anciens jetons de rafraîchissement sont
révoqués. `SessionManager.replace(session)` l'enregistre dans le même stockage que
la session en cours : un jeune qui n'avait pas coché « Se souvenir de moi » ne
devient pas persistant. Le ViewModel émet `Done`, l'écran revient à 21, qui affiche
un snackbar « Ton mot de passe a bien été modifié ». Ce message est passé par
`savedStateHandle` du back stack.

*Alternative écartée* : `open(session, remember = true)`, qui aurait changé le
choix du jeune sans le lui dire.

### D6. Fin de session après une demande de suppression

Ordre retenu, dans `AccountRepositoryImpl.requestDeletion` après une réponse 2xx :

1. lire la date ;
2. appeler `session.endLocally(SessionEndNotice.AccountDeletionScheduled(date))`,
   qui vide la mémoire et le stockage chiffré et passe `signedIn` à false ;
3. renvoyer `Scheduled(date)`.

`AppNavHost` redirige vers la connexion depuis **toute** route authentifiée (et non
plus seulement depuis la carte). `LoginViewModel` affiche la notice avec
`consumeNotice()`.

*Pourquoi ce choix* : le message ne dépend pas de l'écran qui provoque la navigation.
Le même mécanisme sert à une session expirée, même sans notice. Le stockage est vidé
avant tout affichage, conformément au RGPD.

*Alternative écartée* : passer la date en argument de route vers la connexion. Le
redirecteur de session pouvait naviguer avant et perdre le message.

### D7. Dépendance au contrat de `DELETE /api/me`

Le code Android vise le contrat cible de la tâche 73 :
`202 { "erasureScheduledAt": "2026-12-24T00:00:00Z" }`. On ne livre pas de branche
de compatibilité « 204 sans date » : elle afficherait une date fausse alors que
l'API actuelle efface tout de suite. Tant que l'API n'est pas livrée, la suppression
se teste avec le fake et le `MockEngine`. La démo dépend de la livraison de la
tâche 73 sur l'API déployée.

### D8. Présentation et ressources

- La feuille 22 et la feuille 21 bis sont des `ModalBottomSheet` Material 3, aux
  couleurs de `EmploiGoTheme.colors` : fond `surface`, ligne de suppression en
  `danger`, bouton principal en `primary`.
- Les textes vont dans `strings.xml`, en tutoiement, comme dans Figma.
- Les dimensions vont dans `dimens.xml` : lignes de 67 dp (82 dp pour la ligne
  danger), boutons de 52 dp, coins de 16 dp.
- La date d'effacement s'affiche au format long français (`24 décembre 2026`).
- L'heure de fin de blocage s'affiche au format court (`14 h 32`), dans le fuseau de
  l'appareil.
- Accessibilité :
  - `contentDescription` sur l'œil (« Afficher le mot de passe » / « Masquer le mot
    de passe »), sur Fermer et sur Paramètres ;
  - cibles de 48 dp au moins ;
  - toute la ligne de la case à cocher est cliquable ;
  - les messages d'erreur sont annoncés (`semantics { error(…) }`, déjà dans
    `AuthTextField`).

### D9. États de chaque écran

| Écran | Chargement | Vide | Erreur | Hors ligne |
|---|---|---|---|---|
| 22 Paramètres | — (aucun appel) | — | — | — |
| 21 Sécurité | — (aucun appel) | — | — | — |
| 21 ter | Bouton en chargement, champs et bouton inactifs | Formulaire vide, bouton inactif | Message sous le champ concerné, ou bannière (serveur) | Bannière « Pas de connexion », champs gardés |
| 21 bis | Bouton en chargement, feuille non fermable | Champ vide, case décochée, bouton inactif | « Mot de passe incorrect » sous le champ, ou bannière (serveur) | Bannière, saisie gardée, compte intact |

### D10. Données sensibles

- Les mots de passe ne vivent que dans l'état du ViewModel. Après un succès, ils sont
  remis à vide ; ils ne sont jamais dans `SavedStateHandle` ni dans un log.
- `toString()` des DTO de requête est surchargé pour masquer les mots de passe.
- `FLAG_SECURE` n'est pas activé : il empêcherait les captures de démo. C'est un choix
  à revoir avant une mise en production.

## Écarts constatés à l'implémentation

- **Dépendances de test ajoutées** : `kotlinx-coroutines-test` (`Dispatchers.Main` des ViewModels et temps virtuel pour la minuterie de blocage) et `ktor-client-mock` (`MockEngine` des tests du repository). Ce sont des dépendances `testImplementation` uniquement ; l'APK n'est pas touché. `buildApiClient(engine)` est extrait d'`ApiClient.kt` pour brancher ce moteur.
- **Résultats plus fins que D1** : `PasswordChangeResult` a en plus `MissingCurrentPassword`, `ConfirmationMismatch` et `InvalidInput` (400 sans code précis) ; `DeletionResult` a `MissingPassword` et `NotAcknowledged` (refus des cas d'usage sans appel) ; `FailureReason` a `RATE_LIMITED` (429 du limiteur global de l'API).
- **`PasswordPolicy`** garde aussi les règles de pseudo, d'e-mail et de code (nom unique, comme prévu par la tâche 1.1).
- **`SessionEndNotices`** : petite interface de `domain` implémentée par `SessionManager` ; `LoginViewModel` la reçoit sans dépendre de `data`.
- **`AuthMessage`** gère un pluriel (`Encore 1 essai` / `Encore 2 essais`) via `AuthMessage.plural`.
- **Roue crantée** : ajoutée à gauche de l'en-tête commun (`EmploiGoHeader(onSettingsClick)`), le bouton de thème reste à droite. Le cadre 22 ne montre pas l'emplacement exact : à valider avec la personne responsable du Figma.
- **Ligne danger** : elle prend la couleur `danger` du thème (rose dans les palettes actuelles), pas le rouge du cadre 387:871, pour respecter la règle « couleurs par `EmploiGoTheme.colors` ».
- **Réponse 2xx sans 202** de `DELETE /api/me` : traitée comme `Failed(SERVER)` (D7). Contre l'API actuelle, qui répond 204 et efface tout de suite, l'app affiche donc une erreur alors que le compte est effacé ; la session tombe au prochain rafraîchissement. Cela confirme que la démo attend AB#73.
- **Feuilles en Mission Locale sombre** : la `surface` de ce thème est translucide ; `SettingsSheet` et `DeleteAccountSheet` la posent sur `bg` (`compositeOver`) pour un fond opaque proche du cadre 523:6144. Les lignes de la feuille 22 sont sur `bg`, comme dans les cadres.
- **Composants partagés touchés pour l'accessibilité** (aussi visibles à l'inscription) : `PasswordRulesList` affiche un critère rempli en `text` gras sur les thèmes clairs (`primary` y passe sous 3:1) ; `AuthTextField`, `PrimaryButton`, `SecondaryButton` et le bouton danger ont une hauteur minimale au lieu d'une hauteur fixe, pour ne pas couper le texte à 200 %.
- **Snackbar** : affiché dans un scope à part, car remettre le drapeau `savedStateHandle` à `false` relançait l'effet et annulait l'affichage ; couleurs `surfaceInverse` / `textInverse`.

## Risks / Trade-offs

- **[Tâche 73 non livrée le 18/12]** → la suppression ne marche pas contre l'API
  déployée. *Mitigation* : la tâche 73 est priorisée côté API, et la partie Android
  est démontrable avec le fake. Le risque est signalé à l'équipe dans la PR.
- **[`429 PASSWORD_LOCKED` non documenté dans OpenAPI]** → un écart de format
  pourrait passer inaperçu. *Mitigation* : un test du repository utilise la réponse
  réelle de `auth.service.js`, et une demande de mise à jour d'`openapi.yaml` est
  faite.
- **[Déplacement d'`AccountRules`]** → il touche les fichiers de l'inscription.
  *Mitigation* : il ne change que les imports, et `PasswordRuleTest` doit rester
  vert.
- **[Redirection vers la connexion généralisée]** → une erreur de liste des routes
  pourrait renvoyer à tort à la connexion. *Mitigation* : la liste des routes
  publiques est explicite (connexion, inscription), et un test de navigation la
  couvre.
- **[Ligne « Dernière modification » de Figma absente]** → l'écart avec la maquette
  est visible en démo. *Mitigation* : un texte fixe est convenu et le besoin est
  signalé à l'API.

## Migration Plan

- Pas de migration de données côté app.
- Ordre de fusion conseillé :
  1. la tâche 73 côté API (et 70 si les règles changent) ;
  2. la PR `feat/us-31`.
- **Retour arrière** : revert de la PR. La session et les données locales restent
  compatibles, car aucun format de stockage ne change.

## Open Questions

- **Texte fixe sous « Modifier mon mot de passe »** (à défaut de date) : proposition
  « Choisis un mot de passe solide ». À valider avec la personne responsable du
  Figma ; cela ne change ni les specs ni les tâches.
- **Annulation de la suppression par reconnexion** : faut-il un message dans l'app
  (« Ta demande de suppression est annulée ») ? Cela dépend d'un indicateur dans la
  réponse de connexion de l'API, et ce change ne le suppose pas.
