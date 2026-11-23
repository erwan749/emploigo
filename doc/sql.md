# Conventions du projet EmploiGo (PostgreSQL 17.12)

Ce document définit **comment créer, modifier et gérer la base de données PostgreSQL** du projet EmploiGo.

Objectifs :
- Uniformiser les scripts SQL.
- Définir des conventions de nommage.
- Garantir l'intégrité des données.
- Utiliser correctement les transactions.
- Adopter les bonnes pratiques PostgreSQL.

Version cible : **PostgreSQL 17.12**

Les scripts SQL du projet sont stockés dans le dossier `database`.

---

## 1. Créer une table avec une transaction

Toute création ou modification de structure doit être effectuée dans une transaction.

Cela permet de valider l'ensemble des opérations ou de les annuler en cas d'erreur.

### 1.1 Structure d'une transaction

Une transaction utilise trois commandes principales :

| Commande | Rôle |
|---|---|
| `BEGIN` | Démarre une transaction |
| `COMMIT` | Valide les modifications |
| `ROLLBACK` | Annule les modifications |

Structure standard :

```sql
BEGIN;

-- Instructions SQL

COMMIT;
```

En cas de problème :

```sql
ROLLBACK;
```

### 1.2 Exemple : créer une table users

```sql
BEGIN;

CREATE TABLE users (
    id BIGINT GENERATED ALWAYS AS IDENTITY,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL,
    password_hash TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uq_users_email UNIQUE (email)
);

COMMIT;
```

**Fonctionnement :**

1. `BEGIN` démarre la transaction.
2. `CREATE TABLE` crée la table et ses contraintes.
3. `COMMIT` valide la création.

Si une erreur survient avant le `COMMIT`, utiliser `ROLLBACK` pour annuler la transaction.

### 1.3 Exemple avec plusieurs créations

Il est possible de créer plusieurs tables dans une même transaction.

```sql
BEGIN;

CREATE TABLE companies (
    id BIGINT GENERATED ALWAYS AS IDENTITY,
    name VARCHAR(150) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_companies PRIMARY KEY (id),
    CONSTRAINT uq_companies_name UNIQUE (name)
);

CREATE TABLE offers (
    id BIGINT GENERATED ALWAYS AS IDENTITY,
    company_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT,

    CONSTRAINT pk_offers PRIMARY KEY (id),

    CONSTRAINT fk_offers_companies
        FOREIGN KEY (company_id)
        REFERENCES companies(id)
        ON DELETE RESTRICT
);

COMMIT;
```

Les deux tables sont créées ensemble. Si la création de la deuxième échoue, la transaction peut être annulée : la première création sera également annulée.

### 1.4 Tester avant de valider

Pour vérifier une création sans conserver définitivement les modifications :

```sql
BEGIN;

CREATE TABLE test_table (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(100) NOT NULL
);

-- Vérifier la structure
\d test_table

-- Annuler la création
ROLLBACK;
```

La table n'existera plus après le `ROLLBACK`.

### 1.5 Bonnes pratiques

- Toujours commencer par `BEGIN`.
- Toujours terminer par `COMMIT` ou `ROLLBACK`.
- Regrouper les opérations qui doivent être validées ensemble.
- Nommer explicitement les contraintes.
- Vérifier les relations entre les tables avant validation.
- Ne pas laisser une transaction ouverte inutilement.
- Tester les scripts sur une base de développement avant de les exécuter en production.

**Important :** PostgreSQL permet de transactionnaliser la plupart des commandes de création et de modification de structure (`CREATE TABLE`, `ALTER TABLE`, `CREATE INDEX`, etc.). Certaines commandes, comme `CREATE DATABASE`, ne peuvent pas être exécutées dans un bloc de transaction.

---

## 2. Conventions de nommage

### Tables

- Minuscules uniquement.
- Format `snake_case`.
- Noms au pluriel.
- Pas d'accents ni d'espaces.

Exemples :

```sql
users
companies
offers
applications
```

### Colonnes

- Minuscules uniquement.
- Format `snake_case`.
- Noms explicites.

Exemples :

```sql
first_name
last_name
email
created_at
updated_at
company_id
```

### Contraintes

| Type | Convention | Exemple |
|---|---|---|
| Clé primaire | `pk_<table>` | `pk_users` |
| Clé étrangère | `fk_<table>_<reference>` | `fk_offers_companies` |
| Unicité | `uq_<table>_<colonne>` | `uq_users_email` |
| Vérification | `ck_<table>_<regle>` | `ck_offers_salary` |

### Index

Format :

```text
idx_<table>_<colonnes>
```

Exemple :

```sql
idx_offers_company_id
```

---

## 3. Types de données courants

| Type | Utilisation |
|---|---|
| `BIGINT` | Nombre entier de grande taille |
| `INTEGER` | Nombre entier |
| `VARCHAR(n)` | Texte avec longueur maximale |
| `TEXT` | Texte libre |
| `BOOLEAN` | Vrai ou faux |
| `DATE` | Date sans heure |
| `TIMESTAMPTZ` | Date et heure avec fuseau |
| `NUMERIC(p,s)` | Nombre décimal précis |
| `UUID` | Identifiant universel |
| `JSONB` | Données JSON |

Bonnes pratiques :

- Utiliser `BIGINT GENERATED ALWAYS AS IDENTITY` pour les identifiants numériques.
- Utiliser `NOT NULL` pour les champs obligatoires.
- Utiliser `NUMERIC` pour les montants.
- Utiliser `TIMESTAMPTZ` pour les dates représentant un instant.
- Utiliser `JSONB` uniquement lorsque les données ont réellement besoin d'une structure flexible.

---

## 4. Règle générale

Toute évolution de la base de données doit être :
1. Écrite dans un script SQL.
2. Testée sur une base de développement.
3. Exécutée dans une transaction lorsque la commande le permet.
4. Vérifiée avant validation.
5. Conservée dans le dossier `database` du projet.