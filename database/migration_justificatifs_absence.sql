-- Justification des absences : l'apprenant marqué absent par un formateur
-- envoie un motif (et éventuellement une pièce jointe) ; le formateur l'accepte ou la refuse.
-- La pièce jointe est rangée dans le dossier « documents.dir »/justificatifs.

CREATE TABLE IF NOT EXISTS justificatifs_absence (
    id INT AUTO_INCREMENT PRIMARY KEY,
    presence_id INT NOT NULL UNIQUE,
    motif TEXT NOT NULL,
    nom_fichier VARCHAR(255) NULL,
    chemin VARCHAR(255) NULL,
    statut ENUM('EN_ATTENTE','ACCEPTEE','REFUSEE') NOT NULL DEFAULT 'EN_ATTENTE',
    date_envoi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    traite_par INT NULL,
    date_traitement TIMESTAMP NULL,
    CONSTRAINT fk_justificatif_presence FOREIGN KEY (presence_id) REFERENCES presences(id) ON DELETE CASCADE,
    CONSTRAINT fk_justificatif_traitement FOREIGN KEY (traite_par) REFERENCES utilisateurs(id) ON DELETE SET NULL
) ENGINE=InnoDB;
