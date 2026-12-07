-- =========================================================
-- Fusion des tables de matières en UNE seule table « matieres ».
--
--   matieres (ancienne, vide)  -> supprimée
--   formation_matieres (vide)  -> supprimée
--   matieres_cohorte           -> renommée « matieres »
--     (matière d'une cohorte : nom, description, coefficient, formateur, formation)
--
-- seances.matiere_id pointe désormais vers la nouvelle table « matieres ».
-- À exécuter UNE FOIS sur une base à 14 tables.
-- =========================================================

-- 1. Détacher les séances de l'ancienne table « matieres »
ALTER TABLE seances DROP FOREIGN KEY seances_ibfk_2;

-- 2. Supprimer les deux tables inutilisées (vides)
DROP TABLE IF EXISTS formation_matieres;
DROP TABLE IF EXISTS matieres;

-- 3. La table des matières de cohorte devient « matieres »
RENAME TABLE matieres_cohorte TO matieres;

-- 4. Rattacher les séances aux matières de leur cohorte (d'après le sujet de la séance)
UPDATE seances s
JOIN matieres m ON m.cohort_id = s.cohort_id AND LOWER(TRIM(m.nom)) = LOWER(TRIM(s.sujet))
SET s.matiere_id = m.id
WHERE s.matiere_id IS NULL;

UPDATE seances SET matiere_id = NULL
WHERE matiere_id IS NOT NULL AND matiere_id NOT IN (SELECT id FROM matieres);

ALTER TABLE seances
    ADD CONSTRAINT fk_seances_matiere FOREIGN KEY (matiere_id) REFERENCES matieres(id) ON DELETE SET NULL;

-- 5. Les séances sont créées avec le nom de la matière (« sujet ») :
--    ces triggers renseignent automatiquement le lien matiere_id.
DROP TRIGGER IF EXISTS trg_seances_matiere_ins;
DROP TRIGGER IF EXISTS trg_seances_matiere_upd;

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
