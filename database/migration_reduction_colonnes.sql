-- =========================================================
-- EduManage : réduction des colonnes de « seances » et « presences »
--
--   seances   : support_nom_fichier, support_taille         (15 -> 13 colonnes)
--   presences : justif_nom_fichier, justif_date_envoi       (14 -> 12 colonnes)
--
-- Le nom d'origine d'un fichier se retrouve à partir de support_chemin /
-- justif_chemin (« <UUID>_<nom> ») et la taille se lit sur le fichier.
-- La date d'envoi d'une justification n'était pas affichée.
-- La trace du traitement (justif_traite_par, justif_date_traitement) est conservée.
--
-- À exécuter UNE FOIS, après les autres migrations.
-- (Inutile pour une base neuve créée avec schema.sql / schema_complet.sql.)
-- =========================================================
USE edumanage;

ALTER TABLE seances
    DROP COLUMN support_nom_fichier,
    DROP COLUMN support_taille;

ALTER TABLE presences
    DROP COLUMN justif_nom_fichier,
    DROP COLUMN justif_date_envoi;
