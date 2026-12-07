-- Ajoute à matieres_cohorte les colonnes utilisées par l'application
-- (SubjectDAO / écran Matières) : formation, coefficient et formateur.
-- Corrige l'erreur « Unknown column 'coefficient' in 'field list' ».

ALTER TABLE matieres_cohorte
    ADD COLUMN IF NOT EXISTS formation_id INT NULL AFTER cohort_id,
    ADD COLUMN IF NOT EXISTS coefficient DECIMAL(5,2) NOT NULL DEFAULT 1 AFTER description,
    ADD COLUMN IF NOT EXISTS trainer_id INT NULL AFTER coefficient;

-- Formation de chaque matière existante = formation de sa cohorte.
UPDATE matieres_cohorte m
JOIN cohortes c ON c.id = m.cohort_id
SET m.formation_id = c.formation_id
WHERE m.formation_id IS NULL;

ALTER TABLE matieres_cohorte
    ADD CONSTRAINT fk_matiere_cohorte_formation
        FOREIGN KEY (formation_id) REFERENCES formations(id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_matiere_cohorte_formateur
        FOREIGN KEY (trainer_id) REFERENCES formateurs(id) ON DELETE SET NULL,
    ADD CONSTRAINT chk_matiere_coefficient CHECK (coefficient > 0);
