-- Exercice 3 : modèle en flocon du Data Warehouse des courses Yellow Taxi (NYC TLC).
-- Les valeurs autorisées reprennent le "Data Dictionary – Yellow Taxi Trip Records".
-- Le script peut être rejoué : les tables déjà présentes sont conservées.

-- Dimensions simples, une par code du dictionnaire de données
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
