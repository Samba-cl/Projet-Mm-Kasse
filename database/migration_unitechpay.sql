-- EduManager : attribution du fournisseur aux obligations et transactions.
-- À exécuter une seule fois sur une base existante avant de lancer la nouvelle intégration.
-- Les anciens enregistrements restent attribués à PayTech.

ALTER TABLE paiements
    ADD COLUMN provider VARCHAR(30) NULL AFTER type_paiement;

UPDATE paiements
SET provider = 'PAYTECH'
WHERE type_paiement IN ('OBLIGATION', 'TRANSACTION')
   OR (type_paiement = 'INSCRIPTION' AND UPPER(COALESCE(mode_paiement, '')) = 'PAYTECH');

CREATE INDEX idx_paiements_provider_type_status
    ON paiements (provider, type_paiement, statut);
