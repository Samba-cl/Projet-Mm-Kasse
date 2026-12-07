-- =========================================================
-- Table « inscription » : suivi du dossier d'inscription d'un candidat.
--
-- Les données du candidat restent dans « apprenants » (statut_inscription, …).
-- Cette table est tenue à jour AUTOMATIQUEMENT par des triggers sur « apprenants » :
--   candidature      -> ligne créée (statut EN_ATTENTE, date_candidature)
--   validation/rejet -> date_decision, traite_par, motif_rejet, montant_a_payer
--   paiement         -> statut PAYEE
--   transmission     -> transmis_admin_le, transmis_par (le comptable)
--   création compte  -> finalise_le (statut INSCRITE)
--
-- À exécuter avec le client MySQL / phpMyAdmin (gestion du DELIMITER).
-- =========================================================

CREATE TABLE IF NOT EXISTS inscription (
    id_inscription INT AUTO_INCREMENT PRIMARY KEY,
    id_apprenant INT NOT NULL UNIQUE,
    statut ENUM('EN_ATTENTE','VALIDEE','REJETEE','PAYEE','TRANSMISE','INSCRITE') NOT NULL DEFAULT 'EN_ATTENTE',
    montant_a_payer DECIMAL(12,2) NOT NULL DEFAULT 0,
    date_candidature DATETIME NULL,
    date_decision DATETIME NULL,
    motif_rejet TEXT NULL,
    traite_par INT NULL,
    transmis_admin_le DATETIME NULL,
    transmis_par INT NULL,
    finalise_le DATETIME NULL,
    CONSTRAINT fk_inscription_apprenant FOREIGN KEY (id_apprenant) REFERENCES apprenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_inscription_traite_par FOREIGN KEY (traite_par) REFERENCES utilisateurs(id) ON DELETE SET NULL,
    CONSTRAINT fk_inscription_transmis_par FOREIGN KEY (transmis_par) REFERENCES utilisateurs(id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- Reprise des candidatures existantes.
-- Pour un dossier déjà transmis ou inscrit, apprenants.date_decision / traite_par
-- correspondent à la transmission (le comptable) : on les range dans transmis_admin_le / transmis_par.
INSERT IGNORE INTO inscription
    (id_apprenant, statut, montant_a_payer, date_candidature, date_decision, motif_rejet,
     traite_par, transmis_admin_le, transmis_par)
SELECT a.id, a.statut_inscription, COALESCE(a.montant_a_payer, 0), a.date_candidature,
       CASE WHEN a.statut_inscription IN ('TRANSMISE','INSCRITE') THEN NULL ELSE a.date_decision END,
       a.motif_rejet,
       CASE WHEN a.statut_inscription IN ('TRANSMISE','INSCRITE') THEN NULL ELSE a.traite_par END,
       CASE WHEN a.statut_inscription IN ('TRANSMISE','INSCRITE') THEN a.date_decision END,
       CASE WHEN a.statut_inscription IN ('TRANSMISE','INSCRITE') THEN a.traite_par END
FROM apprenants a
WHERE a.statut_inscription IS NOT NULL;

DROP TRIGGER IF EXISTS trg_inscription_creation;
DROP TRIGGER IF EXISTS trg_inscription_suivi;

DELIMITER $$

-- Nouvelle candidature : création du dossier d'inscription.
CREATE TRIGGER trg_inscription_creation
AFTER INSERT ON apprenants
FOR EACH ROW
BEGIN
    IF NEW.statut_inscription IS NOT NULL THEN
        INSERT IGNORE INTO inscription (id_apprenant, statut, montant_a_payer, date_candidature)
        VALUES (NEW.id, NEW.statut_inscription, COALESCE(NEW.montant_a_payer, 0),
                COALESCE(NEW.date_candidature, NOW()));
    END IF;
END$$

-- Évolution du dossier : chaque changement de statut est reporté dans « inscription ».
CREATE TRIGGER trg_inscription_suivi
AFTER UPDATE ON apprenants
FOR EACH ROW
BEGIN
    IF NEW.statut_inscription IS NOT NULL THEN
        -- Dossier absent (ancienne donnée) : on le crée.
        INSERT IGNORE INTO inscription (id_apprenant, statut, montant_a_payer, date_candidature)
        VALUES (NEW.id, NEW.statut_inscription, COALESCE(NEW.montant_a_payer, 0), NEW.date_candidature);

        UPDATE inscription
        SET statut = NEW.statut_inscription,
            montant_a_payer = COALESCE(NEW.montant_a_payer, 0)
        WHERE id_apprenant = NEW.id;

        IF NOT (OLD.statut_inscription <=> NEW.statut_inscription) THEN
            IF NEW.statut_inscription IN ('VALIDEE', 'REJETEE') THEN
                UPDATE inscription
                SET date_decision = COALESCE(NEW.date_decision, NOW()),
                    traite_par = NEW.traite_par,
                    motif_rejet = NEW.motif_rejet
                WHERE id_apprenant = NEW.id;
            ELSEIF NEW.statut_inscription = 'TRANSMISE' THEN
                UPDATE inscription
                SET transmis_admin_le = COALESCE(NEW.date_decision, NOW()),
                    transmis_par = NEW.traite_par
                WHERE id_apprenant = NEW.id;
            ELSEIF NEW.statut_inscription = 'INSCRITE' THEN
                UPDATE inscription
                SET finalise_le = NOW()
                WHERE id_apprenant = NEW.id;
            END IF;
        END IF;
    END IF;
END$$

DELIMITER ;
