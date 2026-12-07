-- EduManage : tables de consultation PayTech côté comptable
-- À exécuter une seule fois sur la base EduManage avant d'ouvrir l'onglet PayTech.

CREATE TABLE IF NOT EXISTS obligations_paiement (
    id INT AUTO_INCREMENT PRIMARY KEY,
    inscription_reference VARCHAR(100) NOT NULL,
    nom VARCHAR(120) NOT NULL,
    prenom VARCHAR(120) NOT NULL,
    email VARCHAR(190) NULL,
    telephone VARCHAR(40) NULL,
    formation_nom VARCHAR(190) NOT NULL,
    montant_du DECIMAL(12,2) NOT NULL,
    devise VARCHAR(8) NOT NULL DEFAULT 'XOF',
    statut VARCHAR(30) NOT NULL DEFAULT 'EN ATTENTE',
    student_id INT NULL,
    date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_paiement TIMESTAMP NULL DEFAULT NULL,
    UNIQUE KEY uq_payment_obligations_reference (inscription_reference),
    KEY idx_payment_obligations_statut (statut),
    KEY idx_payment_obligations_date (date_creation)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS transactions_paiement (
    id INT AUTO_INCREMENT PRIMARY KEY,
    obligation_id INT NOT NULL,
    reference VARCHAR(120) NOT NULL,
    montant DECIMAL(12,2) NOT NULL,
    devise VARCHAR(8) NOT NULL DEFAULT 'XOF',
    moyen_paiement VARCHAR(80) NULL,
    statut VARCHAR(30) NOT NULL DEFAULT 'EN ATTENTE',
    date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_confirmation TIMESTAMP NULL DEFAULT NULL,
    UNIQUE KEY uq_payment_transactions_reference (reference),
    KEY idx_payment_transactions_obligation (obligation_id),
    KEY idx_payment_transactions_statut (statut),
    CONSTRAINT fk_payment_transactions_obligation
        FOREIGN KEY (obligation_id) REFERENCES obligations_paiement(id)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
