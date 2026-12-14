# Modèle du Data Warehouse (exercice 3)

## Grain

Une ligne de `fait_course` est une course de taxi jaune conforme au contrat de données (exercice 2).

## Colonnes du dictionnaire TLC : mesures et clés

Source : *Data Dictionary – Yellow Taxi Trip Records* de la NYC TLC, colonnes du fichier parquet.

| Colonne TLC | Rôle | Dans `fait_course` |
|---|---|---|
| `VendorID` | clé | `vendor_id` → `dim_vendeur` |
| `tpep_pickup_datetime` | clé et attribut | `date_id` → `dim_date`, et `pickup_datetime` (heure exacte) |
| `tpep_dropoff_datetime` | attribut | `dropoff_datetime` |
| `passenger_count` | mesure | `passenger_count` |
| `trip_distance` | mesure | `trip_distance` (miles) |
| `RatecodeID` | clé | `rate_code_id` → `dim_code_tarif` |
| `store_and_fwd_flag` | attribut | `store_and_fwd` (booléen, gardé dans le fait : 2 valeurs, pas de dimension) |
| `PULocationID` | clé | `pu_location_id` → `dim_zone` (zone de départ) |
| `DOLocationID` | clé | `do_location_id` → `dim_zone` (zone d'arrivée) |
| `payment_type` | clé | `payment_type_id` → `dim_type_paiement` |
| `fare_amount` | mesure | `fare_amount` ($) |
| `extra` | mesure | `extra` ($) |
| `mta_tax` | mesure | `mta_tax` ($) |
| `tip_amount` | mesure | `tip_amount` ($) |
| `tolls_amount` | mesure | `tolls_amount` ($) |
| `improvement_surcharge` | mesure | `improvement_surcharge` ($) |
| `total_amount` | mesure | `total_amount` ($) |
| `congestion_surcharge` | mesure | `congestion_surcharge` ($) |
| `Airport_fee` | mesure | `airport_fee` ($) |
| `cbd_congestion_fee` (depuis 2025) | mesure | `cbd_congestion_fee` ($, 0 avant 2025) |
| (calculée) | mesure | `duree_minutes` : arrivée moins départ |

Mesures : les montants, la distance, le nombre de passagers et la durée. Elles s'additionnent ou se moyennent par jour, par zone, par mode de paiement…

## Dimensions et niveaux

| Dimension | Table | Clé dans le fait | Niveaux | Découpée en sous-tables |
|---|---|---|---|---|
| Temps | `dim_date` | `date_id` (AAAAMMJJ) | jour → mois → trimestre → année, plus jour de la semaine et week-end | non |
| Zone de départ et d'arrivée | `dim_zone` | `pu_location_id`, `do_location_id` | zone → arrondissement, zone → zone de service | oui : `dim_arrondissement`, `dim_zone_service` |
| Paiement | `dim_type_paiement` | `payment_type_id` | un seul niveau | non |
| Tarif | `dim_code_tarif` | `rate_code_id` | un seul niveau | non |
| Vendeur | `dim_vendeur` | `vendor_id` | un seul niveau | non |

La zone est la seule dimension découpée. Les 265 zones de `taxi_zone_lookup.csv` se rangent dans 8 arrondissements et 5 zones de service. Le temps garde ses niveaux en colonnes : ils se calculent depuis la date, et des sous-tables ajouteraient des jointures sans rien éviter de répéter.
