# EduManager - Application JavaFX + MySQL

Application desktop de gestion scolaire / centre de formation.

## Technologies

- Java 21
- JavaFX 21
- Maven
- MySQL
- JDBC
- BCrypt
- Apache POI pour Excel
- iText pour PDF

L'interface est construite directement en Java : pas de HTML, pas de JavaScript et pas de FXML.

## Fonctionnalités incluses

- Authentification
- Rôles ADMINISTRATEUR / GESTIONNAIRE_INSCRIPTIONS / COMPTABLE / FORMATEUR / APPRENANT
- Espaces distincts pour l’administration et la gestion des inscriptions et de la pédagogie
- Déconnexion
- Tableau de bord
- Statistiques de base
- Gestion/recherche des apprenants
- Gestion/recherche des formateurs
- Recherche globale
- Formations
- Cohortes
- Sessions
- Présences
- Notes
- Paiements
- Certificats
- Export Excel
- Export PDF
- Validation SQL et contraintes d'unicité
- Préparation à l'impression
- Base MySQL

## Lancer le projet

Prérequis :
- JDK 21
- Maven
- MySQL ou XAMPP

Dans PowerShell :

```powershell
mvn -version
```

Puis créer la base avec `database/schema.sql` (schéma à jour : 12 tables et 4 triggers, identique à `database/schema_complet.sql`), et créer les comptes de démonstration en lançant `com.edumanage.util.CreateRoleAccounts`. Le détail des tables est dans `database/README.md`.

Pour une base existante, exécuter également `database/migration_role_gestionnaire_inscriptions.sql`, puis créer le compte gestionnaire en lançant `com.edumanage.util.CreateRoleAccounts` depuis l’IDE. Les identifiants initiaux sont documentés dans `database/README_ROLES.md`.

Ensuite :

```powershell
mvn clean javafx:run
```

## Important

Le projet est une base fonctionnelle et extensible. Les écrans CRUD détaillés des formations, cohortes, notes, présences, paiements et certificats peuvent être ajoutés sur la même architecture DAO/service/UI.

## UML recommandé

À ajouter au dossier de projet :
- diagramme de cas d'utilisation
- diagramme de classes
- diagramme de séquence « inscription d'un apprenant »

Règles de gestion déjà prises en compte dans la base :
- un apprenant appartient à une cohorte
- une cohorte possède un formateur responsable
- une présence appartient à une session et un apprenant
- un paiement appartient à un apprenant
- une note est comprise entre 0 et 20
- les montants doivent être positifs
- les emails formateurs sont uniques
- les dates de cohorte sont cohérentes
