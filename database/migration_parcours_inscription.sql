-- =========================================================
-- EduManage : statuts du parcours d'inscription
--   EN_ATTENTE -> VALIDEE -> PAYEE -> TRANSMISE -> INSCRITE
--   (ou REJETEE)
-- TRANSMISE : le comptable a transmis le candidat payé à l'administrateur.
-- INSCRITE  : l'administrateur a créé le compte et envoyé les identifiants.
-- À exécuter UNE FOIS, après migration_fusion_tables.sql.
-- =========================================================
USE edumanage;

ALTER TABLE apprenants
    MODIFY statut_inscription
        ENUM('EN_ATTENTE','VALIDEE','REJETEE','PAYEE','TRANSMISE','INSCRITE') NULL;
