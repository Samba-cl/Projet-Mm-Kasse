USE edumanage;

-- Ajoute le rôle dédié au gestionnaire des inscriptions sans supprimer les rôles existants.
ALTER TABLE utilisateurs
MODIFY COLUMN role ENUM(
    'ADMINISTRATEUR',
    'GESTIONNAIRE_INSCRIPTIONS',
    'DIRECTEUR_PEDAGOGIQUE',
    'FORMATEUR',
    'APPRENANT',
    'COMPTABLE'
) NOT NULL DEFAULT 'FORMATEUR';
