-- =========================================================
-- EduManage : renommage candidatures -> inscriptions
-- À exécuter UNE FOIS sur une base où la table "candidatures" existe encore.
-- =========================================================
USE edumanage;

RENAME TABLE
    candidatures           TO inscriptions,
    paiements_candidatures TO paiements_inscriptions;
