-- Table des présences utilisée par EduManage.
-- Exécuter uniquement si la table attendance n'existe pas encore.
CREATE TABLE IF NOT EXISTS presences (
    id INT AUTO_INCREMENT PRIMARY KEY,
    session_id INT NOT NULL,
    student_id INT NOT NULL,
    present BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE(session_id, student_id),
    FOREIGN KEY (session_id) REFERENCES seances(id) ON DELETE CASCADE,
    FOREIGN KEY (student_id) REFERENCES apprenants(id) ON DELETE CASCADE
);
