-- Exercice 3 : modèle en flocon du Data Warehouse des courses Yellow Taxi (NYC TLC).
-- Les valeurs autorisées reprennent le "Data Dictionary – Yellow Taxi Trip Records".
-- Le script peut être rejoué : les tables déjà présentes sont conservées.
-- Qui remplit quoi : insertion.sql remplit les dimensions de référence (vendeur, tarif,
-- paiement, arrondissement, zone de service, zone). Le job Spark de l'exercice 2 remplit
-- dim_date (dates des courses chargées) puis fait_course. Aucune table n'est remplie par les deux.

-- Dimensions simples, une par code du dictionnaire de données (remplies par insertion.sql)
CREATE TABLE IF NOT EXISTS dim_vendeur (
    vendor_id SMALLINT PRIMARY KEY,
    nom       VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS dim_code_tarif (
    rate_code_id SMALLINT PRIMARY KEY,
    libelle      VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS dim_type_paiement (
    payment_type_id SMALLINT PRIMARY KEY,
    libelle         VARCHAR(50) NOT NULL UNIQUE
);

-- Branches du flocon : une zone appartient à un arrondissement et à une zone de service
-- (les trois tables sont remplies par insertion.sql, depuis taxi_zone_lookup.csv)
CREATE TABLE IF NOT EXISTS dim_arrondissement (
    arrondissement_id SMALLINT PRIMARY KEY,
    nom               VARCHAR(30) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS dim_zone_service (
    zone_service_id SMALLINT PRIMARY KEY,
    nom             VARCHAR(30) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS dim_zone (
    location_id       SMALLINT PRIMARY KEY CHECK (location_id BETWEEN 1 AND 265),
    nom               VARCHAR(100) NOT NULL,
    arrondissement_id SMALLINT NOT NULL REFERENCES dim_arrondissement,
    zone_service_id   SMALLINT NOT NULL REFERENCES dim_zone_service
);

-- Dimension temps : remplie par le job Spark (exercice 2), une ligne par jour où une course a lieu
CREATE TABLE IF NOT EXISTS dim_date (
    date_id       INTEGER PRIMARY KEY, -- AAAAMMJJ
    date_complete DATE NOT NULL UNIQUE,
    annee         SMALLINT NOT NULL,
    trimestre     SMALLINT NOT NULL CHECK (trimestre BETWEEN 1 AND 4),
    mois          SMALLINT NOT NULL CHECK (mois BETWEEN 1 AND 12),
    jour          SMALLINT NOT NULL CHECK (jour BETWEEN 1 AND 31),
    jour_semaine  SMALLINT NOT NULL CHECK (jour_semaine BETWEEN 1 AND 7), -- 1 = lundi
    est_weekend   BOOLEAN NOT NULL
);
