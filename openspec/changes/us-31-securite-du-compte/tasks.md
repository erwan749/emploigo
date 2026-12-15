# Tâches : sécurité du compte (US 31)

Branche `feat/us-31`, partie de `dev`. Chaque commit cite le work item de sa
fiche, ou `AB#31` à défaut.

**Dépendances vers le dépôt API**, hors de ce change et non suivies ici :

- AB#68 [BDD], migrations 009 et 010 ;
- AB#70 [Back], règles du mot de passe et blocage ;
- AB#73 [Back], transformer `DELETE /api/me` en demande avec
  `202 { erasureScheduledAt }`, plus l'e-mail, la purge et le contrat OpenAPI ;
- AB#74 [Back], transaction unique ;
- AB#70, documenter `429 PASSWORD_LOCKED` dans `openapi.yaml`.

## 1. Domain : premier package `domain/account` (AB#68)

- [x] 1.1 Créer `domain/account` et y déplacer `AccountRules` sous le nom `PasswordPolicy` (avec les règles de pseudo, d'e-mail et de code), puis mettre à jour les imports de l'inscription et de `PasswordRuleTest`. Vérifier que `PasswordRuleTest` passe sans autre changement.
- [x] 1.2 Créer `FailureReason`, `PasswordChangeResult`, `DeletionResult` et `SessionEndNotice` (types `sealed` / `enum`). Vérifier par un test que chaque `when` sur ces types compile sans branche `else`.
- [x] 1.3 Créer les interfaces `PasswordChangeRepository` et `AccountDeletionRepository`. Vérifier qu'aucun fichier de `domain` n'importe `android.`, `androidx.`, `io.ktor` ni `com.example.emploigo.data` (recherche dans le dépôt).
- [x] 1.4 Créer le cas d'usage `ChangePassword`, qui refuse sans appel une politique non respectée ou une confirmation différente. Test unitaire nommé d'après le critère « Le nouveau mot de passe respecte les mêmes règles que lors de la création de compte ».
- [x] 1.5 Créer le cas d'usage `RequestAccountDeletion`, qui refuse sans appel un mot de passe vide ou une case non cochée. Test nommé « Sans mot de passe correct ou sans case cochée, la suppression est refusée et le compte reste intact ».
- [x] 1.6 Créer `FakeAccountRepository` (tests), qui peut rendre chaque résultat des deux interfaces. Vérifier qu'il sert aux tests 1.4 et 1.5.

## 2. Data : API, repository et session (AB#68, AB#71, AB#73)

- [x] 2.1 Créer `AccountApi` (`PUT /api/me/password`, `DELETE /api/me` avec corps) via `SessionManager.authorized`, et les DTO avec un `toString()` qui masque les mots de passe. Test : `toString()` ne contient pas le mot de passe.
- [x] 2.2 Ajouter à `SessionManager` les méthodes `replace(session)` (garde le mode « se souvenir »), `endLocally(notice)` et `consumeNotice()`. Tests : le mode de stockage est conservé après `replace` ; `endLocally` vide la mémoire et le stockage persistant ; la notice n'est lue qu'une fois.
- [x] 2.3 Implémenter `AccountRepositoryImpl.changePassword`, qui traduit 200, 400 (`WEAK_PASSWORD`, `SAME_PASSWORD`), 401 (`INVALID_CREDENTIALS` avec `remainingAttempts`), 429 (`PASSWORD_LOCKED` avec `lockedUntil`), le hors ligne, le délai dépassé et le 5xx, puis appelle `replace` en cas de succès. Tests avec un `MockEngine` Ktor, un par code, avec les corps réels d'`auth.service.js`.
- [x] 2.4 Implémenter `AccountRepositoryImpl.requestDeletion`, qui traduit 202 `{ erasureScheduledAt }`, 401, le hors ligne et le 5xx, puis appelle `endLocally(AccountDeletionScheduled)` en cas de succès seulement. Tests : la session est vidée après 202 et reste intacte après 401 ou 5xx (critère « En cas d'erreur serveur… le compte reste actif »).
- [x] 2.5 Lancer les mêmes tests de contrat sur `FakeAccountRepository` et sur `AccountRepositoryImpl` (principe L). Vérifier que les deux suites passent.
- [x] 2.6 Câbler `AccountApi`, `AccountRepositoryImpl`, les cas d'usage, `PasswordLockState` et les fabriques de ViewModel dans `AppGraph`. Vérifier que l'app démarre et que la connexion fonctionne toujours.

## 3. ViewModel : modifier le mot de passe, écran 21 ter (AB#69, AB#70, AB#71, AB#74)

- [x] 3.1 Écrire `ChangePasswordContract` : état (champs, règles validées, erreurs par champ, chargement, `lockedUntil`, bannière), intentions et effet `Done`.
- [x] 3.2 Implémenter `ChangePasswordViewModel` : validation à chaque frappe, `canSubmit`, envoi unique, traduction des résultats en messages, minuterie de blocage avec une `Clock` injectée, champs vidés après le succès.
- [x] 3.3 Tests du ViewModel, un par critère, avec le fake et une horloge simulée :
  - « Le formulaire demande l'ancien mot de passe, le nouveau et sa confirmation » ;
  - « Mot de passe actuel incorrect » (avec les essais restants) ;
  - « Mêmes règles que lors de la création de compte » ;
  - « Identique à l'ancien » ;
  - « Nouveau et confirmation différents » ;
  - « Après 3 tentatives échouées, saisie bloquée pendant 15 minutes » (fin du blocage comprise) ;
  - « Lorsque la modification réussit, un message de confirmation s'affiche » ;
  - erreur réseau avec les champs conservés ;
  - double envoi impossible.

## 4. ViewModel : supprimer le compte, feuille 21 bis (AB#72, AB#73, AB#74)

- [x] 4.1 Écrire `DeleteAccountContract` : état (mot de passe, case, chargement, erreur, bannière), intentions et effet `Scheduled`.
- [x] 4.2 Implémenter `DeleteAccountViewModel` : bouton actif seulement si le mot de passe est saisi et la case cochée, envoi unique, mot de passe vidé après le succès.
- [x] 4.3 Tests du ViewModel, un par critère :
  - « Sans mot de passe correct ou sans case cochée, la suppression est refusée » ;
  - « Une fois confirmée, la demande déconnecte immédiatement » (session vidée) ;
  - « Le message indique la date d'effacement » (notice publiée avec la date) ;
  - « En cas d'erreur serveur, rien n'est enregistré et le compte reste actif » ;
  - double envoi impossible.

## 5. Screens (AB#69, AB#72)

- [x] 5.1 Ajouter les textes des écrans 21, 21 bis, 21 ter et 22 dans `strings.xml` (tutoiement, textes de Figma) et les dimensions dans `dimens.xml`. Vérifier qu'aucun littéral de texte, de dimension ou de couleur ne reste dans les nouveaux fichiers `ui/` (recherche dans le dépôt).
- [x] 5.2 Créer `SettingsSheet` (22, groupe « Compte » seulement : « Sécurité du compte », « Se déconnecter », fermeture par le bouton, le glissement et le retour), avec des `@Preview` V2 sombre et clair. Vérifier visuellement par rapport au cadre Figma 486:1888.
- [x] 5.3 Créer `SecurityScreen` (21) : retour, titre, sous-titre, ligne « Modifier mon mot de passe », ligne danger « Supprimer mon compte » et snackbar de confirmation, avec des `@Preview` V2 sombre et clair. Vérifier par rapport au cadre 387:871 (sans la ligne e-mail, hors MVP).
- [x] 5.4 Créer `ChangePasswordScreen` (21 ter), qui réutilise `AuthTextField(isPassword = true)` et `PasswordRulesList`, avec les messages par champ, la bannière et le bouton de chargement, et des `@Preview` V2 sombre et clair. Vérifier par rapport au cadre 579:7756.
- [x] 5.5 Créer `DeleteAccountSheet` (21 bis), qui réutilise `AuthTextField` et `AuthCheckbox`, avec le bouton « Supprimer dans 10 jours » inactif tant que la saisie est incomplète et « Annuler », et des `@Preview` V2 sombre et clair. Vérifier par rapport au cadre 550:7676.
- [x] 5.6 Afficher la `SessionEndNotice` sur l'écran de connexion (bannière d'information avec la date au format long français). Test du `LoginViewModel` : la notice est montrée une seule fois.
- [x] 5.7 Tests d'UI Compose : les champs de 21 ter sont masqués par défaut et l'œil les affiche (critère « Les champs sont masqués à la saisie ») ; le bouton de 21 bis est inactif sans la case (critère « Sans case cochée… »).

## 6. Navigation (AB#69, AB#72)

- [x] 6.1 Ajouter les routes `security` et `security/password` dans `Routes`. Ouvrir 22 depuis le bouton Paramètres de l'en-tête de la carte, à la place du bouton « Se déconnecter ». Ouvrir 21 bis en feuille sur 21. Vérifier le parcours carte → Paramètres → Sécurité → Mot de passe → retour.
- [x] 6.2 Généraliser dans `AppNavHost` le retour à la connexion quand `signedIn` passe à false, depuis toute route autre que connexion et inscription. Test de navigation : une session révoquée sur l'écran 21 mène à la connexion.
- [x] 6.3 Faire revenir 21 ter vers 21 après le succès, avec le message passé par `savedStateHandle`. Test de bout en bout avec le fake : modification réussie, retour sur 21, snackbar visible (critère « Résultat »).
- [ ] 6.4 Après `Scheduled`, vérifier de bout en bout que l'écran de connexion s'affiche avec la date, et qu'un relancement de l'app ne reprend pas de session (critère « déconnecte immédiatement l'utilisateur de toutes ses sessions », côté appareil).

## 7. Vérifications finales

- [x] 7.1 Contrôler les écrans 21, 21 bis, 21 ter et 22 dans les 4 thèmes (V2 sombre, V2 clair, Mission Locale sombre, Mission Locale clair) par rapport aux cadres Figma correspondants. Noter les écarts dans la PR.
- [ ] 7.2 Contrôler l'accessibilité avec TalkBack : `contentDescription` de l'œil, de Fermer et de Paramètres, cibles d'au moins 48 dp, erreurs annoncées, contrastes AA dans les 4 thèmes, et lisibilité à 200 % de taille de police.
- [ ] 7.3 Contrôler le RGPD : aucun mot de passe dans Logcat (filtrer pendant un parcours complet), stockage chiffré vide après la demande de suppression (inspection de `shared_prefs` sur l'émulateur), aucune donnée nouvelle collectée.
- [ ] 7.4 Faire le test de bout en bout contre l'API locale (base Docker de AB#68) : modification, ancien jeton refusé, reconnexion avec le nouveau mot de passe (AB#71). Faire aussi la suppression si la tâche AB#73 est livrée ; sinon, le noter dans la PR.
- [x] 7.5 Lancer `./gradlew testDebugUnitTest lintDebug` et vérifier que tout passe.

## Workflow follow-up

- Ouvrir la PR `feat/us-31` vers `dev` en citant AB#31 et les écarts de proposal.md.
- Mettre à jour les cases des tâches AB#68 à AB#74 dans Azure DevOps au fil des commits.
- Archiver le change une fois la PR fusionnée.
