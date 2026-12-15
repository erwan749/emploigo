# Proposal : sécurité du compte (US 31)

User story Azure DevOps **AB#31** : « En tant qu'utilisateur, je souhaite pouvoir
modifier mon mot de passe ou supprimer mon compte ». Branche `feat/us-31`, une pull
request Azure DevOps. Fiches techniques reprises : tâches AB#68 à AB#74.

## Why

Un jeune connecté ne peut aujourd'hui ni changer son mot de passe ni demander
l'effacement de son compte depuis l'app : la carte propose seulement « Se
déconnecter ». Ces deux actions font partie du MVP (volet Compte de la note de
cadrage), et la suppression est un droit RGPD (droit à l'effacement). La démo du
vendredi 18 décembre doit les montrer.

## What Changes

- Écran **22 Paramètres** : feuille modale ouverte depuis la carte. Ce change n'y
  met que le groupe « Compte » : « Sécurité du compte » et « Se déconnecter » (le
  bouton actuel de la carte y est déplacé).
- Écran **21 Sécurité du compte** : une ligne « Modifier mon mot de passe » et une
  ligne « Supprimer mon compte », dans une zone rouge signalée comme irréversible.
- Écran **21 ter Modifier mon mot de passe** : mot de passe actuel, nouveau mot de
  passe avec ses 5 règles mises à jour à chaque frappe, confirmation. Les trois
  champs sont masqués, avec l'œil pour les afficher. L'app traite les réponses de
  l'API : mot de passe actuel incorrect, nouveau identique à l'ancien, mot de passe
  trop faible, blocage de 15 minutes après 3 échecs. En cas de succès, elle garde
  la nouvelle session et confirme le changement.
- Feuille **21 bis Supprimer mon compte** : conséquences, mot de passe masqué, case
  « Je comprends que mon compte sera supprimé définitivement dans 10 jours. ».
  Le bouton « Supprimer dans 10 jours » reste inactif tant que le mot de passe ou
  la case manque. Après une demande acceptée, l'app efface tout son stockage
  local, revient à la connexion et affiche la date d'effacement.
- Gestion commune des erreurs réseau et serveur sur les deux formulaires : message,
  champs conservés, chargement visible, pas de double envoi.
- Création du package `domain` (première règle métier portée par l'app) :
  interfaces et erreurs du compte, cas d'usage, et règles du mot de passe déplacées
  depuis `data/auth`.

### Écarts relevés entre le backlog, Figma et l'API

- **Accès à la suppression.** Le critère dit « depuis Mon compte », mais Figma et la
  tâche 72 la placent dans l'écran 21. On suit Figma.
- **Texte de la case à cocher.** Le critère propose « Je comprends que cette action
  est définitive », mais Figma et la tâche 72 disent « … supprimé définitivement
  dans 10 jours. ». On suit Figma.
- **Composants déjà présents sur `dev`.** La tâche 68 demande de créer
  `ChampMotDePasse` et `ReglesMotDePasse`. Ils existent déjà sous les noms
  `AuthTextField(isPassword)` et `PasswordRulesList` : on les réutilise. Le client
  authentifié (Bearer et rafraîchissement) existe aussi : `SessionManager.authorized`.
- **Ligne « Modifier mon adresse e-mail » (écran 21).** Le MVP ne prévoit pas cette
  fonction, et ce change ne l'affiche pas.
- **« Dernière modification il y a 3 mois » (écran 21).** L'API ne fournit pas cette
  date (le schéma `Account` n'a pas de `passwordChangedAt`). Un texte fixe la
  remplace, et le besoin est signalé à l'API.

## Capabilities

### New Capabilities

- `parametres-securite-compte` : accès aux réglages du compte, de la feuille
  Paramètres (22) jusqu'à l'écran Sécurité du compte (21).
- `compte-modification-mot-de-passe` : formulaire, contrôles, blocage et résultat du
  changement de mot de passe d'un compte connecté (21 ter).
- `compte-suppression` : demande de suppression du compte avec confirmation,
  effacement local et information sur la date d'effacement (21 bis).

### Modified Capabilities

Aucune (aucune spec n'existe encore dans `openspec/specs/`).

## Périmètre

- **Point du MVP couvert** : Compte, avec la modification du mot de passe et la
  suppression du compte.
- **Hors de ce change** :
  - les autres entrées de l'écran 22 (Mon profil 18, Apparence 20, politique de
    confidentialité, CGU), réservées à leurs propres US ;
  - la modification de l'adresse e-mail (hors MVP) ;
  - tout le travail côté API des tâches 68, 70, 73 et 74, qui se fait dans le dépôt
    `../API`.

## Impact

- **Android** :
  - nouveaux `ui/settings`, `ui/security`, `ui/security/password`,
    `ui/security/deletion` ;
  - nouveau package `domain/account` ;
  - nouveaux `data/account` (API et repository) ;
  - modifications de `SessionManager`, `AppGraph`, `Routes`, `AppNavHost`,
    `MapScreen` (bouton Paramètres à la place de « Se déconnecter »), `LoginScreen`
    (message après une demande de suppression) et des imports de l'inscription
    (règles déplacées) ;
  - `strings.xml` et `dimens.xml` enrichis.
- **API, besoins à signaler** (le contrat `openapi.yaml` fait foi) :
  - `DELETE /api/me` doit devenir une **demande** (réponse avec la date
    d'effacement), ce qui correspond à la tâche 73. Aujourd'hui, l'API répond 204 et
    efface tout de suite.
  - La réponse `429 PASSWORD_LOCKED` de `PUT /api/me/password` existe dans le code
    mais n'est pas documentée dans `openapi.yaml`.
  - Une date de dernier changement du mot de passe manque pour l'écran 21.
  - L'écran ne peut montrer la date d'effacement qu'une fois la tâche 73 livrée.
    D'ici là, l'app ne sait pas l'afficher (voir design.md).
- **RGPD** :
  - aucune donnée nouvelle n'est collectée ;
  - le mot de passe ne transite que vers l'API, en HTTPS, n'est jamais journalisé et
    n'est pas gardé en mémoire après l'envoi ;
  - après une demande de suppression, l'app efface tout son stockage local (jeton de
    rafraîchissement chiffré) ;
  - l'effacement définitif des données côté serveur, 10 jours après la demande,
    dépend de l'API.
