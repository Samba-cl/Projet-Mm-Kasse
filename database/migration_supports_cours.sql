-- Supports de cours déposés par les formateurs et téléchargés par les apprenants.
-- Le fichier lui-même est enregistré dans le dossier « documents.dir »
-- (application.properties) ; la table n'en garde que la description.

CREATE TABLE IF NOT EXISTS supports_cours (
    id INT AUTO_INCREMENT PRIMARY KEY,
    cohort_id INT NOT NULL,
    matiere_id INT NULL,
    formateur_id INT NOT NULL,
    titre VARCHAR(150) NOT NULL,
    description TEXT,
    nom_fichier VARCHAR(255) NOT NULL,
    chemin VARCHAR(255) NOT NULL,
    taille BIGINT NOT NULL DEFAULT 0,
    date_depot TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_support_cohorte FOREIGN KEY (cohort_id) REFERENCES cohortes(id) ON DELETE CASCADE,
    CONSTRAINT fk_support_matiere FOREIGN KEY (matiere_id) REFERENCES matieres_cohorte(id) ON DELETE SET NULL,
    CONSTRAINT fk_support_formateur FOREIGN KEY (formateur_id) REFERENCES formateurs(id) ON DELETE CASCADE,
    INDEX idx_support_cohorte (cohort_id)
) ENGINE=InnoDB;
