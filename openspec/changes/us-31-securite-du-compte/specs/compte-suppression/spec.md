# Spec Delta

## Purpose

Permettre au jeune d'exercer son droit à l'effacement : une demande de suppression
confirmée (feuille 21 bis), qui le déconnecte partout, efface les données de l'app
sur l'appareil et lui laisse 10 jours pour changer d'avis.

## ADDED Requirements

### Requirement: Feuille de confirmation de la suppression
Toucher « Supprimer mon compte » sur l'écran 21 SHALL ouvrir la feuille 21 bis.
Elle explique les conséquences : le compte et toutes ses données (favoris,
démarches) sont supprimés définitivement dans 10 jours, et une reconnexion avant
cette date annule la demande. Elle contient un champ mot de passe masqué, la case
« Je comprends que mon compte sera supprimé définitivement dans 10 jours. », le
bouton « Supprimer dans 10 jours » et le bouton « Annuler ».

#### Scenario: Ouvrir la confirmation
- **GIVEN** le jeune est sur l'écran Sécurité du compte
- **WHEN** il touche « Supprimer mon compte »
- **THEN** la feuille « Supprimer ton compte ? » s'ouvre et explique les conséquences
- **AND** le champ mot de passe est vide et masqué, et la case est décochée

#### Scenario: Annuler
- **GIVEN** la feuille de suppression est ouverte
- **WHEN** le jeune touche « Annuler », glisse la feuille vers le bas ou utilise le retour système
- **THEN** la feuille se ferme, rien n'est envoyé et le compte reste intact

### Requirement: Confirmation exigée avant toute demande
Le bouton « Supprimer dans 10 jours » SHALL rester inactif tant que le mot de passe
est vide ou que la case n'est pas cochée. Aucune demande ne part sans ces deux
conditions.

#### Scenario: Case non cochée
- **GIVEN** le jeune a saisi son mot de passe
- **AND** la case « Je comprends… » n'est pas cochée
- **THEN** le bouton « Supprimer dans 10 jours » est inactif et aucune demande ne part

#### Scenario: Mot de passe vide
- **GIVEN** la case est cochée et le champ mot de passe est vide
- **THEN** le bouton « Supprimer dans 10 jours » est inactif

### Requirement: Mot de passe incorrect à la suppression
Si l'API refuse le mot de passe, l'app SHALL afficher « Mot de passe incorrect »
sous le champ, garder la feuille ouverte et le compte reste intact.

#### Scenario: Mauvais mot de passe
- **GIVEN** la case est cochée et le mot de passe saisi est faux
- **WHEN** le jeune touche « Supprimer dans 10 jours »
- **THEN** le message « Mot de passe incorrect » s'affiche dans la feuille
- **AND** le jeune reste connecté et son compte est intact

### Requirement: Demande de suppression acceptée
Quand l'API accepte la demande, l'app SHALL effacer tout son stockage local (jetons
compris) et revenir à l'écran de connexion. Celui-ci affiche un message avec la
date d'effacement définitif renvoyée par l'API et rappelle qu'une connexion avant
cette date annule la demande.

#### Scenario: Demande enregistrée
- **GIVEN** la case est cochée et le mot de passe est juste
- **WHEN** le jeune touche « Supprimer dans 10 jours »
- **THEN** l'écran de connexion s'affiche avec « Ton compte sera supprimé définitivement le 24 décembre 2026. Connecte-toi avant cette date pour annuler. »
- **AND** au relancement de l'app, aucune session n'est reprise

### Requirement: Déconnexion de toutes les sessions et e-mail
Une demande acceptée SHALL déconnecter le jeune de toutes ses sessions, sur tous
ses appareils. Un e-mail est envoyé à l'adresse du compte : il donne la date
d'effacement définitif et précise qu'une connexion avant cette date annule la
demande.

#### Scenario: Autre appareil déconnecté
- **GIVEN** le jeune est aussi connecté sur un second appareil
- **WHEN** sa demande de suppression est acceptée
- **THEN** au prochain appel, le second appareil revient à l'écran de connexion

#### Scenario: E-mail de demande
- **WHEN** la demande est acceptée
- **THEN** un e-mail indique la date d'effacement définitif et le moyen d'annuler

### Requirement: Annulation par reconnexion et effacement après 10 jours
Une connexion réussie dans les 10 jours qui suivent la demande SHALL annuler la
demande et rendre au jeune son compte intact. Sans reconnexion, toutes les données
du compte (pseudo, avatar, e-mail, mot de passe, carnet de démarches, historique)
sont supprimées définitivement 10 jours après la demande.

#### Scenario: Reconnexion pendant le délai
- **GIVEN** le jeune a demandé la suppression il y a 3 jours
- **WHEN** il se connecte avec son e-mail ou pseudo et son mot de passe
- **THEN** il arrive sur la carte et retrouve ses favoris et ses démarches

#### Scenario: Effacement après le délai
- **GIVEN** le jeune a demandé la suppression il y a plus de 10 jours sans se reconnecter
- **WHEN** quelqu'un tente de se connecter avec ses identifiants
- **THEN** la connexion est refusée avec le message générique de la connexion, qui ne révèle pas si le compte a existé

### Requirement: Erreurs réseau et serveur de la demande de suppression
En cas d'absence de réseau, de délai dépassé ou d'erreur serveur, l'app SHALL
afficher un message qui invite à réessayer, garder la feuille ouverte avec le mot de
passe et la case, et considérer que rien n'est enregistré : le compte reste actif et
le jeune reste connecté. Pendant l'envoi, un état de chargement est visible et un
second envoi est impossible.

#### Scenario: Erreur serveur pendant la demande
- **GIVEN** l'API répond par une erreur serveur
- **WHEN** le jeune touche « Supprimer dans 10 jours »
- **THEN** un message invite à réessayer
- **AND** le jeune reste connecté et son compte est intact

#### Scenario: Double toucher pendant l'envoi
- **GIVEN** une demande de suppression est en cours
- **WHEN** le jeune touche à nouveau le bouton
- **THEN** aucune seconde demande n'est envoyée
