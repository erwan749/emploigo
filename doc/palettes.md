# Palettes et conventions de couleurs (EmploiGo, Android / Compose)

Source de vérité : les palettes extraites des maquettes Figma (`Palettes_de_couleurs.md`).
Implémentation : `ui/theme/Color.kt` (tokens + palettes) et `ui/theme/Theme.kt` (thème).

## 1. Principe

L'app ne manipule **jamais** une couleur littérale. Elle manipule des **tokens sémantiques** : un nom qui décrit un rôle (`bg`, `surface`, `primary`...). Chaque thème fournit une valeur pour chacun des mêmes tokens. Changer de thème revient à changer de palette, sans toucher aux écrans.

Il y a 4 thèmes :

| `AppTheme` | Maquette | Mode |
| --- | --- | --- |
| `V2_SOMBRE` | Final v2 | sombre |
| `V2_CLAIR` | Final v2 · Thème clair | clair |
| `ML_SOMBRE` | Final Mission Locale | sombre |
| `ML_CLAIR` | Final Mission Locale | clair |

## 2. Fichiers

| Fichier | Rôle |
| --- | --- |
| `Color.kt` | La classe `EmploiGoColors` (liste des tokens) et les 4 palettes (`V2SombreColors`, `V2ClairColors`, `MlSombreColors`, `MlClairColors`). |
| `Theme.kt` | L'enum `AppTheme`, le composable `EmploiGoTheme`, l'accès `EmploiGoTheme.colors` et le pont vers Material 3. |
| `Type.kt` | Typographie (inchangé). |

## 3. Utilisation

Dans `MainActivity` :

```kotlin
setContent {
    EmploiGoTheme(appTheme = AppTheme.ML_SOMBRE) {
        AppNavHost()
    }
}
```

Dans un écran :

```kotlin
val colors = EmploiGoTheme.colors

Box(Modifier.background(colors.bg)) {
    Text("Titre", color = colors.text)
    Button(
        onClick = { },
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
        ),
    ) { Text("Se connecter") }
}
```

Les composants Material 3 (`Button`, `Text`, `Scaffold`...) reprennent déjà les couleurs du thème sans rien préciser. On passe par `EmploiGoTheme.colors` dès qu'on a besoin d'un token que Material ne connaît pas (`panel`, `selection`, `favorite`, `location`, `company1`...).

Dans un `@Preview`, entoure toujours le contenu du thème :

```kotlin
@Preview
@Composable
fun LoginScreenPreview() {
    EmploiGoTheme(appTheme = AppTheme.ML_CLAIR) { LoginScreen(onLoginClick = {}) }
}
```

## 4. Conventions

