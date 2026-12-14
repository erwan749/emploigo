# EmploiGo — Journaux de l'API : fiche de transmission aux Ops

Nov 25, 2026 · @Adrien

## Objet

L'API EmploiGo produit des journaux exploitables : du JSON sur la sortie standard, une ligne par événement. Cette fiche décrit leur format et propose 6 alertes, pour que la zone SOC puisse les collecter, les corréler dans Grafana Loki et alerter.

Les choix de collecte, d'étiquettes, de seuils et de durée de conservation reviennent aux Ops : la dernière section liste les points à trancher ensemble.

## Où et comment l'API écrit ses journaux

L'API n'écrit aucun fichier de journal : tout passe par la sortie standard du conteneur, que Docker conserve avec rotation.

1. **API** : la bibliothèque `pino` écrit chaque événement en JSON sur la sortie standard (`src/logger.js`). Chaque requête HTTP produit une ligne (`pino-http`).
2. **Docker** : le `compose.yml` de l'API utilise le pilote `json-file` avec rotation, 5 fichiers de 10 Mo au plus.
3. **Collecte (Ops)** : un agent lit ces journaux sur la machine (syslog-ng d'après la note de cadrage, ou Promtail / Grafana Alloy) et les envoie au serveur de collecte.
4. **Loki et Grafana (Ops)** : corrélation, tableaux de bord et règles d'alerte.
5. **Notification (Ops)** : un point de contact Grafana, par exemple un webhook vers un canal Teams de l'équipe.

Le niveau de détail se règle avec la variable `LOG_LEVEL` : `info` par défaut en production, `debug` en développement.

## Format d'une ligne de journal

Chaque ligne est un objet JSON autonome. Les requêtes HTTP ont toutes la même forme. Voici une ligne réelle, relevée le 25 novembre 2026 pendant les tests de l'inscription :

```json
{"level":30,"time":"2026-11-25T10:37:21.535Z","service":"emploigo-api","env":"development","req":{"id":1,"method":"POST","url":"/api/auth/signup","ip":"::1"},"res":{"statusCode":202},"responseTime":279,"msg":"request completed"}
```

| Champ | Contenu |
| --- | --- |
| `level` | Niveau en nombre (tableau suivant) |
| `time` | Horodatage ISO 8601, en UTC |
| `service` | Toujours `emploigo-api` |
| `env` | `development`, `test` ou `production` |
| `req.id`, `req.method`, `req.url`, `req.ip` | Numéro de la requête, méthode, chemin, adresse IP du client |
| `res.statusCode` | Code de réponse HTTP |
| `responseTime` | Durée de traitement, en millisecondes |
| `msg` | Message : `request completed`, `request errored`, ou un message métier en français |
| `err` | En cas d'erreur : type, message et pile d'appels |

| `level` | Nom | Utilisation dans l'API |
| --- | --- | --- |
| 20 | debug | Détails de développement (absents en production) |
| 30 | info | Requête réussie, démarrage, purge des données expirées |
| 40 | warn | Réponse 4xx, jeton réutilisé, e-mail de notification non envoyé |
| 50 | error | Réponse 5xx, base indisponible, e-mail d'inscription non envoyé |

Derrière un reverse proxy, `req.ip` n'est la vraie adresse du client que si l'API est lancée avec `TRUST_PROXY=1`.

## Événements à surveiller et alertes proposées

Six événements méritent une alerte : trois signalent une attaque possible, trois une panne qui empêche les jeunes d'utiliser l'application. Les seuils sont des propositions de départ, à ajuster par les Ops une fois le trafic réel observé.

| # | Événement | Ce qui le signale dans les journaux | Seuil proposé | Type |
| --- | --- | --- | --- | --- |
| 1 | Force brute sur la connexion | `res.statusCode` 401 sur `req.url` = `/api/auth/login` | Plus de 20 en 5 min | Sécurité |
| 2 | Limites de débit atteintes | `res.statusCode` 429 | Plus de 10 en 5 min | Sécurité |
| 3 | Vol de session probable | `msg` = « Jeton de rafraîchissement réutilisé : famille révoquée » | Dès 1 | Sécurité |
| 4 | Erreurs serveur | `level` 50 ou plus | Plus de 5 en 5 min | Disponibilité |
| 5 | Base de données injoignable | `msg` = « Base de données indisponible » ou « Erreur du pool PostgreSQL » | Dès 1 | Disponibilité |
| 6 | Inscriptions bloquées (e-mail en panne) | `msg` = « Email d'inscription non envoyé » ou « Code non renvoyé » | Dès 1 en 15 min | Disponibilité |

Les requêtes Loki correspondantes, numérotées comme le tableau :

```
1  sum(count_over_time({service="emploigo-api"} | json | req_url="/api/auth/login" and res_statusCode=401 [5m])) > 20
2  sum(count_over_time({service="emploigo-api"} | json | res_statusCode=429 [5m])) > 10
3  sum(count_over_time({service="emploigo-api"} |= "famille révoquée" [5m])) > 0
4  sum(count_over_time({service="emploigo-api"} | json | level >= 50 [5m])) > 5
5  sum(count_over_time({service="emploigo-api"} |~ "Base de données indisponible|Erreur du pool PostgreSQL" [5m])) > 0
6  sum(count_over_time({service="emploigo-api"} |~ "Email d'inscription non envoyé|Code non renvoyé" [15m])) > 0
```

Le sélecteur `{service="emploigo-api"}` suppose que la collecte crée une étiquette `service`. Il est à remplacer par l'étiquette réellement utilisée, par exemple le nom du conteneur. L'analyseur `| json` transforme les champs imbriqués en `req_url` et `res_statusCode`.

Pour la disponibilité générale, la route `GET /api/ping` répond `{"status":"ok"}` quand l'API et la base fonctionnent, et 503 sinon. Le `HEALTHCHECK` du `Dockerfile` l'utilise déjà.

## Données personnelles dans les journaux

Les journaux ne contiennent ni mot de passe, ni jeton, ni position des jeunes, sauf dans un cas : le mode de développement `MAIL_MODE=log`, qui ne doit jamais être collecté.

**Ce qui est exclu ou masqué :**

- Pour une requête, seuls l'identifiant, la méthode, le chemin et l'adresse IP sont journalisés : jamais le corps, ni les en-têtes.
- Les champs `password`, `confirmation`, `currentPassword`, `refreshToken`, `token` et `code` sont remplacés par `[masqué]`, ainsi que les en-têtes `Authorization`, `Cookie`, `Search-Area` (position) et `Place-Query`.
- La position d'un jeune n'est jamais dans une URL : elle passe par l'en-tête `Search-Area`, qui n'est pas journalisé.

**Point de vigilance : `MAIL_MODE=log`.** Dans ce mode, l'API écrit le texte complet des e-mails dans les journaux, codes d'inscription compris (message « Email (mode log, développement uniquement) »). L'API refuse ce mode en production. Les instances de développement ne doivent donc pas être collectées, ou ce message doit être filtré à la collecte.

**Adresses IP et durée de conservation.** L'adresse IP du client (`req.ip`) est une donnée personnelle : l'accès aux journaux doit être réservé à la zone SOC. Pour la journalisation « standard », la CNIL recommande une conservation de six mois à un an ([recommandation n° 2021-122 du 14 octobre 2021](https://www.cnil.fr/fr/node/9999)). Une durée plus longue doit être justifiée et documentée.

## Questions à trancher avec les Ops

- [ ] Quel outil collecte les journaux des conteneurs (syslog-ng, Promtail, Grafana Alloy), et avec quelles étiquettes Loki ?
- [ ] Les seuils proposés pour les 6 alertes conviennent-ils ?
- [ ] Vers quel canal partent les alertes (Teams, e-mail), et qui les reçoit côté développement ?
- [ ] Quelle durée de conservation retenir, entre six mois et un an ?
- [ ] Les instances de développement sont-elles exclues de la collecte, ou le message des e-mails en mode `log` est-il filtré ?
- [ ] Un reverse proxy est-il placé devant l'API ? Si oui, `TRUST_PROXY=1` est nécessaire pour journaliser la vraie adresse du client.

## Sources

- Code de l'API : `src/logger.js`, `src/app.js`, `compose.yml`, `Dockerfile`
- [CNIL, « La CNIL publie une recommandation relative aux mesures de journalisation », 18 novembre 2021](https://www.cnil.fr/fr/node/9999)
