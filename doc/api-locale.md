# Brancher l'app sur l'API locale

En attendant la carte et l'écran de connexion, l'app peut lire les vraies données de l'API EmploiGo (Node.js) qui tourne sur ton PC.

## 1. Démarrer l'API

Dans le dossier `emploiGo.API` (voir son README) : base PostgreSQL démarrée, puis `npm run dev`.
Vérifier : http://localhost:3000/api/ping doit répondre `{"status":"ok"}`.

## 2. Créer un compte de test

Sur http://localhost:3000/api/docs (Swagger) :

1. `POST /api/auth/signup` avec un e-mail, un pseudo, un avatar (`AVATAR_1`) et un mot de passe (8 caractères minimum, avec majuscule, minuscule, chiffre et caractère spécial).
2. Le code à 6 chiffres s'affiche **dans la console de l'API** (`MAIL_MODE=log`).
3. `POST /api/auth/signup/confirm` avec le `registrationId` et ce code.

## 3. Renseigner `local.properties`

À la racine du projet Android (ce fichier n'est **jamais** commité) :

```properties
emploigo.dev.login=ton_pseudo_ou_email
emploigo.dev.password=ton_mot_de_passe
# Facultatif : par défaut http://10.0.2.2:3000/api/ (10.0.2.2 = ton PC vu depuis l'émulateur).
# Sur un vrai téléphone, mettre l'adresse IP du PC sur le Wi-Fi, et l'ajouter dans
# app/src/debug/res/xml/network_security_config.xml.
# emploigo.api.url=http://10.0.2.2:3000/api/
```

Puis **Sync Gradle** et relancer l'app.

- Compte renseigné : l'app lit l'API (`RemoteCompanyRepository`).
- Rien de renseigné : l'app garde les données fictives (`FakeCompanyRepository`).
- Le compte n'existe que dans les builds **debug**. Le build release ne contient ni compte ni HTTP non chiffré.

## 4. Tester la fiche

Connexion → carte → **Voir les entreprises** → toucher une entreprise → fiche.
L'en-tête de la liste indique la source : « Données de l'API locale » ou « Données fictives ».

| Ce que tu vois | Cause probable |
| --- | --- |
| « La liste n'a pas pu être chargée » | API arrêtée, mauvaise adresse, ou base vide (`npm run seed:dev`) |
| « Connexion à l'API refusée » | Pseudo ou mot de passe faux dans `local.properties` |
| Liste vide | Aucune entreprise publiée dans la base |

## Ce qui est provisoire

- La connexion automatique avec le compte de test (`EmploiGoApi`) : à remplacer par l'écran de connexion branché sur `POST /api/auth/login`.
- Le bouton « Voir les entreprises » de la carte et l'écran `ui/companylist` : ils servent à ouvrir les fiches tant que les marqueurs n'existent pas.
- Seule la première page de 50 entreprises est chargée.
