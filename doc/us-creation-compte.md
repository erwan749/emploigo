# US : créer un compte pour utiliser l'application

> En tant qu'utilisateur, je souhaite pouvoir créer un compte pour utiliser l'application.

**Statut : codé et relu (code Kotlin validé le 6 décembre 2026)**. Testé sur téléphone : inscription par code et connexion Google (projet Google Cloud `emploigo-f5ca41d2`, client Web + client Android de debug).
Ce qui a été fait, les écarts et la liste des fichiers : voir « Réalisé » en bas.

**Façon de travailler (demandée)**
- Dès qu'une mise en place est nécessaire de ton côté (projet et identifiants Google, service d'e-mail…), je m'arrête et je te le demande au lieu de contourner.
- Tu relis le code : je travaille par étapes (API, puis écrans, puis Google), je liste les fichiers modifiés à la fin de chaque étape et j'attends ta relecture avant la suivante.

## Critères d'acceptation (US)

**Accès et formulaire**
- Depuis l'écran de connexion, accès au formulaire de création de compte en un clic.
- Écran 1 : e-mail, mot de passe, confirmation.
- Écran 2 : pseudo et choix d'un avatar parmi 3.

**Contrôle de saisie**
- Champ obligatoire vide : « Champ requis » quand l'utilisateur quitte le champ.
- Pseudo : 2 à 32 caractères, lettres sans accent, chiffres, « _ » ou « . ». Pseudo déjà pris : message invitant à en choisir un autre.
- Mot de passe : 12 caractères minimum, une majuscule, une minuscule, un chiffre, un caractère spécial. Règles affichées sous le champ, en vert quand elles sont respectées.
- Mot de passe différent de la confirmation : message d'erreur.
- Case « J'accepte les conditions générales d'utilisation » obligatoire.

**Bouton de validation** : activé seulement quand tous les critères de l'écran sont respectés.

**Création et confirmation**
- Après validation : écran de saisie du code reçu par e-mail.
- E-mail avec un code à 6 chiffres, reçu dans la minute.
- Code valable 15 minutes ; nouveau code au plus une fois par minute.
- Adresse déjà utilisée : même écran qu'une nouvelle adresse, sans révéler qu'un compte existe ; le titulaire reçoit un e-mail qui l'en informe.
- Code validé : compte créé, utilisateur connecté.
- Connexion ensuite avec e-mail ou pseudo, et mot de passe.

**Erreurs** : erreur serveur ou réseau → message ; les champs restent remplis.

**Sécurité** : mot de passe masqué par défaut.

## Tâches

Légende : `[ ]` à faire · `[~]` existe déjà dans l'API, à vérifier ou adapter · ⚠️ contradiction avec la US.

### BDD
- [~] Table/entité `Utilisateur` : id, pseudo, email (unique), mot_de_passe_hash, statut (`EN_ATTENTE` / `ACTIF`), cgu_acceptees_le, date_creation
- [~] ⚠️ Table `TokenActivation` : token, utilisateur_id, date_expiration, utilise (booléen)
- [~] Contrainte `UNIQUE` sur l'email (filet de sécurité)

### Back
- [~] ⚠️ Endpoint `POST /api/comptes` (création de compte) avec son DTO d'entrée
- [~] Hachage du mot de passe (bcrypt ou Argon2), jamais en clair
- [~] Valider la présence de tous les champs, erreur 400 détaillée par champ
- [~] ⚠️ Vérifier l'unicité de l'email, erreur 409 avec un message explicite
- [ ] ⚠️ Appliquer les règles du mot de passe côté serveur (mêmes règles que le client)
- [~] Vérifier l'égalité mot de passe / confirmation côté serveur
- [~] Refuser la création si les CGU ne sont pas acceptées, enregistrer la date d'acceptation
- [~] ⚠️ Générer un token d'activation unique et aléatoire, valable 24 heures
- [~] ⚠️ Modèle de l'e-mail avec le lien d'activation
- [~] Envoyer l'e-mail juste après la création, de façon asynchrone si possible (délai d'une minute)
- [~] ⚠️ Endpoint `GET /api/comptes/activation?token=…` : token existant, non expiré, non utilisé → compte `ACTIF`
- [~] ⚠️ Login : refuser la connexion si le statut est `EN_ATTENTE`, avec un code d'erreur dédié
- [~] ⚠️ Endpoint `POST /api/comptes/renvoyer-activation` : invalider l'ancien token, en générer un nouveau, renvoyer l'e-mail
- [~] Limiter la fréquence des renvois (rate limiting)
- [~] Login avec e-mail (ou pseudo) et mot de passe une fois le compte actif (comparaison du hash)

