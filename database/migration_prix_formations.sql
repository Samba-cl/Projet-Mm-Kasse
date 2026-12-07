-- =========================================================
-- EduManage : prix des formations
-- Fixé par le gestionnaire des inscriptions et pédagogie à la création
-- de la formation ; repris comme montant à payer quand une candidature
-- est validée.
-- Les formations existantes ont un prix de 0 : le gestionnaire doit le
-- renseigner (écran Formations > Modifier) avant de valider des candidatures.
-- À exécuter UNE FOIS.
-- =========================================================
USE edumanage;

ALTER TABLE formations
    ADD COLUMN prix DECIMAL(12,2) NOT NULL DEFAULT 0 AFTER duree_heures,
    ADD CONSTRAINT chk_formation_prix CHECK (prix >= 0);
