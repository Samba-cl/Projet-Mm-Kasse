-- =========================================================
-- EduManage : renommage des tables en français
-- À exécuter UNE FOIS sur une base existante créée avec les
-- anciens noms anglais. (Inutile si la base a été créée avec
-- schema_complet.sql à jour.)
-- Les clés étrangères suivent automatiquement le renommage.
-- =========================================================
USE edumanage;

RENAME TABLE
    users                 TO utilisateurs,
    trainers              TO formateurs,
    cohorts               TO cohortes,
    subjects              TO matieres_cohorte,
    students              TO apprenants,
    sessions              TO seances,
    attendance            TO presences,
    trainer_attendance    TO presences_formateurs,
    accountant_attendance TO presences_comptables,
    grades                TO notes,
    payments              TO paiements,
    certificates          TO certificats,
    payment_obligations   TO obligations_paiement,
    payment_transactions  TO transactions_paiement;

RENAME TABLE
    candidatures           TO inscriptions,
    paiements_candidatures TO paiements_inscriptions;
