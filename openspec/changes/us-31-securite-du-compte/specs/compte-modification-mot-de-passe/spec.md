# Spec Delta

## Purpose

Permettre au jeune connecté de changer son mot de passe en toute sécurité :
formulaire de l'écran 21 ter, contrôles identiques à ceux de l'inscription,
blocage après des échecs répétés et information sur le changement.

## ADDED Requirements

### Requirement: Formulaire de modification du mot de passe
L'écran 21 ter SHALL demander le mot de passe actuel, le nouveau mot de passe et sa
confirmation, dans cet ordre. Les trois champs sont masqués à la saisie, et chacun
a un œil qui affiche ou masque son contenu.

#### Scenario: Champs masqués par défaut
- **GIVEN** le jeune ouvre l'écran 21 ter
- **THEN** il voit les champs « Mot de passe actuel », « Nouveau mot de passe » et « Confirmer le nouveau mot de passe »
- **AND** le texte saisi dans chacun est masqué

#### Scenario: Afficher un mot de passe avec l'œil
- **GIVEN** le jeune a saisi son mot de passe actuel
- **WHEN** il touche l'œil de ce champ
- **THEN** le texte de ce champ seul devient lisible
- **AND** un second toucher le masque à nouveau

### Requirement: Règles du nouveau mot de passe
Le nouveau mot de passe SHALL respecter les règles de l'inscription : 12 à 128
caractères, au moins une majuscule, une minuscule, un chiffre et un caractère
spécial. Les 5 règles s'affichent sous le champ et chacune passe à l'état « validé »
dès qu'elle est respectée, à chaque frappe.

#### Scenario: Règles mises à jour en temps réel
- **GIVEN** le champ « Nouveau mot de passe » est vide
- **WHEN** le jeune saisit « Soleil »
- **THEN** les règles « Une majuscule » et « Une minuscule » sont validées
- **AND** « Au moins 12 caractères », « Un chiffre » et « Un caractère spécial » restent à valider

#### Scenario: Mot de passe trop faible refusé par l'API
- **GIVEN** l'API répond `WEAK_PASSWORD` au changement
- **THEN** un message explique que le mot de passe ne respecte pas les règles
- **AND** le mot de passe n'est pas modifié

### Requirement: Envoi seulement si le formulaire est complet et cohérent
Le bouton « Enregistrer le mot de passe » SHALL rester inactif tant que le mot de
passe actuel est vide, que le nouveau ne respecte pas les 5 règles, ou que la
confirmation diffère du nouveau mot de passe. Une confirmation différente affiche
un message sous son champ.

#### Scenario: Confirmation différente
- **GIVEN** le nouveau mot de passe respecte les 5 règles
- **WHEN** le jeune saisit une confirmation différente puis quitte le champ
- **THEN** le message « Les mots de passe ne correspondent pas » s'affiche
- **AND** le bouton « Enregistrer le mot de passe » reste inactif et rien n'est envoyé

#### Scenario: Formulaire valide
- **GIVEN** le mot de passe actuel est saisi, le nouveau respecte les 5 règles et la confirmation est identique
- **THEN** le bouton « Enregistrer le mot de passe » est actif

### Requirement: Mot de passe actuel incorrect
Si l'API indique que le mot de passe actuel est faux, l'app SHALL afficher « Mot de
passe actuel incorrect » sous ce champ, avec le nombre d'essais restants s'il est
connu. Le mot de passe n'est pas modifié et les autres champs restent remplis.

#### Scenario: Mauvais mot de passe actuel
- **GIVEN** le formulaire est valide mais le mot de passe actuel est faux
- **WHEN** le jeune touche « Enregistrer le mot de passe »
- **THEN** le message « Mot de passe actuel incorrect » s'affiche, avec « Encore 2 essais » si l'API l'indique
- **AND** le nouveau mot de passe et sa confirmation restent saisis

