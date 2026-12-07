# Intégration des fonctionnalités comptables PayTech

Cette version est basée sur le premier ZIP. Les modifications du deuxième ZIP ont été
limitées à l'espace comptable :

- Conservation de la page d'accueil comptable du premier ZIP (`ComptableManagementView`).
- Onglet PayTech dans `PaymentView` : consultation des obligations et transactions.
- Export Excel des paiements entièrement réglés.
- Envoi du rapport Excel à l'administrateur par email.
- DAO et modèles des obligations et transactions.
- Migration SQL des deux tables PayTech.

La navigation et les écrans comptables du premier ZIP sont conservés, à l'exception de
`PaymentView`, enrichi avec les fonctions du deuxième ZIP.

Les autres espaces (candidatures, apprenants, formateurs, formations, etc.) proviennent
du premier ZIP et n'ont pas été remplacés par les versions du deuxième ZIP.

## Base de données

Exécuter une seule fois `database/migration_paytech_comptable.sql` dans la base EduManage
avant d'utiliser l'onglet PayTech. Les tables restent vides tant qu'un processus
d'inscription/paiement n'y enregistre pas d'obligations et de transactions.

## Envoi du rapport Excel par email

Configurer les variables d'environnement Windows suivantes avant de lancer l'application :

- `EDUMANAGE_GMAIL` : adresse Gmail expéditrice.
- `EDUMANAGE_GMAIL_APP_PASSWORD` : mot de passe d'application Gmail (pas le mot de passe normal).
- `EDUMANAGE_ADMIN_EMAIL` : adresse destinataire de l'administrateur.

Les notifications email de décision de candidature du premier ZIP sont conservées et
continuent d'utiliser `EDU_MAIL_USERNAME`, `EDU_MAIL_PASSWORD`, `EDU_MAIL_HOST`,
`EDU_MAIL_PORT` et `EDU_MAIL_SENDER_NAME`.

## Limite fonctionnelle à connaître

L'onglet comptable affiche les obligations et transactions déjà présentes en base.
Cette intégration ne met pas en place la création des obligations depuis le formulaire
de candidature ni la confirmation serveur des notifications PayTech. Ces traitements
ne sont pas intégrés dans le périmètre comptable demandé.
