# Conventions du projet EmploiGo (Android / Kotlin / Compose)

Ce document dit **où va chaque fichier** et **comment on le nomme**. Pour les couleurs, voir `PALETTES.md`.

## 1. Arborescence

Tout le code vit sous `com.example.emploigo` (dossier `kotlin+java` dans la vue Android).

```
com.example.emploigo
├── MainActivity.kt          Point d'entrée : thème + NavHost, rien d'autre
├── navigation
│   ├── Routes.kt            Constantes des routes
│   └── AppNavHost.kt        Graphe de navigation
└── ui
    ├── theme                Couleurs, thème, typographie
    │   ├── Color.kt
    │   ├── Theme.kt
    │   └── Type.kt
    ├── components           Éléments réutilisables par plusieurs écrans
    │   └── ThemePicker.kt
    ├── accueil              Un package par écran
    ├── login
    │   ├── LoginScreen.kt
    │   └── LoginViewModel.kt   (quand il y aura de la logique)
    ├── map
    └── offer
```

Prévu plus tard, à créer seulement quand le besoin apparaît (pas avant) :

```
├── model                    Classes de données métier (Offer, Company...)
└── data                     Accès aux données (API, base locale, repositories)
```

## 2. Quoi va où

| Je crée... | Où | Exemple |
| --- | --- | --- |
| Un nouvel écran | Nouveau package `ui/<ecran>` | `ui/offer/OfferScreen.kt` |
| La logique et l'état d'un écran | Même package que l'écran | `ui/offer/OfferViewModel.kt` |
| Un élément utilisé par 2 écrans ou plus | `ui/components` | `OfferCard.kt` |
| Un élément utilisé par un seul écran | Dans le package de cet écran | `ui/map/MapMarker.kt` |
| Une couleur, un style de texte | `ui/theme` | `Color.kt`, `Type.kt` |
| Une route | `navigation/Routes.kt` | `const val OFFER = "offer"` |
| Un lien écran ↔ route | `navigation/AppNavHost.kt` | `composable(Routes.OFFER) { ... }` |
| Une classe de données | `model` | `Offer.kt` |
| Un appel API ou une lecture en base | `data` | `OfferRepository.kt` |
| Un texte affiché | `res/values/strings.xml` | `login_button` |
| Une icône ou une image | `res/drawable` | `ic_favorite.xml` |

Règle de départ : un composant commence dans le package de son écran. Il monte dans `ui/components` **le jour où un second écran en a besoin**.

## 3. Nommage

**Packages**
- Tout en minuscules, un seul mot, sans tiret ni underscore : `login`, `map`, `offer`.
- Un package par écran, nommé d'après l'écran.

**Fichiers et classes** (PascalCase)
- Un fichier porte le nom de son composable principal : `LoginScreen.kt` contient `LoginScreen`.
- Suffixes imposés :
  - `...Screen` : un écran complet, destination de navigation (`LoginScreen`).
  - `...ViewModel` : la logique d'un écran (`LoginViewModel`).
  - `...UiState` : l'état affiché par un écran (`LoginUiState`).
- Un composant réutilisable porte un nom de nom, sans suffixe : `OfferCard`, `ThemePicker`.

**Fonctions et variables** (camelCase)
- Composables : PascalCase, car ce sont des « éléments » (`OfferCard`).
- Callbacks : préfixe `on` + action (`onLoginClick`, `onOfferSelect`, `onThemeChange`).
- Previews : `<Nom>Preview`, en `private`, dans le même fichier que le composable.

**Constantes**
- `UPPER_SNAKE_CASE` dans le code (`Routes.LOGIN`), valeur de route en minuscules (`"login"`).

**Ressources Android** (snake_case, toujours minuscules)
- Drawables : préfixe par type : `ic_` (icône), `img_` (image), `bg_` (fond). Exemple : `ic_favorite.xml`.
- Textes : `<ecran>_<element>` : `login_button`, `map_title`.

## 4. Règles de conception

1. **Un écran ne connaît pas le `NavController`.** Il reçoit des callbacks (`onLoginClick`), et c'est `AppNavHost` qui fait le lien avec `navigate`. L'écran reste ainsi testable et prévisualisable.
2. **Un composant réutilisable est sans état** : il reçoit ses données et des callbacks, il ne décide de rien (voir `ThemePicker`). L'état se décide au-dessus.
3. **Ordre des paramètres d'un composable** : données requises, puis callbacks, puis `modifier: Modifier = Modifier`, puis les paramètres optionnels.
4. **Un composable principal par fichier.** Les petits composables privés qui n'ont de sens que pour lui peuvent rester dans le même fichier.
5. **`MainActivity` reste mince** : thème, surface de fond, `AppNavHost`. Aucun écran dedans.
6. **Navigation** : on passe un **identifiant** entre écrans, jamais un objet entier.
7. **Pas de couleur littérale** dans un écran : tout passe par `EmploiGoTheme.colors` (voir `PALETTES.md`).
8. **Pas de texte en dur** à terme : les textes visibles vont dans `strings.xml` (`stringResource(R.string.login_button)`). Les écrans bidons actuels en contiennent encore, à migrer.
9. **Chaque écran a un `@Preview`** entouré de `EmploiGoTheme`.

## 5. Architecture d'un écran : MVI

Un écran qui a de la logique suit le modèle MVI. Exemple complet : `ui/company`.

| Fichier | Contenu |
| --- | --- |
| `<Ecran>Contract.kt` | `<Ecran>State` (ce qui est affiché, immuable), `<Ecran>Intent` (actions de l'utilisateur), `<Ecran>Effect` (événements ponctuels : snackbar, navigation) |
| `<Ecran>ViewModel.kt` | `state: StateFlow<State>`, `effects: Flow<Effect>` (un `Channel`), une seule entrée publique `onIntent(intent)`, et un `Factory` |
| `<Ecran>Screen.kt` | Récupère le ViewModel avec `viewModel(factory = ...)`, collecte `state` (`collectAsStateWithLifecycle`) et `effects` (`LaunchedEffect`), puis délègue à un `<Ecran>Content` privé et sans état (c'est lui qui a les `@Preview`) |

Règles :
1. Seul le ViewModel produit un nouvel état. L'écran ne fait qu'afficher et envoyer des `Intent`.
2. Un événement qui ne doit arriver qu'une fois (message, navigation décidée par la logique) est un `Effect`, jamais un champ de l'état.
3. Les données passent par un repository **unique**, fourni par `AppContainer` (`EmploiGoApplication`). Ne jamais faire `XxxRepository()` dans un ViewModel.
4. Un argument de navigation se lit dans le `SavedStateHandle` du ViewModel, avec une constante de `Routes` (ex. `Routes.COMPANY_ID_ARG`).
5. Les messages d'erreur sont des `@StringRes` de `strings.xml`, jamais le texte d'une exception.

## 6. Checklist : ajouter un écran

1. Créer le package `ui/<ecran>` (clic droit sur `ui` → New → Package, en effaçant ce qui précède `<ecran>`).
2. Créer `<Ecran>Screen.kt` avec ses callbacks en paramètres, puis son `@Preview`.
3. Ajouter la route dans `Routes.kt`.
4. Ajouter le `composable(Routes.<ECRAN>) { ... }` dans `AppNavHost.kt` et brancher les callbacks sur `navigate`.
5. Si l'écran a de la logique ou charge des données, ajouter `<Ecran>ViewModel.kt` dans le même package.