-- =========================================================
-- EduManage : spécialité des formateurs
-- Ajoute la colonne specialite (facultative) à la table formateurs.
-- À exécuter UNE FOIS.
-- =========================================================
USE edumanage;

ALTER TABLE formateurs
    ADD COLUMN specialite VARCHAR(120) NULL AFTER telephone;