**Nommage**
- Un token = un **rôle**, pas une couleur. On écrit `primary`, jamais `green` ou `lime`.
- Les noms CSS en `kebab-case` deviennent du `camelCase` : `--color-text-secondary` → `textSecondary`, `--color-on-primary` → `onPrimary`.
- Le préfixe `on` désigne ce qui se pose **sur** une couleur : `onPrimary` est le texte/l'icône sur `primary`. On associe toujours les deux ensemble.
- Le suffixe `Subtle` désigne une teinte transparente légère (fond d'étiquette sélectionnée).
- Le suffixe `Inverse` désigne l'inverse du thème : `surfaceInverse` est sombre dans un thème clair, clair dans un thème sombre. `textInverse` se pose dessus.

**Règles d'usage**
1. Aucun `Color(0x...)` dans un écran ou un composant. Toute couleur vient de `EmploiGoTheme.colors`. Une nouvelle couleur s'ajoute d'abord à `EmploiGoColors` et aux 4 palettes.
2. `surface` ≠ `panel`. `surface` sert aux cartes, champs et lignes de liste. `panel` sert à tout élément qui **passe au-dessus** d'un autre (volet, fenêtre, pop-up). Dans `ML_SOMBRE`, `surface` est transparent : sur un élément superposé il laisserait voir ce qu'il y a dessous, d'où `panel` (opaque).
3. Les couleurs avec transparence sont calculées pour être posées sur `bg`. Hors de `bg`, utiliser `panel`.
4. `primary` sert de **fond** de bouton (avec `onPrimary`). Dans les thèmes clairs, ne jamais l'utiliser comme couleur de texte : utiliser `link`.
5. Sur un fond `surface` du thème `V2_SOMBRE`, le texte secondaire se met en `textOnSurfaceSecondary` (le bleu ciel de `textSecondary` n'y atteint que 4,06:1).
6. `location` est réservé à la position de l'utilisateur sur la carte. Ne pas le réutiliser pour autre chose.
7. Les états sélectionnés (onglet, case, option, curseur) utilisent `selection` + `onSelection`, pas `primary`.
8. Aucune information transmise par la couleur seule : doubler d'un symbole ou d'un texte (favori, sélection, alerte).

## 5. Correspondance des rôles

| Token Kotlin | Rôle |
| --- | --- |
| `bg` | Fond des écrans |
| `bgBar` | Barre haute au-dessus de la carte |
| `surface` | Cartes, champs, lignes de liste |
| `surfaceInverse` | Marqueurs et boutons de la carte, toast, champ de recherche |
| `panel` | Volets, fenêtres, pop-ups |
| `text` / `textSecondary` | Texte principal / sous-titres et détails |
| `textOnSurfaceSecondary` | Texte secondaire posé sur `surface` |
| `textInverse` / `textInverseSecondary` | Texte et détails sur `surfaceInverse` |
| `border` / `borderSubtle` / `borderStrong` | Contours : cartes et boutons / lignes de liste / champs de saisie |
| `primary` / `onPrimary` | Action principale et son contenu |
| `selection` / `onSelection` / `selectionSubtle` | États sélectionnés, leur contenu, leur fond léger |
| `link` | Liens texte |
| `info` | Information |
| `favorite` | Cœur favori rempli |
| `danger` / `onDanger` | Action destructive et son contenu |
| `location` / `locationHalo` | Position de l'utilisateur et son halo |
| `scrim` | Voile derrière les fenêtres |
| `company1` à `company4` | Logos et points d'entreprises sur la carte |

## 6. Pont vers Material 3

| Material 3 | Token EmploiGo |
| --- | --- |
| `primary` / `onPrimary` | `primary` / `onPrimary` |
| `secondary` / `onSecondary` | `selection` / `onSelection` |
| `background` | `bg` |
| `surface` | `surface` |
| `surfaceVariant` | `panel` |
| `onBackground`, `onSurface` | `text` |
| `onSurfaceVariant` | `textSecondary` |
| `error` / `onError` | `danger` / `onDanger` |
| `outline` / `outlineVariant` | `borderStrong` / `border` |
| `scrim` | `scrim` |

## 7. Valeurs déduites (✱)

La maquette ne définit pas tous les tokens dans tous les thèmes. Pour garder une classe unique, les valeurs manquantes ont été déduites et sont marquées `✱` dans `Color.kt`. À valider avec la maquette :

- `V2_SOMBRE` : `link` (= `primary`), `info`, `onDanger`.
- `V2_CLAIR` : `textOnSurfaceSecondary`, `textInverseSecondary`, `borderSubtle`, `info`, `danger`, `onDanger`.
- `ML_SOMBRE` : `textOnSurfaceSecondary`, `textInverseSecondary`.
- `ML_CLAIR` : `textOnSurfaceSecondary`, `textInverseSecondary`, `borderSubtle`.

## 8. Contrastes

Les rapports WCAG 2.1 de chaque paire texte/fond sont dans `Palettes_de_couleurs.md`. Règle : texte courant au minimum AA (4,5:1), grand texte au minimum 3:1. Toute nouvelle paire doit être vérifiée avant d'être ajoutée.

## 9. Évolutions prévues

- **Mode daltonien** : palettes Okabe-Ito de remplacement des accents (protanopie, deutéranopie, tritanopie), à brancher via un paramètre supplémentaire de `EmploiGoTheme`.
- **Persistance du thème choisi** (DataStore) et choix automatique selon le mode système.

## 10. Ajouter un token ou un thème

- **Nouveau token** : l'ajouter à `EmploiGoColors`, renseigner les 4 palettes (le compilateur signale celles oubliées), le documenter dans la section 5.
- **Nouveau thème** : créer une palette `EmploiGoColors(...)` dans `Color.kt`, l'ajouter à l'enum `AppTheme`, mettre à jour la section 1.