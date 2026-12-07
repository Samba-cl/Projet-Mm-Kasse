# Administration, inscriptions et pédagogie

- `ADMINISTRATEUR` : gestion des apprenants, formateurs, comptables et présences.
- `GESTIONNAIRE_INSCRIPTIONS` : accès à l’espace « Inscriptions et pédagogie » pour gérer les candidatures, formations, cohortes, matières, emplois du temps, séances, notes et certificats.

Les comptes existants avec le rôle `DIRECTEUR_PEDAGOGIQUE` ouvrent également cet espace avec leurs identifiants actuels.

## Mise à jour d'une base existante

1. Sélectionner la base `edumanage` dans phpMyAdmin.
2. Ouvrir l'onglet SQL.
3. Exécuter le contenu de `migration_role_gestionnaire_inscriptions.sql`.

Cette migration élargit les valeurs possibles de `users.role` sans supprimer les comptes existants.

## Création du compte gestionnaire

Après la migration, exécuter la classe Java `com.edumanage.util.CreateRoleAccounts` depuis l'IDE.
Le compte de démonstration utilise les identifiants suivants :

- Identifiant : `inscriptions@edumanage.local`
- Mot de passe initial : `InsEdu@2026`
- Rôle : `GESTIONNAIRE_INSCRIPTIONS`

Changer ce mot de passe dès la première connexion.

L’utilitaire réinitialise les identifiants des comptes de démonstration existants quand il est exécuté.