### Requirement: Nouveau mot de passe identique à l'ancien
Si l'API répond que le nouveau mot de passe est identique à l'actuel
(`SAME_PASSWORD`), l'app SHALL afficher un message d'erreur sous le champ « Nouveau
mot de passe ». Rien n'est modifié.

#### Scenario: Même mot de passe
- **GIVEN** le jeune saisit comme nouveau mot de passe son mot de passe actuel
- **WHEN** il touche « Enregistrer le mot de passe »
- **THEN** le message « Choisis un mot de passe différent de l'actuel » s'affiche
- **AND** le mot de passe n'est pas modifié

### Requirement: Blocage après 3 échecs
Après 3 échecs sur le mot de passe actuel, la modification SHALL être bloquée
pendant 15 minutes. L'app affiche l'heure de fin du blocage et garde le bouton
inactif jusqu'à cette heure, même si le jeune quitte puis rouvre l'écran pendant que
l'app reste ouverte.

#### Scenario: Troisième échec
- **GIVEN** le jeune a déjà fait 2 essais faux
- **WHEN** il envoie un troisième mot de passe actuel faux
- **THEN** l'app affiche « Trop d'essais. Tu pourras réessayer à 14 h 32 » (heure renvoyée par l'API)
- **AND** le bouton « Enregistrer le mot de passe » reste inactif jusqu'à cette heure

#### Scenario: Fin du blocage
- **GIVEN** la modification est bloquée jusqu'à 14 h 32
- **WHEN** l'heure de fin est passée
- **THEN** le message de blocage disparaît et le bouton redevient actif si le formulaire est valide

### Requirement: Résultat d'une modification réussie
Quand l'API accepte le changement, l'app SHALL garder la nouvelle session, effacer
les champs, revenir à l'écran Sécurité du compte et afficher un message de
confirmation. L'ancien mot de passe ne permet plus de se connecter ; le nouveau, si.

#### Scenario: Modification réussie
- **GIVEN** le formulaire est valide et le mot de passe actuel est juste
- **WHEN** le jeune touche « Enregistrer le mot de passe »
- **THEN** l'écran Sécurité du compte s'affiche avec le message « Ton mot de passe a bien été modifié »
- **AND** le jeune reste connecté sur cet appareil

#### Scenario: Reconnexion avec le nouveau mot de passe
- **GIVEN** le jeune a modifié son mot de passe puis s'est déconnecté
- **WHEN** il se connecte avec l'ancien mot de passe
- **THEN** la connexion est refusée
- **WHEN** il se connecte avec le nouveau mot de passe
- **THEN** il arrive sur la carte

### Requirement: Information et déconnexion des autres appareils
Après une modification réussie, le système SHALL envoyer un e-mail d'information à
l'adresse du compte et déconnecter les sessions ouvertes sur les autres appareils.
L'appareil qui a fait la modification reste connecté.

#### Scenario: E-mail de changement de mot de passe
- **WHEN** la modification réussit
- **THEN** un e-mail signale le changement de mot de passe à l'adresse du compte

#### Scenario: Autre appareil déconnecté
- **GIVEN** le jeune est aussi connecté sur un second appareil
- **WHEN** il modifie son mot de passe sur le premier
- **THEN** au prochain appel, le second appareil revient à l'écran de connexion

### Requirement: Erreurs réseau et serveur du formulaire de mot de passe
En cas d'absence de réseau, de délai dépassé ou d'erreur serveur, l'app SHALL
afficher un message qui invite à réessayer, garder les champs remplis et ne rien
considérer comme modifié. Pendant l'envoi, un état de chargement est visible et un
second envoi est impossible.

#### Scenario: Pas de réseau
- **GIVEN** l'appareil n'a pas de connexion
- **WHEN** le jeune touche « Enregistrer le mot de passe »
- **THEN** un message indique qu'il n'y a pas de connexion et invite à réessayer
- **AND** les trois champs restent remplis

#### Scenario: Double toucher pendant l'envoi
- **GIVEN** une demande de changement est en cours
- **WHEN** le jeune touche à nouveau le bouton
- **THEN** aucune seconde demande n'est envoyée
