-- =========================================================
-- EduManager : script de création de la base (à jour)
-- 12 tables : les tables d'origine (matières regroupées en une seule table « matieres »)
-- + « inscription » (suivi des dossiers).
-- Les fonctions ajoutées sont fusionnées dans les tables existantes :
--   signature des relevés  -> apprenants.releve_*
--   justificatifs absence  -> presences.justif_*
--   supports de cours      -> seances.support_*
--   coordonnées du centre  -> fichier coordonnees.properties (pas de table)
-- À exécuter sur un serveur où la base "edumanage" n'existe pas.
-- =========================================================
CREATE DATABASE IF NOT EXISTS edumanage CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE edumanage;

-- ---------------------------------------------------------
-- COMPTES
-- ---------------------------------------------------------
CREATE TABLE utilisateurs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    nom VARCHAR(80) NULL,
    prenom VARCHAR(80) NULL,
    genre ENUM('FEMME','HOMME') NULL,
    email VARCHAR(150) NULL UNIQUE,
    telephone VARCHAR(30) NULL,
    role ENUM('ADMINISTRATEUR','GESTIONNAIRE_INSCRIPTIONS','DIRECTEUR_PEDAGOGIQUE',
              'FORMATEUR','APPRENANT','COMPTABLE') NOT NULL DEFAULT 'FORMATEUR',
    actif BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

-- ---------------------------------------------------------
-- FORMATIONS / FORMATEURS / COHORTES
-- ---------------------------------------------------------
CREATE TABLE formations (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(120) NOT NULL UNIQUE,
    description TEXT,
    duree_heures DECIMAL(8,2) NOT NULL DEFAULT 0,
    prix DECIMAL(12,2) NOT NULL DEFAULT 0,
    capacite INT NULL,
    CONSTRAINT chk_formation_duree CHECK (duree_heures >= 0),
    CONSTRAINT chk_formation_prix CHECK (prix >= 0),
    CONSTRAINT chk_formation_capacite CHECK (capacite IS NULL OR capacite > 0)
) ENGINE=InnoDB;

CREATE TABLE formateurs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(80) NOT NULL,
    prenom VARCHAR(80) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    telephone VARCHAR(30) NOT NULL,
    specialite VARCHAR(120) NULL
) ENGINE=InnoDB;

CREATE TABLE cohortes (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(100) NOT NULL UNIQUE,
    formation_id INT NOT NULL,
    trainer_id INT NOT NULL,
    date_debut DATE NOT NULL,
    date_fin DATE NOT NULL,
    FOREIGN KEY (formation_id) REFERENCES formations(id),
    FOREIGN KEY (trainer_id) REFERENCES formateurs(id),
    CONSTRAINT chk_cohort_dates CHECK (date_fin >= date_debut)
) ENGINE=InnoDB;

