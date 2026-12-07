-- =========================================================
-- EduManage : capacité d'accueil des formations
-- Nombre maximum de candidats acceptés (VALIDEE, PAYEE, TRANSMISE, INSCRITE)
-- par formation. NULL = capacité illimitée.
-- Quand la capacité est atteinte, le gestionnaire ne peut plus valider
-- de candidature pour cette formation : il la rejette avec le motif
-- « capacité atteinte ».
-- À exécuter UNE FOIS.
-- =========================================================
USE edumanage;

ALTER TABLE formations
    ADD COLUMN capacite INT NULL AFTER prix,
    ADD CONSTRAINT chk_formation_capacite CHECK (capacite IS NULL OR capacite > 0);
