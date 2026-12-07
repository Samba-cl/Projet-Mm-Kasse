-- À exécuter UNE SEULE FOIS sur une base EXISTANTE.
-- Sauvegardez la base avant exécution.
ALTER TABLE matieres_cohorte ADD COLUMN cohort_id INT NULL;
UPDATE matieres_cohorte s
JOIN (SELECT c.formation_id, MIN(c.id) AS cohort_id FROM cohortes c GROUP BY c.formation_id) first_cohort
  ON first_cohort.formation_id=s.formation_id
SET s.cohort_id=first_cohort.cohort_id
WHERE s.cohort_id IS NULL;
ALTER TABLE matieres_cohorte MODIFY COLUMN cohort_id INT NOT NULL;
ALTER TABLE matieres_cohorte ADD CONSTRAINT fk_subject_cohort FOREIGN KEY (cohort_id) REFERENCES cohortes(id) ON DELETE RESTRICT ON UPDATE CASCADE;
CREATE INDEX idx_subjects_cohort_id ON subjects(cohort_id);
ALTER TABLE matieres_cohorte ADD CONSTRAINT uq_subject_cohort_name UNIQUE (cohort_id, nom);
-- Après vérification : supprimer l'ancien formation_id de subjects.