-- Matières : une matière appartient à une cohorte (coefficient, formateur, formation).
CREATE TABLE matieres (
    id INT AUTO_INCREMENT PRIMARY KEY,
    cohort_id INT NOT NULL,
    formation_id INT NULL,
    nom VARCHAR(100) NOT NULL,
    description TEXT,
    coefficient DECIMAL(5,2) NOT NULL DEFAULT 1,
    trainer_id INT NULL,
    FOREIGN KEY (cohort_id) REFERENCES cohortes(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_matiere_cohorte_formation FOREIGN KEY (formation_id) REFERENCES formations(id) ON DELETE SET NULL,
    CONSTRAINT fk_matiere_cohorte_formateur FOREIGN KEY (trainer_id) REFERENCES formateurs(id) ON DELETE SET NULL,
    CONSTRAINT uq_subject_cohort_name UNIQUE (cohort_id, nom),
    CONSTRAINT chk_matiere_coefficient CHECK (coefficient > 0)
) ENGINE=InnoDB;

-- ---------------------------------------------------------
-- APPRENANTS (et candidatures)
-- Un candidat est un apprenant sans cohorte (cohort_id NULL)
-- qui possède un statut_inscription. Un apprenant inscrit
-- directement a statut_inscription NULL.
-- ---------------------------------------------------------
CREATE TABLE apprenants (
    id INT AUTO_INCREMENT PRIMARY KEY,
    matricule VARCHAR(50) NULL UNIQUE,
    nom VARCHAR(80) NOT NULL,
    prenom VARCHAR(80) NOT NULL,
    email VARCHAR(150) UNIQUE,
    telephone VARCHAR(30) NOT NULL UNIQUE,
    cohort_id INT NULL,
    formation_id INT NULL,
    statut_inscription ENUM('EN_ATTENTE','VALIDEE','REJETEE','PAYEE','TRANSMISE','INSCRITE') NULL,
    montant_a_payer DECIMAL(12,2) NOT NULL DEFAULT 0,
    date_candidature DATETIME NULL,
    date_decision DATETIME NULL,
    motif_rejet TEXT NULL,
    traite_par INT NULL,
    -- Signature du relevé de notes par le gestionnaire pédagogique
    releve_signataire VARCHAR(150) NULL,
    releve_signe_par INT NULL,
    releve_signe_le DATETIME NULL,
    KEY idx_apprenants_statut_inscription (statut_inscription),
    FOREIGN KEY (cohort_id) REFERENCES cohortes(id),
    CONSTRAINT fk_apprenants_formation FOREIGN KEY (formation_id) REFERENCES formations(id),
    CONSTRAINT fk_apprenants_traite_par FOREIGN KEY (traite_par) REFERENCES utilisateurs(id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- ---------------------------------------------------------
-- SÉANCES / PRÉSENCES
-- ---------------------------------------------------------
CREATE TABLE seances (
    id INT AUTO_INCREMENT PRIMARY KEY,
    cohort_id INT NOT NULL,
    matiere_id INT,
    date_session DATE NOT NULL,
    heure_debut TIME,
    heure_fin TIME,
    sujet VARCHAR(255),
    description TEXT,
    formateur_id INT,
    -- Support de cours déposé par le formateur (fichier rangé dans « documents.dir »)
    support_titre VARCHAR(150) NULL,
    support_description TEXT NULL,
    support_chemin VARCHAR(255) NULL,
    support_date_depot DATETIME NULL,
    FOREIGN KEY (cohort_id) REFERENCES cohortes(id),
    CONSTRAINT fk_seances_matiere FOREIGN KEY (matiere_id) REFERENCES matieres(id) ON DELETE SET NULL,
    FOREIGN KEY (formateur_id) REFERENCES formateurs(id)
) ENGINE=InnoDB;

-- Une ligne de présence concerne :
--   un apprenant : session_id + student_id
--   un formateur : trainer_id + date_presence
--   un comptable : user_id    + date_presence
CREATE TABLE presences (
    id INT AUTO_INCREMENT PRIMARY KEY,
    session_id INT NULL,
    student_id INT NULL,
    trainer_id INT NULL,
    user_id INT NULL,
    date_presence DATE NULL,
    present BOOLEAN NOT NULL DEFAULT FALSE,
    -- Justification d'une absence par l'apprenant (validée par le formateur)
    justif_motif TEXT NULL,
    justif_chemin VARCHAR(255) NULL,
    justif_statut ENUM('EN_ATTENTE','ACCEPTEE','REFUSEE') NULL,
    justif_traite_par INT NULL,
    justif_date_traitement DATETIME NULL,
    UNIQUE (session_id, student_id),
    UNIQUE KEY uq_presence_formateur (trainer_id, date_presence),
    UNIQUE KEY uq_presence_utilisateur (user_id, date_presence),
    FOREIGN KEY (session_id) REFERENCES seances(id) ON DELETE CASCADE,
    FOREIGN KEY (student_id) REFERENCES apprenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_presences_formateur FOREIGN KEY (trainer_id) REFERENCES formateurs(id) ON DELETE CASCADE,
    CONSTRAINT fk_presences_utilisateur FOREIGN KEY (user_id) REFERENCES utilisateurs(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------
-- NOTES / PAIEMENTS / CERTIFICATS
-- ---------------------------------------------------------
CREATE TABLE notes (
    id INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT NOT NULL,
    matiere VARCHAR(100) NOT NULL,
    note DECIMAL(5,2) NOT NULL,
    coefficient DECIMAL(5,2) NOT NULL DEFAULT 1,
    FOREIGN KEY (student_id) REFERENCES apprenants(id) ON DELETE CASCADE,
    CONSTRAINT chk_note CHECK (note >= 0 AND note <= 20),
    CONSTRAINT chk_coef CHECK (coefficient > 0)
) ENGINE=InnoDB;

-- type_paiement :
--   SCOLARITE   : paiement de scolarité d'un apprenant (montant_du / montant_paye)
--   INSCRIPTION : versement sur une candidature (montant_paye, reference, enregistre_par)
--   OBLIGATION  : obligation PayTech (montant_du, reference, statut)
--   TRANSACTION : transaction PayTech, parent_id = l'obligation (montant_paye, statut)
CREATE TABLE paiements (
    id INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT NOT NULL,
    type_paiement ENUM('SCOLARITE','INSCRIPTION','OBLIGATION','TRANSACTION')
        NOT NULL DEFAULT 'SCOLARITE',
    parent_id INT NULL,
    montant_du DECIMAL(12,2) NULL,
    montant_paye DECIMAL(12,2) NOT NULL DEFAULT 0,
    date_paiement DATETIME NULL,
    mode_paiement VARCHAR(80) NULL,
    reference VARCHAR(120) NULL,
    devise VARCHAR(8) NOT NULL DEFAULT 'XOF',
    statut VARCHAR(30) NULL,
    enregistre_par INT NULL,
    date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_confirmation TIMESTAMP NULL DEFAULT NULL,
    UNIQUE KEY uq_paiements_reference (type_paiement, reference),
    KEY idx_paiements_type (type_paiement),
    FOREIGN KEY (student_id) REFERENCES apprenants(id),
    CONSTRAINT fk_paiements_parent FOREIGN KEY (parent_id) REFERENCES paiements(id),
    CONSTRAINT fk_paiements_enregistre_par FOREIGN KEY (enregistre_par) REFERENCES utilisateurs(id) ON DELETE SET NULL,
    CONSTRAINT chk_payment_du CHECK (montant_du > 0),
    CONSTRAINT chk_payment_paye CHECK (montant_paye >= 0 AND montant_paye <= montant_du)
) ENGINE=InnoDB;

CREATE TABLE certificats (
    id INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT NOT NULL UNIQUE,
    formation_id INT NOT NULL,
    date_generation DATE NOT NULL,
    numero VARCHAR(80) NOT NULL UNIQUE,
    FOREIGN KEY (student_id) REFERENCES apprenants(id),
    FOREIGN KEY (formation_id) REFERENCES formations(id)
) ENGINE=InnoDB;



-- ---------------------------------------------------------
-- DONNÉES DE DÉPART
-- (les comptes sont créés par com.edumanage.util.CreateRoleAccounts)
-- ---------------------------------------------------------
INSERT INTO formations (nom, description, duree_heures) VALUES
('Développement Web', 'HTML, CSS, JavaScript, PHP et applications web', 240),
('Java', 'Programmation Java, POO, JavaFX et JDBC', 240),
('Réseau', 'Réseaux informatiques et administration', 220),
('Base de données', 'SQL, MySQL et conception de bases de données', 180);

INSERT INTO formateurs (nom, prenom, email, telephone, specialite) VALUES
('Formateur', 'Démo', 'formateur@edumanage.local', '770000100', 'Développement Java');

INSERT INTO cohortes (nom, formation_id, trainer_id, date_debut, date_fin)
SELECT 'Java - Promo 2026', f.id, t.id, '2026-01-05', '2026-12-18'
FROM formations f, formateurs t
WHERE f.nom = 'Java' AND t.email = 'formateur@edumanage.local';


-- ---------------------------------------------------------
-- DOSSIERS D'INSCRIPTION (tenus à jour par des triggers sur « apprenants »)
-- Voir database/migration_table_inscription.sql pour le détail.
-- ---------------------------------------------------------
CREATE TABLE inscription (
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

DELIMITER $$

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

CREATE TRIGGER trg_inscription_suivi
AFTER UPDATE ON apprenants
FOR EACH ROW
BEGIN
    IF NEW.statut_inscription IS NOT NULL THEN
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


-- ---------------------------------------------------------
-- SÉANCES : lien automatique vers la matière (d'après le sujet)
-- ---------------------------------------------------------
-- Les séances sont créées avec le nom de la matière (« sujet ») :
--    ces triggers renseignent automatiquement le lien matiere_id.

DELIMITER $$

CREATE TRIGGER trg_seances_matiere_ins
BEFORE INSERT ON seances
FOR EACH ROW
BEGIN
    IF NEW.sujet IS NOT NULL THEN
        SET NEW.matiere_id = COALESCE(
            (SELECT m.id FROM matieres m
             WHERE m.cohort_id = NEW.cohort_id AND LOWER(TRIM(m.nom)) = LOWER(TRIM(NEW.sujet))
             LIMIT 1),
            NEW.matiere_id);
    END IF;
END$$

CREATE TRIGGER trg_seances_matiere_upd
BEFORE UPDATE ON seances
FOR EACH ROW
BEGIN
    IF NOT (NEW.sujet <=> OLD.sujet) OR NOT (NEW.cohort_id <=> OLD.cohort_id) THEN
        SET NEW.matiere_id = (SELECT m.id FROM matieres m
                              WHERE m.cohort_id = NEW.cohort_id AND LOWER(TRIM(m.nom)) = LOWER(TRIM(NEW.sujet))
                              LIMIT 1);
    END IF;
END$$

DELIMITER ;
