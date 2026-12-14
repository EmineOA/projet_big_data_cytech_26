-- Exercice 3 : données de référence du "Data Dictionary – Yellow Taxi Trip Records" (NYC TLC).
-- Le script peut être rejoué sans créer de doublons.
-- dim_date et fait_course ne sont pas remplies ici : c'est le job Spark de l'exercice 2.

INSERT INTO dim_vendeur (vendor_id, nom) VALUES
    (1, 'Creative Mobile Technologies, LLC'),
    (2, 'Curb Mobility, LLC'),
    (6, 'Myle Technologies Inc'),
    (7, 'Helix')
ON CONFLICT DO NOTHING;

INSERT INTO dim_code_tarif (rate_code_id, libelle) VALUES
    (1, 'Standard rate'),
    (2, 'JFK'),
    (3, 'Newark'),
    (4, 'Nassau or Westchester'),
    (5, 'Negotiated fare'),
    (6, 'Group ride'),
    (99, 'Null/unknown')
ON CONFLICT DO NOTHING;

INSERT INTO dim_type_paiement (payment_type_id, libelle) VALUES
    (0, 'Flex Fare trip'),
    (1, 'Credit card'),
    (2, 'Cash'),
    (3, 'No charge'),
    (4, 'Dispute'),
    (5, 'Unknown'),
    (6, 'Voided trip')
ON CONFLICT DO NOTHING;
