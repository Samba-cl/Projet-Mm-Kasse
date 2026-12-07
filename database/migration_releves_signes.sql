-- Signature des relevés de notes par le gestionnaire des inscriptions et pédagogie.
-- L'apprenant ne peut télécharger son relevé que s'il est signé.
-- Toute modification d'une note de l'apprenant annule la signature.

CREATE TABLE IF NOT EXISTS releves_signes (
    student_id INT PRIMARY KEY,
    signe_par INT NULL,
    signataire VARCHAR(150) NOT NULL,
    date_signature TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_releve_apprenant FOREIGN KEY (student_id) REFERENCES apprenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_releve_signataire FOREIGN KEY (signe_par) REFERENCES utilisateurs(id) ON DELETE SET NULL
) ENGINE=InnoDB;
