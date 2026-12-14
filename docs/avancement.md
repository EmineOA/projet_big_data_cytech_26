# Avancement

Mis à jour le 2026-12-14. Rendu le 2026-12-21 à 6h00.

Où on en est : exos 2 et 3 faits. 26 tickets finis sur 49.

## Comment le travail est découpé

Chaque exercice a un ticket parent (#14 à #18). Chaque étape est un petit ticket. Le numéro dans le titre dit l'exercice : `1.3` est pour l'exo 1, `3.5` pour l'exo 3. Les numéros GitHub ne suivent pas cet ordre, il faut lire le titre.

| Exercice | Parent | Tickets | Faits |
|---|---|---|---|
| Exo 1 : collecte | #14 | #1, #19 à #23 | 2 sur 6 |
| Exo 2 : nettoyage et ingestion | #15 | #24 à #32, #42 à #46 | 14 sur 14 |
| Exo 3 : Data Warehouse | #16 | #2, #33 à #41 | 10 sur 10 |
| Exo 4 : visualisation | #17 | #47 à #54 | 0 sur 8 |
| Exo 5 : machine learning | #18 | #55 à #64 | 0 sur 10 |
| Option : Airflow ou Argo | | #65 (`needs-triage`) | 0 sur 1 |
| Rapport dans `docs/` | | #13 | 0 sur 1 |

Les tickets #3 à #12 sont fermés. Ce sont d'anciens gros tickets, remplacés par les petits.

## Ce qui est fait

- **#1 (1.2)** : le bucket est `nyc-raw`. Le sujet dit `nyc_raw`, mais RustFS le refuse (HTTP 400 `InvalidBucketName`). Il est visible dans la console `http://localhost:9001`. `Main.scala` utilise le même nom.
- **#19 (1.1)** : Docker 29.8.0, sbt et `hello-world` marchent (sbt sous PowerShell, pas Git Bash). Java installé : 23, alors que `AGENTS.md` demande 17 ou 21. À surveiller au `sbt run`.
- **#2 (3.1)** : Postgres est dans `docker-compose.yml` (base `nyc_dw`). `SELECT 1` répond.
- **#33 (3.2)** : grain, mesures et clés dans `docs/modele.md`.
- **#34 (3.3)** : dimensions et niveaux dans `docs/modele.md`. Seule la zone est découpée : arrondissement et zone de service.
- **#35 (3.4)** : schéma et choix du flocon dans `docs/modele.md`.
- **#36 (3.5)** : `creation.sql` : `dim_vendeur`, `dim_code_tarif`, `dim_type_paiement`. Postgres joue le script quand sa base est vide.
- **#37 (3.6)** : `creation.sql` : `dim_zone` avec `dim_arrondissement` et `dim_zone_service`, et `dim_date`. Zones remplies par `insertion.sql`, temps par le job Spark (2.10).
- **#38 (3.7)** : `creation.sql` : `fait_course`, une clé étrangère par dimension.
- **#39 (3.8)** : `insertion.sql` : 4 vendeurs, 7 codes tarif, 7 types de paiement.
- **#40 (3.9)** : `insertion.sql` : les 265 zones de `taxi_zone_lookup.csv`.
- **#41 (3.10)** : les deux scripts passent sur une base vide, la requête de jointure aussi. Commandes dans « Vérifier l'exo 3 ».
- **#24 (2.1)** : projet sbt de l'exo 2. `sbt run` affiche `Spark 4.2.0`, `sbt test` passe. Java 17 ou 21 : Spark ne marche pas avec Java 23 ou plus.
- **#25 (2.2)** : `Main.lireBrut` affiche le schéma et 5 lignes du parquet brut. Il faut le fichier dans `nyc-raw` (exo 1).
- **#26 (2.3)** : contrat de données dans `docs/contrat-donnees.md`.
- **#27 (2.4)** : `Contrat.verifierColonnes` : une colonne absente ou mal typée arrête le job.
- **#28 (2.5)** : règles nulls et montants, `Contrat.reglesNullsEtMontants`.
- **#29 (2.6)** : règles de dates, `Contrat.reglesDates`.
- **#30 (2.7)** : règles de codes, `Contrat.reglesCodes`.
- **#31 (2.8)** : bilan pour 2024-01 : 2 964 624 lignes lues, 2 724 055 valides, 240 569 rejetées.
- **#32 (2.9)** : branche 1 : parquet conforme dans `nyc-clean`, relu et compté (2 724 055 lignes). Le job crée le bucket s'il manque.
- **#42 (2.10)** : `Entrepot.dimDate` construit la dimension temps.
- **#43 (2.11)** : `Entrepot.versModele` construit la table de faits.
- **#44 (2.12)** : `dim_date` écrite par JDBC : 31 dates pour 2024-01.
- **#45 (2.13)** : `fait_course` chargée : 2 724 055 courses pour 2024-01, autant après un second lancement. Commandes dans « Vérifier l'exo 2 ».
- **#46 (2.14)** : adresses et identifiants dans `application.properties`, remplaçables par variables d'environnement.

## Reprendre sur un autre poste

Les commandes se lancent depuis la racine du repo, là où est `docker-compose.yml`.

1. `docker compose up -d rustfs postgres`
2. Console RustFS : `http://localhost:9001`, `rustfsadmin` / `rustfsadmin`. Le bucket `nyc-raw` doit exister. Sinon, le créer dans la console.
3. Tester Postgres : `docker compose exec postgres psql -U postgres -d nyc_dw -c "SELECT 1"` doit afficher `1`.

Si le port 5432 est déjà pris (Postgres installé en local), voir `AGENTS.md`.

`docker compose down -v` efface la base et le bucket. Il faut ensuite recréer le bucket.

## Vérifier l'exo 3

Postgres joue `exo3_sql_olap/creation.sql` puis `insertion.sql` à son premier démarrage, seulement si la base est vide. Si Postgres a déjà tourné chez vous, les tables ne sont pas créées. Il faut alors jouer les scripts à la main (ils peuvent être rejoués sans doublons) :

1. `docker compose up -d postgres`
2. `docker compose exec postgres psql -U postgres -d nyc_dw -f /docker-entrypoint-initdb.d/creation.sql`
3. `docker compose exec postgres psql -U postgres -d nyc_dw -f /docker-entrypoint-initdb.d/insertion.sql`
4. `docker compose exec postgres psql -U postgres -d nyc_dw -c "SELECT count(*) FROM dim_zone"` doit afficher `265`. `\dt` liste 8 tables. `dim_date` et `fait_course` restent vides jusqu'à l'exo 2 : c'est son job Spark qui les remplit.
5. Requête de test, faits et dimensions (elle marche même si `fait_course` est vide) : `docker compose exec postgres psql -U postgres -d nyc_dw -c "SELECT a.nom, count(f.course_id) FROM dim_zone z JOIN dim_arrondissement a USING (arrondissement_id) LEFT JOIN fait_course f ON f.pu_location_id = z.location_id GROUP BY a.nom ORDER BY a.nom"` affiche les 8 arrondissements.

Le modèle (grain, mesures, dimensions, schéma, choix du flocon) est décrit dans `docs/modele.md`.

## Vérifier l'exo 2

Il faut Java 17 ou 21 : Spark ne marche pas avec Java 23 ou plus. Le contrat de données est décrit dans `docs/contrat-donnees.md`.

1. Tests, sans Docker : `cd exo2_data_ingestion` puis `sbt test`. Attendu : `Tests: succeeded 34, failed 0`. Chaque test porte le numéro de son ticket (2.4 à 2.11).
2. Le job a besoin de RustFS, du parquet brut du mois dans `nyc-raw` (lancer l'exo 1 avant : `cd exo1_data_retrieval` puis `sbt "run 2024-01"`) et des tables de l'exo 3 (voir plus haut). Le bucket `nyc-clean` est créé par le job s'il manque.
3. `cd exo2_data_ingestion` puis `sbt "run 2024-01"`. Pour 2024-01, le job affiche dans l'ordre :
   - `Spark 4.2.0`, puis le schéma du fichier brut et ses 5 premières lignes ;
   - `Lignes lues : 2964624`, `Lignes valides : 2724055`, `Lignes rejetées : 240569 (8,1 %)`, puis les rejets par colonne ;
   - `Branche 1 OK` : `2724055` courses dans `nyc-clean`, autant que de lignes valides ;
   - `Dimension temps : 31 dates ajoutées`, puis `Branche 2 OK` : `2724055` courses dans `fait_course`.
4. Relancer la même commande : `0 dates ajoutées`, et toujours `2724055` courses. Les courses du mois sont remplacées, sans doublons.

Adresses, identifiants et buckets sont dans `exo2_data_ingestion/src/main/resources/application.properties` (valeurs du docker-compose). Une variable d'environnement de même nom les remplace, par exemple `JDBC_URL` si Postgres écoute sur un autre port.

## Prochaine étape

Exo 1 : le code a tourné le 2026-12-13 avec Java 21 (Q1, Q2, `--direct` et relecture marchent). Reste à fermer #20 à #23. Le bucket `nyc-raw` doit exister avant le premier envoi.

Ensuite : exo 4 (#47 à #54), exo 5 (#55 à #64) et le rapport (#13).

## Règles

Elles sont dans `AGENTS.md`. Les principales :

- Une issue, une branche, une PR vers `main`.
- Un `[x]` veut dire : lancé et vu qui marche.
- Tout doit marcher sur n'importe quel poste du groupe.
- À la fin d'un ticket : commenter l'issue avec ce qui est fait, les pièges et la suite.
