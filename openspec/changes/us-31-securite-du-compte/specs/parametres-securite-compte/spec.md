# Spec Delta

## Purpose

Donner au jeune connecté un chemin court et constant vers les réglages de son
compte : la feuille Paramètres (écran 22), ouverte depuis la carte, mène à l'écran
Sécurité du compte (écran 21).

## ADDED Requirements

### Requirement: Ouverture des Paramètres depuis la carte
L'app SHALL proposer sur la carte un bouton Paramètres qui ouvre la feuille
Paramètres (écran 22) par-dessus la carte. La feuille se ferme par le bouton
« Fermer », par un glissement vers le bas ou par le retour système, et la carte
reste dans l'état où le jeune l'a laissée.

#### Scenario: Ouvrir puis fermer les Paramètres
- **GIVEN** le jeune est connecté et voit la carte
- **WHEN** il touche le bouton Paramètres
- **THEN** la feuille Paramètres s'ouvre avec le groupe « Compte »
- **WHEN** il touche « Fermer »
- **THEN** la feuille se ferme et la carte garde son cadrage

#### Scenario: Fermer par le retour système
- **GIVEN** la feuille Paramètres est ouverte
- **WHEN** le jeune utilise le retour système
- **THEN** la feuille se ferme sans quitter la carte

### Requirement: Groupe Compte des Paramètres
Le groupe « Compte » de la feuille Paramètres SHALL contenir « Sécurité du
compte », qui ouvre l'écran 21, et « Se déconnecter », qui ferme la session, efface
le stockage local de l'app et renvoie à l'écran de connexion.

#### Scenario: Accéder à la Sécurité du compte
- **GIVEN** la feuille Paramètres est ouverte
- **WHEN** le jeune touche « Sécurité du compte »
- **THEN** l'écran Sécurité du compte s'affiche
- **AND** le retour le ramène à la carte

#### Scenario: Se déconnecter depuis les Paramètres
- **GIVEN** la feuille Paramètres est ouverte
- **WHEN** le jeune touche « Se déconnecter »
- **THEN** l'écran de connexion s'affiche
- **AND** au relancement de l'app, aucune session n'est reprise

### Requirement: Contenu de l'écran Sécurité du compte
L'écran 21 SHALL afficher une ligne « Modifier mon mot de passe », qui ouvre le
formulaire de l'écran 21 ter en un seul toucher, et une ligne « Supprimer mon
compte », placée dans une zone distincte, de couleur danger, dont le texte dit que
le compte sera supprimé définitivement sous 10 jours.

#### Scenario: Ouvrir le formulaire de mot de passe en un clic
- **GIVEN** le jeune est sur l'écran Sécurité du compte
- **WHEN** il touche « Modifier mon mot de passe »
- **THEN** le formulaire « Mot de passe » (écran 21 ter) s'affiche

#### Scenario: Zone de suppression signalée comme irréversible
- **GIVEN** le jeune est sur l'écran Sécurité du compte
- **THEN** la ligne « Supprimer mon compte » est séparée des autres lignes, dans la couleur danger du thème
- **AND** son texte indique « Ton compte sera supprimé définitivement sous 10 jours. »

### Requirement: Session expirée pendant les réglages
Si la session du jeune n'est plus valable pendant qu'il est dans les écrans de
réglages, l'app SHALL le renvoyer à l'écran de connexion au lieu d'afficher une
erreur.

#### Scenario: Jeton de rafraîchissement refusé
- **GIVEN** le jeune est sur l'écran Sécurité du compte
- **AND** sa session a été révoquée sur un autre appareil
- **WHEN** l'app tente un appel au nom du jeune
- **THEN** l'écran de connexion s'affiche
