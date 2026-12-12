# AGENTS.md

## Stockage RustFS
- Bucket : `nyc-raw` (le sujet écrit `nyc_raw`).
- Raison : RustFS refuse `nyc_raw` (`PUT /nyc_raw` → HTTP 400 `InvalidBucketName`) et accepte `nyc-raw` (HTTP 200).
- Le même nom est utilisé dans `exo1_data_retrieval/src/main/scala/Main.scala` (`s3a://nyc-raw/`).
- Endpoint `http://localhost:9000`, identifiants `rustfsadmin` / `rustfsadmin` (console : `http://localhost:9001`).