### Ops
- [ ] Choisir et configurer un service d'envoi d'e-mails (SMTP, SendGrid, Mailjet…), identifiants en variables d'environnement ou secrets

### Front (Android, MVI, composants réutilisables dans `ui/components/`)
- [ ] Bouton ou lien « Créer un compte » sur l'écran d'accueil, vers le formulaire en un clic
- [ ] Écran(s) du formulaire : Pseudo, Email, Mot de passe, Confirmation, case CGU (avec lien vers les CGU), selon le Design System Figma
- [ ] Navigation (route) entre l'accueil et le formulaire
- [ ] « Champ requis » sous chaque champ obligatoire vide
- [ ] Valider le format de l'email côté client
- [ ] Afficher sous le champ Email le message d'erreur renvoyé par le serveur
- [ ] Liste des 5 règles du mot de passe sous le champ, validées en temps réel, en vert quand respectées
- [ ] Comparer mot de passe et confirmation, message d'erreur s'ils diffèrent
- [ ] État global du formulaire : tous les champs valides et CGU cochées
- [ ] Bouton activé ou désactivé selon cet état, avec un style désactivé distinct
- [ ] Message de confirmation après une création réussie (« Compte créé, vérifiez vos emails »)
- [ ] ⚠️ Page de résultat de l'activation : succès, lien expiré, lien invalide
- [ ] ⚠️ Message « Veuillez confirmer votre email » avec un bouton « Renvoyer le lien »
- [ ] Erreurs réseau (timeout, pas de connexion) et serveur (5xx) : message pour l'utilisateur
- [ ] Conserver les valeurs saisies après une erreur
- [ ] État de chargement pendant l'envoi, bouton désactivé (pas de double soumission)
- [ ] Mot de passe masqué par défaut

### Tests
- [ ] Test UI : depuis l'accueil, un clic ouvre le formulaire
- [ ] Tests unitaires de chaque règle de validation, côté client et côté serveur
- [ ] Test UI : le bouton reste désactivé tant qu'un seul critère n'est pas rempli
- [~] ⚠️ Tester un token valide, expiré (plus de 24 h) et déjà utilisé
- [~] Test de bout en bout : inscription, e-mail, activation, connexion réussie
- [ ] Simuler une coupure réseau et une erreur 500 : message affiché, champs toujours remplis

## Ce que l'API fait déjà

L'API Node (`src/modules/auth/`) a déjà tout le parcours d'inscription, testé (`test/auth.test.js`) :
- `POST /api/auth/signup` : e-mail, pseudo, avatar (3 choix), mot de passe, confirmation, CGU → `registrationId` ; envoi d'un **code à 6 chiffres** valable 15 min ;
- `POST /api/auth/signup/resend` : nouveau code, au plus 1 fois par minute ;
- `POST /api/auth/signup/confirm` : le compte n'est créé qu'à la validation du code, et l'utilisateur est connecté (jetons renvoyés) ;
- adresse déjà utilisée : même réponse qu'une nouvelle adresse, et e-mail « compte existant » au titulaire ;
- mot de passe haché en Argon2id, pseudo 2 à 32 caractères (`[A-Za-z0-9_.]`, sans « .. »), login par e-mail ou pseudo, limites de débit ;
- envoi des e-mails : `MAIL_MODE=log` en dev (code dans la console), `smtp` en production.

