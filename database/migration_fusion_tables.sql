-- =========================================================
-- EduManage : fusion des tables ajoutées dans les 13 tables d'origine
--
--   inscriptions, paiements_inscriptions          -> apprenants, paiements
--   obligations_paiement, transactions_paiement   -> paiements
--   presences_formateurs, presences_comptables    -> presences
--
-- À exécuter UNE FOIS, après migration_noms_tables_francais.sql,
-- sur une base qui contient encore les 6 tables ajoutées.
-- (Inutile pour une base neuve créée avec schema_complet.sql.)
--
-- Remarque : les obligations PayTech qui ne sont rattachées à aucun
-- apprenant (student_id NULL) ne sont pas reprises.
-- =========================================================
USE edumanage;

-- ---------------------------------------------------------
-- 1. APPRENANTS <- inscriptions (candidatures)
--    Un candidat = un apprenant sans cohorte, avec un statut_inscription.
-- ---------------------------------------------------------
ALTER TABLE apprenants
    MODIFY matricule VARCHAR(50) NULL,
    MODIFY cohort_id INT NULL,
    ADD COLUMN formation_id INT NULL AFTER cohort_id,
    ADD COLUMN statut_inscription ENUM('EN_ATTENTE','VALIDEE','REJETEE','PAYEE') NULL,
    ADD COLUMN montant_a_payer DECIMAL(12,2) NOT NULL DEFAULT 0,
    ADD COLUMN date_candidature DATETIME NULL,
    ADD COLUMN date_decision DATETIME NULL,
    ADD COLUMN motif_rejet TEXT NULL,
    ADD COLUMN traite_par INT NULL,
    ADD COLUMN ancienne_inscription_id INT NULL,
    ADD KEY idx_apprenants_statut_inscription (statut_inscription),
    ADD CONSTRAINT fk_apprenants_formation FOREIGN KEY (formation_id) REFERENCES formations(id),
    ADD CONSTRAINT fk_apprenants_traite_par FOREIGN KEY (traite_par) REFERENCES utilisateurs(id) ON DELETE SET NULL;

INSERT INTO apprenants
    (nom, prenom, email, telephone, formation_id, statut_inscription,
     montant_a_payer, date_candidature, date_decision, motif_rejet, traite_par,
     ancienne_inscription_id)
SELECT nom, prenom, email, telephone, formation_id, statut,
       montant_a_payer, date_candidature, date_decision, motif_rejet, traite_par,
       id
FROM inscriptions;

-- ---------------------------------------------------------
-- 2. PAIEMENTS <- paiements_inscriptions, obligations_paiement,
--                 transactions_paiement
-- ---------------------------------------------------------
ALTER TABLE paiements
    MODIFY montant_du DECIMAL(12,2) NULL,
    MODIFY date_paiement DATETIME NULL,
    MODIFY mode_paiement VARCHAR(80) NULL,
    ADD COLUMN type_paiement ENUM('SCOLARITE','INSCRIPTION','OBLIGATION','TRANSACTION')
        NOT NULL DEFAULT 'SCOLARITE' AFTER student_id,
    ADD COLUMN parent_id INT NULL AFTER type_paiement,
    ADD COLUMN reference VARCHAR(120) NULL,
    ADD COLUMN devise VARCHAR(8) NOT NULL DEFAULT 'XOF',
    ADD COLUMN statut VARCHAR(30) NULL,
    ADD COLUMN enregistre_par INT NULL,
    ADD COLUMN date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN date_confirmation TIMESTAMP NULL DEFAULT NULL,
    ADD COLUMN ancien_id INT NULL,
    ADD UNIQUE KEY uq_paiements_reference (type_paiement, reference),
    ADD KEY idx_paiements_type (type_paiement),
    ADD CONSTRAINT fk_paiements_parent FOREIGN KEY (parent_id) REFERENCES paiements(id),
    ADD CONSTRAINT fk_paiements_enregistre_par FOREIGN KEY (enregistre_par) REFERENCES utilisateurs(id) ON DELETE SET NULL;

INSERT INTO paiements
    (student_id, type_paiement, reference, montant_paye, date_paiement,
     mode_paiement, enregistre_par, date_creation)
SELECT a.id, 'INSCRIPTION', pi.reference_paiement, pi.montant, pi.date_paiement,
       pi.mode_paiement, pi.enregistre_par, pi.date_paiement
FROM paiements_inscriptions pi
JOIN apprenants a ON a.ancienne_inscription_id = pi.candidature_id;

INSERT INTO paiements
    (student_id, type_paiement, reference, montant_du, montant_paye, devise,
     statut, date_creation, date_paiement, ancien_id)
SELECT student_id, 'OBLIGATION', inscription_reference, montant_du, 0, devise,
       statut, date_creation, date_paiement, id
FROM obligations_paiement
WHERE student_id IS NOT NULL;

INSERT INTO paiements
    (student_id, type_paiement, parent_id, reference, montant_paye, devise,
     mode_paiement, statut, date_creation, date_confirmation)
SELECT o.student_id, 'TRANSACTION', o.id, t.reference, t.montant, t.devise,
       t.moyen_paiement, t.statut, t.date_creation, t.date_confirmation
FROM transactions_paiement t
JOIN paiements o ON o.type_paiement = 'OBLIGATION' AND o.ancien_id = t.obligation_id;

-- ---------------------------------------------------------
-- 3. PRESENCES <- presences_formateurs, presences_comptables
--    Apprenant : session_id + student_id
--    Formateur : trainer_id + date_presence
--    Comptable : user_id + date_presence
-- ---------------------------------------------------------
ALTER TABLE presences
    MODIFY session_id INT NULL,
    MODIFY student_id INT NULL,
    ADD COLUMN trainer_id INT NULL AFTER student_id,
    ADD COLUMN user_id INT NULL AFTER trainer_id,
    ADD COLUMN date_presence DATE NULL AFTER user_id,
    ADD UNIQUE KEY uq_presence_formateur (trainer_id, date_presence),
    ADD UNIQUE KEY uq_presence_utilisateur (user_id, date_presence),
    ADD CONSTRAINT fk_presences_formateur FOREIGN KEY (trainer_id) REFERENCES formateurs(id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_presences_utilisateur FOREIGN KEY (user_id) REFERENCES utilisateurs(id) ON DELETE CASCADE;

INSERT INTO presences (trainer_id, date_presence, present)
SELECT trainer_id, date_presence, statut = 'Présent'
FROM presences_formateurs;

INSERT INTO presences (user_id, date_presence, present)
SELECT user_id, date_presence, present
FROM presences_comptables;

-- ---------------------------------------------------------
-- 4. NETTOYAGE
-- ---------------------------------------------------------
ALTER TABLE apprenants DROP COLUMN ancienne_inscription_id;
ALTER TABLE paiements DROP COLUMN ancien_id;

DROP TABLE transactions_paiement;
DROP TABLE obligations_paiement;
DROP TABLE paiements_inscriptions;
DROP TABLE inscriptions;
DROP TABLE presences_formateurs;
DROP TABLE presences_comptables;
