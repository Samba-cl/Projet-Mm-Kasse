# Refonte visuelle des dashboards EduManager

## Changements
- Ajout de `DashboardTheme`, un habillage partagé par les tableaux de bord.
- Ajout d'un menu latéral rétractable (232 px / 76 px), avec restauration des libellés et infobulles.
- Ajout de la feuille de style commune `src/main/resources/styles/edumanage.css` pour les champs, tableaux et surfaces.
- Harmonisation des couleurs principales autour du bleu `#2563EB`, du bleu nuit `#172554`, du bleu clair `#EFF6FF` et du fond `#F5F8FC`.
- L’espace « Inscriptions et pédagogie » utilise un menu fixe à gauche.
- Les rôles `GESTIONNAIRE_INSCRIPTIONS` et `DIRECTEUR_PEDAGOGIQUE` ouvrent le même espace.

## Fonctionnalités métier
Les DAO, services, modèles, vues métier, requêtes SQL, paiements PayTech, exports et notifications n'ont pas été volontairement réécrits dans cette refonte.

## Vérification
La compilation Maven n'a pas pu être exécutée dans l'environnement de préparation (commande `mvn` indisponible). À vérifier sous Windows avec :

```cmd
mvn clean package
mvn javafx:run
```

Tester chaque rôle, réduire/agrandir le menu, naviguer vers chaque module et revenir au dashboard correspondant.