## Décisions (6 décembre 2026)

1. **Code à 6 chiffres** (comme la US). Les tâches « lien / token 24 h / page de résultat » deviennent « écran de saisie du code » et « renvoyer le code ».
2. **On garde l'inscription temporaire** de l'API : le compte n'est créé qu'à la validation du code, une inscription non confirmée est supprimée après 24 h. Pas de statut `EN_ATTENTE`, pas de refus de login « non activé » (les tâches correspondantes sont sans objet).
3. **Email** : unique (contrainte `UNIQUE` sur l'e-mail en minuscules), mais la clé primaire reste l'identifiant technique (UUID) : l'e-mail peut changer et ne doit pas être recopié dans les autres tables. L'API ne révèle pas qu'un compte existe (règle de la US).
4. **Mot de passe : 12 caractères minimum**. À changer dans l'API (`PASSWORD_MIN`), les cas partagés `test/fixtures/password-rule-cases.json`, l'OpenAPI et l'app.
5. **Routes** : on garde `/api/auth/signup`, `/signup/resend`, `/signup/confirm` (déjà documentées et testées, l'app ne les utilise pas encore).
6. **Figma fait foi** : écrans de la maquette liés à cette US uniquement.

## Ajouts demandés (hors liste de tâches d'origine)

### Rester connecté
- [ ] **[Front]** Garder la session après la création du compte et après la connexion : stocker le `refreshToken` de façon chiffrée (Android Keystore / DataStore chiffré), jamais en clair ni dans les journaux
- [ ] **[Front]** Au lancement, si une session existe, aller directement à la carte (sans repasser par la connexion)
- [ ] **[Front]** Sur `401 TOKEN_EXPIRED`, renouveler les jetons avec `POST /api/auth/refresh` puis rejouer l'appel ; si le renouvellement échoue, retour à la connexion
- [ ] **[Front]** Remplacer le `DEV_TOKEN` de `local.properties` par le jeton de la session (le jeton de dev ne sert plus qu'aux tests)
- [ ] **[Front]** « Se déconnecter » : `POST /api/auth/logout` puis effacer la session stockée
- [~] **[Back]** Déjà en place : jeton d'accès + jeton de rafraîchissement 30 jours avec rotation (`/api/auth/refresh`, `/api/auth/logout`)
- [ ] **[Test]** Fermer et rouvrir l'app : toujours connecté ; jeton expiré : renouvelé sans action ; session révoquée : retour à la connexion

### Connexion / inscription avec Google (SSO, comme sur l'écran Figma)
- [ ] **[Ops]** Créer le projet Google Cloud et les identifiants OAuth (client Android avec l'empreinte SHA-1 de signature, client Web pour l'audience du jeton), écran de consentement ; identifiants en variables d'environnement. *À faire par l'équipe : demande un compte Google du projet.*
- [ ] **[Back]** Endpoint `POST /api/auth/google` : reçoit l'`idToken` Google, vérifie sa signature, son audience (client Web), son émetteur et `email_verified`, puis connecte ou crée le compte et renvoie la même session que le login
- [ ] **[BDD]** Lier un compte à Google (identifiant `sub` de Google, unique) ; mot de passe facultatif pour un compte créé par Google
- [ ] **[Back]** Compte créé par Google : demander quand même le pseudo, l'avatar et l'acceptation des CGU (écran 2 de l'inscription)
- [ ] **[Back]** E-mail déjà inscrit avec mot de passe : règle à définir (lier automatiquement si Google confirme l'adresse, ou demander le mot de passe une fois)
- [ ] **[Front]** Bouton « Continuer avec Google » selon la maquette, avec Credential Manager (Sign in with Google) ; l'app n'envoie que l'`idToken` à l'API
- [ ] **[Doc]** OpenAPI de `/api/auth/google` ; RGPD : mentionner Google comme tiers dans la politique de confidentialité, ne garder que l'e-mail et le `sub`
- [ ] **[Test]** Jeton Google invalide, d'une autre audience ou expiré : refusé ; premier passage : compte créé ; passages suivants : connexion

## Contradictions relevées (historique)

1. **Code à 6 chiffres ou lien d'activation ?** La US demande un code (15 min, renvoi 1×/min), ce que fait l'API. Les tâches décrivent un lien d'activation (token 24 h, `GET /api/comptes/activation`, page de résultat, `renvoyer-activation`). Proposition : garder le code de la US ; les tâches « lien/token » deviennent « écran de saisie du code » + « renvoyer le code ».
2. **Compte `EN_ATTENTE` ou pas de compte avant validation ?** L'API ne crée le compte qu'après le code (inscription temporaire supprimée après 24 h) : il n'y a pas d'état `EN_ATTENTE` ni de refus de login « compte non activé ».
3. **Email déjà utilisé : 409 ou réponse identique ?** La US interdit de révéler qu'un compte existe ; la tâche demande une 409 explicite. L'API suit la US (409 seulement au moment de la confirmation, dans un cas limite).
4. **Mot de passe : 12 ou 8 caractères ?** La US demande 12, l'API accepte 8 (`PASSWORD_MIN = 8` dans `rules.js`, mêmes cas que le projet d'origine). Il faudra changer la règle **et** les cas partagés `test/fixtures/password-rule-cases.json`.
5. **Routes `/api/comptes` ou `/api/auth/signup` ?** Les routes existantes sont en anglais et documentées dans l'OpenAPI ; proposition : les garder.
6. **Formulaire en 1 ou 2 écrans ?** La US en décrit 2 (e-mail + mot de passe, puis pseudo + avatar) ; une tâche décrit un seul écran avec tous les champs. Proposition : suivre la US et la maquette Figma.

## Réalisé le 6 décembre 2026 (à relire)

### Décisions prises en codant (à valider)
7. **Ordre des écrans = Figma**, pas la US : 06 e-mail + mot de passe + CGU → 07 code → 08 pseudo + avatar.
   L'API suit cet ordre : `/signup` (06), nouvelle route `/signup/verify` (07), `/signup/confirm` (08, crée le compte).
8. **8 avatars** (Figma 09 : Neo, Max, Sam, Ace, Tao, Lily, Zen, Mika = `AVATAR_1` à `AVATAR_8`), pas 3. Avatar attribué au hasard à l'écran 08 (« Il t'a été attribué par défaut »).
9. **Google, même adresse qu'un compte existant** : le compte est lié automatiquement (Google a vérifié l'adresse) et le titulaire reçoit un e-mail. Une adresse déjà liée à un *autre* compte Google est refusée (409).
10. **Google, premier passage** : pas d'écran 06, donc la case CGU est ajoutée à l'écran 08 (absente de la maquette).
11. **« Se souvenir de moi »** décoché (comme Figma) : session en mémoire seulement. Après une inscription, la session est toujours gardée.
12. Compte créé par Google sans mot de passe : la suppression du compte se confirme par une nouvelle connexion Google.

### Pas fait (hors US ou en attente)
- Écran 05 « Mot de passe oublié » : le lien est affiché mais n'ouvre rien.
- Écran 08 : blocs facultatifs « Domaines d'intérêt » / « Compétences » (pop-ups 08a, 08b) non affichés.
- Écran 09 : bulle « Personnalisé » (écran 09a) non affichée.
- Écrans 01-03 « Accueil » : pas dans cette US ; l'app démarre sur la connexion (ou la carte si session).
- Icônes de champ (enveloppe, cadenas, œil, flèche) : icônes Material proches de la maquette, pas les SVG Figma.
- **Google** : configuré et testé (6 décembre 2026). L'app est encore « en test » côté Google : seuls les utilisateurs test peuvent se connecter. Chaque PC qui compile l'app doit ajouter sa SHA-1 (client Android).
- Tests UI Compose (instrumentés) et test sur téléphone : pas faits.

### Ce qu'il faut de ton côté pour Google
1. Projet Google Cloud + écran de consentement OAuth.
2. Client OAuth **Web** → son identifiant va dans `GOOGLE_CLIENT_IDS` (`.env` de l'API) **et** `GOOGLE_WEB_CLIENT_ID` (`local.properties` de l'app).
3. Client OAuth **Android** : package `com.example.emploigo` + empreinte SHA-1 de la clé de debug (`./gradlew signingReport`).

### Vérifications faites
- API : 116 tests (dont 6 Google avec de faux jetons signés localement : mauvaise signature, audience, émetteur, expiré, adresse non vérifiée, liaison, premier passage, suppression).
- App : compile, APK debug construit, tests JVM (règles du mot de passe sur les **mêmes cas** que l'API, copiés dans `app/src/test/resources`).
- Parcours complet appelé à la main sur l'API de dev : inscription → code → profil → connexion.
- Compte de test recréé sur la base de dev : `testtest1` / `Test1234!Test` (12 caractères).

### Fichiers
**API** (`EmploiGo.API/emploiGo.API/`)
- `db/migrations/009_signup_steps.sql`, `010_google_accounts.sql` (nouveaux)
- `src/modules/auth/rules.js` (12 caractères, 8 avatars), `auth.service.js` (signup / verifyCode / confirmSignup / googleSignIn), `auth.routes.js`, `auth.repository.js`, `google.js` (nouveau)
- `src/modules/account/account.routes.js` (suppression d'un compte Google), `src/mail/mailer.js` (e-mail « lié à Google »), `src/config.js` (`GOOGLE_CLIENT_IDS`), `.env.example`, `package.json` (+ `jose`)
- `test/auth.test.js`, `test/google.test.js` (nouveau), `test/helpers.js`, `test/map.test.js`, `test/fixtures/password-rule-cases.json`, `.env.test`
- `openapi/openapi.yaml`, `README.md`

**App** (`EmploiGo/app/src/main/java/com/example/emploigo/`)
- Session : `EmploiGoApp.kt`, `AppGraph.kt`, `data/session/{TokenCipher, SessionStore, SessionManager}.kt`, `data/remote/ApiClient.kt` (`authorized` : jeton + renouvellement sur `TOKEN_EXPIRED`), `data/remote/EstablishmentApi.kt` (plus de `DEV_TOKEN`), `data/EstablishmentRepository.kt`
- Compte : `data/auth/{AuthApi, AuthDtos, AuthFailure, AuthRepository, AccountRules}.kt`
- Écrans (MVI) : `ui/login/{LoginContract, LoginViewModel, LoginScreen}.kt`, `ui/signup/{SignupContract, SignupViewModel, SignupCredentialsScreen, SignupCodeScreen, SignupProfileScreen, AvatarPickerScreen}.kt`, `ui/auth/{AuthMessage, GoogleSignIn}.kt`
- Composants : `ui/components/{AuthFields, AuthButtons, AuthWidgets, AvatarBubble}.kt`
- Navigation : `navigation/{Routes, AppNavHost, SignupNavigation}.kt`
- Ressources : `res/drawable/avatar_1_neo.xml` … `avatar_8_mika.xml` (SVG Figma convertis), `res/values/strings.xml`, `res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml` (jeton exclu des sauvegardes), `AndroidManifest.xml`
- Build : `app/build.gradle.kts` (`GOOGLE_WEB_CLIENT_ID`, Credential Manager, `DEV_TOKEN` retiré), `gradle/libs.versions.toml`
- Test : `app/src/test/java/.../PasswordRuleTest.kt`, `app/src/test/resources/password-rule-cases.json`
