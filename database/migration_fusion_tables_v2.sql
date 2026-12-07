-- =========================================================
-- Fusion des tables ajoutées : retour aux 13 tables de départ + « inscription ».
--
--   justificatifs_absence -> colonnes justif_* de « presences »
--   releves_signes        -> colonnes releve_* de « apprenants »
--   supports_cours        -> colonnes support_* de « seances » (un support par séance)
--   parametres            -> fichier coordonnees.properties (exporté AVANT par l'application)
--   users                 -> supprimée (ancienne table vide, inutilisée)
--
-- À exécuter UNE FOIS, avec le client MySQL / phpMyAdmin.
-- =========================================================

-- 1. PRÉSENCES <- justificatifs d'absence
ALTER TABLE presences
    ADD COLUMN IF NOT EXISTS justif_motif TEXT NULL,
    ADD COLUMN IF NOT EXISTS justif_nom_fichier VARCHAR(255) NULL,
    ADD COLUMN IF NOT EXISTS justif_chemin VARCHAR(255) NULL,
    ADD COLUMN IF NOT EXISTS justif_statut ENUM('EN_ATTENTE','ACCEPTEE','REFUSEE') NULL,
    ADD COLUMN IF NOT EXISTS justif_date_envoi DATETIME NULL,
    ADD COLUMN IF NOT EXISTS justif_traite_par INT NULL,
    ADD COLUMN IF NOT EXISTS justif_date_traitement DATETIME NULL;

UPDATE presences p
JOIN justificatifs_absence j ON j.presence_id = p.id
SET p.justif_motif = j.motif, p.justif_nom_fichier = j.nom_fichier, p.justif_chemin = j.chemin,
    p.justif_statut = j.statut, p.justif_date_envoi = j.date_envoi,
    p.justif_traite_par = j.traite_par, p.justif_date_traitement = j.date_traitement;

DROP TABLE IF EXISTS justificatifs_absence;

-- 2. APPRENANTS <- signature des relevés de notes
ALTER TABLE apprenants
    ADD COLUMN IF NOT EXISTS releve_signataire VARCHAR(150) NULL,
    ADD COLUMN IF NOT EXISTS releve_signe_par INT NULL,
    ADD COLUMN IF NOT EXISTS releve_signe_le DATETIME NULL;

UPDATE apprenants a
JOIN releves_signes r ON r.student_id = a.id
SET a.releve_signataire = r.signataire, a.releve_signe_par = r.signe_par, a.releve_signe_le = r.date_signature;

DROP TABLE IF EXISTS releves_signes;

-- 3. SÉANCES <- supports de cours (un support par séance)
ALTER TABLE seances
    ADD COLUMN IF NOT EXISTS support_titre VARCHAR(150) NULL,
    ADD COLUMN IF NOT EXISTS support_description TEXT NULL,
    ADD COLUMN IF NOT EXISTS support_nom_fichier VARCHAR(255) NULL,
    ADD COLUMN IF NOT EXISTS support_chemin VARCHAR(255) NULL,
    ADD COLUMN IF NOT EXISTS support_taille BIGINT NULL,
    ADD COLUMN IF NOT EXISTS support_date_depot DATETIME NULL;

-- Chaque support existant est rattaché à la séance de sa cohorte (et de son formateur)
-- dont la date est la plus proche de la date de dépôt.
UPDATE seances s
JOIN supports_cours sc ON sc.id = (
    SELECT sc2.id FROM supports_cours sc2
    WHERE sc2.cohort_id = s.cohort_id
      AND s.id = (SELECT s2.id FROM seances s2
                  WHERE s2.cohort_id = sc2.cohort_id
                    AND (s2.formateur_id = sc2.formateur_id OR s2.formateur_id IS NULL)
                  ORDER BY ABS(DATEDIFF(s2.date_session, sc2.date_depot)), s2.id
                  LIMIT 1)
    ORDER BY sc2.date_depot DESC
    LIMIT 1)
SET s.support_titre = sc.titre, s.support_description = sc.description,
    s.support_nom_fichier = sc.nom_fichier, s.support_chemin = sc.chemin,
    s.support_taille = sc.taille, s.support_date_depot = sc.date_depot;

DROP TABLE IF EXISTS supports_cours;

-- 4. PARAMÈTRES : les coordonnées du centre sont désormais dans le fichier
--    <dossier des documents>/../coordonnees.properties (géré par « Coordonnées du centre »).
DROP TABLE IF EXISTS parametres;

-- 5. Ancienne table vide, non utilisée par l'application
DROP TABLE IF EXISTS users;
