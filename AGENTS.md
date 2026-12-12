## Mode apprentissage

Le but est que l'étudiant comprenne et garde la main.
- Issues petites : une étape vérifiable chacune.
- Code écrit une fonction à la fois. On explique en quelques lignes, on attend son accord, on passe à la suivante.
- On ne délègue pas l'écriture du code à un autre agent.

## Environnement

Projet noté : pipeline taxis jaunes NYC. Sujet : `Projet-BD.pdf`. Rendu le 2026-12-21 à 6h00.

Outils à avoir : Docker Desktop, Java 17 ou 21, sbt, `gh`, `uv` (Python seulement pour les exos 4 et 5).

Windows : Docker Desktop a besoin de WSL 2. Dans un PowerShell administrateur : `wsl --install --no-distribution`, puis redémarrer et ouvrir Docker Desktop. Installer avec `winget install Docker.DockerDesktop` et `winget install sbt.sbt`.

Démarrer :
1. `docker compose up -d` lance RustFS (S3 sur `localhost:9000`, console sur `localhost:9001`, identifiants `rustfsadmin` / `rustfsadmin`), Spark (master `localhost:8080`) et Postgres (Data Warehouse, `localhost:5432`, base `nyc_dw`, `postgres` / `postgres`). Tester sans `psql` : `docker compose exec postgres psql -U postgres -d nyc_dw -c "SELECT 1"`. Port 5432 déjà pris (Postgres local) : changer le premier chiffre dans `docker-compose.yml` (`"127.0.0.1:5433:5432"`). Spark joint la base par `postgres:5432`. `docker compose down -v` efface la base et le bucket. `POSTGRES_*` ne compte qu'au premier démarrage du volume.
2. Créer le bucket `nyc-raw` dans la console RustFS avant le premier envoi. `nyc_raw` (le nom du sujet) est refusé : HTTP 400 `InvalidBucketName`. Même nom dans `Main.scala`.
3. Lancer un exo : `cd exo1_data_retrieval && sbt run`. Option `--direct` : du site NYC vers RustFS sans passer par le disque. _(Pas encore testé.)_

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
