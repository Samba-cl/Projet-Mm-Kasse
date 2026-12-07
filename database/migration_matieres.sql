USE edumanage;

CREATE TABLE IF NOT EXISTS matieres_cohorte (
    id INT AUTO_INCREMENT PRIMARY KEY,
    formation_id INT NOT NULL,
    nom VARCHAR(100) NOT NULL,
    description TEXT,
    UNIQUE KEY uq_subject_formation_nom (formation_id, nom),
    FOREIGN KEY (formation_id) REFERENCES formations(id) ON DELETE CASCADE
);

-- Matières de base proposées pour les formations déjà présentes.
INSERT INTO matieres_cohorte (formation_id, nom, description)
SELECT id, 'HTML/CSS', 'Création et mise en forme de pages web'
FROM formations f
WHERE f.nom = 'Développement Web'
  AND NOT EXISTS (
      SELECT 1 FROM matieres_cohorte s
      WHERE s.formation_id = f.id AND s.nom = 'HTML/CSS'
  );

INSERT INTO matieres_cohorte (formation_id, nom, description)
SELECT id, 'JavaScript', 'Programmation JavaScript côté client'
FROM formations f
WHERE f.nom = 'Développement Web'
  AND NOT EXISTS (
      SELECT 1 FROM matieres_cohorte s
      WHERE s.formation_id = f.id AND s.nom = 'JavaScript'
  );

INSERT INTO matieres_cohorte (formation_id, nom, description)
SELECT id, 'PHP', 'Programmation PHP et applications web'
FROM formations f
WHERE f.nom = 'Développement Web'
  AND NOT EXISTS (
      SELECT 1 FROM matieres_cohorte s
      WHERE s.formation_id = f.id AND s.nom = 'PHP'
  );

INSERT INTO matieres_cohorte (formation_id, nom, description)
SELECT id, 'Java', 'Programmation orientée objet avec Java'
FROM formations f
WHERE f.nom = 'Java'
  AND NOT EXISTS (
      SELECT 1 FROM matieres_cohorte s
      WHERE s.formation_id = f.id AND s.nom = 'Java'
  );

INSERT INTO matieres_cohorte (formation_id, nom, description)
SELECT id, 'JavaFX', 'Interfaces graphiques JavaFX'
FROM formations f
WHERE f.nom = 'Java'
  AND NOT EXISTS (
      SELECT 1 FROM matieres_cohorte s
      WHERE s.formation_id = f.id AND s.nom = 'JavaFX'
  );

INSERT INTO matieres_cohorte (formation_id, nom, description)
SELECT id, 'Réseau', 'Réseaux informatiques'
FROM formations f
WHERE f.nom = 'Réseau'
  AND NOT EXISTS (
      SELECT 1 FROM matieres_cohorte s
      WHERE s.formation_id = f.id AND s.nom = 'Réseau'
  );

INSERT INTO matieres_cohorte (formation_id, nom, description)
SELECT id, 'SQL', 'Langage SQL et requêtes'
FROM formations f
WHERE f.nom = 'Base de données'
  AND NOT EXISTS (
      SELECT 1 FROM matieres_cohorte s
      WHERE s.formation_id = f.id AND s.nom = 'SQL'
  );

-- Conservation des anciennes matières déjà présentes dans grades.
-- Elles sont rattachées automatiquement à la formation de l'apprenant.
INSERT INTO matieres_cohorte (formation_id, nom)
SELECT DISTINCT c.formation_id, g.matiere
FROM notes g
JOIN apprenants st ON st.id = g.student_id
JOIN cohortes c ON c.id = st.cohort_id
WHERE g.matiere IS NOT NULL
  AND TRIM(g.matiere) <> ''
  AND NOT EXISTS (
      SELECT 1
      FROM matieres_cohorte s
      WHERE s.formation_id = c.formation_id
        AND LOWER(s.nom) = LOWER(g.matiere)
  );

-- Vérification utile avant d'ajouter éventuellement une contrainte
-- UNIQUE(student_id, matiere) dans une future migration.
SELECT student_id, matiere, COUNT(*) AS nombre
FROM notes
GROUP BY student_id, matiere
HAVING COUNT(*) > 1;
