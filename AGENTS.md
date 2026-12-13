## Modes de travail

Deux modes. Le mode guidé est le mode par défaut. L'étudiant dit « fais le ticket #N » pour passer en mode complet, pour un ticket seulement.

**Guidé** : le but est que l'étudiant comprenne et garde la main.
- L'étudiant fait, l'agent conseille et guide quand on le lui demande.
- Issues petites : une étape vérifiable chacune.
- Code écrit une fonction à la fois. On explique en quelques lignes, on attend son accord, on passe à la suivante.

**Complet** (« fais le ticket #N ») : l'agent fait tout le ticket, de bout en bout.
- Lire le ticket, écrire le code, le lancer, vérifier, cocher les cases, commenter le ticket, ouvrir la PR.
- À la fin, il dit ce qui est fait, où, et ce que l'étudiant doit relire. La fusion de la PR reste à l'étudiant, sauf demande.
- Les règles du projet restent valables : « fait » veut dire lancé et vu qui marche.

## Environnement

Projet noté : pipeline taxis jaunes NYC. Sujet : `Projet-BD.pdf`. Rendu le 2026-12-21 à 6h00.

Outils à avoir : Docker Desktop, Java 17 ou 21, sbt, `gh`, `uv` (Python seulement pour les exos 4 et 5).

Windows : Docker Desktop a besoin de WSL 2. Dans un PowerShell administrateur : `wsl --install --no-distribution`, puis redémarrer et ouvrir Docker Desktop. Installer avec `winget install Docker.DockerDesktop` et `winget install sbt.sbt`.

Démarrer :
1. `docker compose up -d` lance RustFS (S3 sur `localhost:9000`, console sur `localhost:9001`, identifiants `rustfsadmin` / `rustfsadmin`), Spark (master `localhost:8080`) et Postgres (Data Warehouse, `localhost:5432`, base `nyc_dw`, `postgres` / `postgres`). Tester sans `psql` : `docker compose exec postgres psql -U postgres -d nyc_dw -c "SELECT 1"`. Port 5432 déjà pris (Postgres local) : changer le premier chiffre dans `docker-compose.yml` (`"127.0.0.1:5433:5432"`). Spark joint la base par `postgres:5432`. `docker compose down -v` efface la base et le bucket. `POSTGRES_*` ne compte qu'au premier démarrage du volume.
2. Créer le bucket `nyc-raw` dans la console RustFS avant le premier envoi. `nyc_raw` (le nom du sujet) est refusé : HTTP 400 `InvalidBucketName`. Même nom dans `Main.scala`.
3. Lancer un exo : `cd exo1_data_retrieval && sbt run`. Option `--direct` : du site NYC vers RustFS sans passer par le disque. Testé le 2026-12-13 avec Java 21.

Où est quoi (chemins depuis la racine du repo) :

| Dossier ou fichier | Contenu | État |
|---|---|---|
| `docker-compose.yml` | RustFS, Postgres, Spark (master et 2 workers) | fait |
| `spark-defaults.conf` | Réglages S3A de Spark pour RustFS (`http://rustfs:9000`, pour les conteneurs) | fait |
| `exo1_data_retrieval/` | Exo 1. Projet sbt. Lancer ici : `cd exo1_data_retrieval` puis `sbt run` | code écrit par Vivien, lancé le 2026-12-13 : marche |
| `exo1_data_retrieval/src/main/scala/Main.scala` | Télécharge le parquet NYC dans `data/raw/`, l'envoie dans le bucket `nyc-raw`, le relit avec Spark. Option `--direct` : sans passer par le disque | Q1, Q2, `--direct` et relecture vérifiés, #20 à #23 à fermer |
| `exo2_data_ingestion/` | Exo 2. Projet sbt. Un job Spark à deux branches : `Contrat.scala` (règles 2.4 à 2.8 du contrat TLC), `Main.scala` (session, lecture du brut, branche 1 : parquet conforme dans `nyc-clean`), `Entrepot.scala` (branche 2 : `dim_date` puis `fait_course`), `Config.scala` (lit `src/main/resources/application.properties`, remplaçable par variables d'environnement). Tests dans `src/test/scala/MainSpec.scala` | fait, à relire |
| `docs/contrat-donnees.md` | Exo 2. Contrat de données : type, null, valeurs autorisées et règle de chaque colonne | fait, à relire |
| `exo3_sql_olap/` | Exo 3. `creation.sql` (flocon : 1 table de faits, 7 dimensions) et `insertion.sql` (données de référence, sauf `dim_date` et `fait_course` remplies par l'exo 2). Joués par Postgres quand sa base est vide, sinon voir `docs/avancement.md` | fait, à relire |
| `docs/modele.md` | Exo 3. Grain, mesures, dimensions et niveaux, schéma, choix du flocon | fait, à relire |
| `exo4_dashboard/` | Exo 4. Projet `uv` si Python | vide |
| `exo5_ml_prediction_service/` | Exo 5. Projet `uv` si Python | vide |
| `data/raw/` | Parquet téléchargé. Créé par l'exo 1, ignoré par git | absent tant que l'exo 1 n'a pas tourné |
| `docs/avancement.md` | Où on en est, tickets par exercice, comment reprendre | à mettre à jour à chaque ticket |
| `docs/agents/` | Règles pour les issues, les labels et le vocabulaire | fait |

Lancer les commandes `docker compose` depuis la racine du repo, et `sbt` depuis le dossier de l'exo. Sous Windows, utiliser PowerShell : `sbt` n'est pas trouvé dans Git Bash.

Règles du projet :
- Scala 2.13 et Spark 4.2.0. Les `javaOptions` `--add-opens` du `build.sbt` sont nécessaires avec Java 17 et 21. Ne pas les retirer.
- Python : projet `uv` obligatoire. Notebooks : Marimo, pas Jupyter.
- `data/` est ignoré par git. Les parquets ne se commitent pas.
- Une issue = une branche = une PR vers `main`. Le travail se suit dans les issues GitHub (#14 à #18 par exo, #1 à #13 par étape, blocages visibles).
- Un `[x]` ou « fait » veut dire : lancé et vu qui marche, pas seulement écrit.
- Tout doit marcher sur n'importe quel poste du groupe : pas de chemin local, pas d'outil hors de la liste « Outils à avoir ». Chaque issue laisse commandes de test et suite à jour pour qu'un autre membre reprenne.

## Agent skills

### Issue tracker

Les issues vivent dans GitHub Issues (CLI `gh`). Elles s'écrivent courtes et à plat. Voir `docs/agents/issue-tracker.md`.

### Triage labels

Quatre labels neutres : `needs-triage`, `needs-info`, `ready`, `wontfix`. Voir `docs/agents/triage-labels.md`.

### Domain docs

Single-context : un `GLOSSARY.md` et `docs/adr/` à la racine. Voir `docs/agents/domain.md`.
