# Configuration des e-mails EduManager

EduManager envoie :
- un e-mail au candidat après l'acceptation ou le rejet de sa candidature ;
- le rapport Excel des paiements réglés à l'administrateur.

L'envoi s'effectue en arrière-plan. Si l'envoi échoue, la décision reste enregistrée et un avertissement est affiché.

## 1. Préparer le compte Gmail

1. Utiliser une adresse Gmail dédiée à EduManager.
2. Activer la validation en deux étapes sur ce compte Google.
3. Créer un **mot de passe d'application** sur https://myaccount.google.com/apppasswords (ne pas utiliser le mot de passe normal du compte).

## 2. Renseigner la configuration

### Option A : fichier `mail.properties` (recommandé)

Copier `mail.properties.example` en `mail.properties` à la racine du projet, puis le remplir :

```properties
EDU_MAIL_USERNAME=votre-adresse@gmail.com
EDU_MAIL_PASSWORD=mot-de-passe-application-google
EDU_MAIL_ADMIN=admin@exemple.com
```

Ce fichier est exclu de Git (`.gitignore`). Il fonctionne aussi bien avec `mvn javafx:run` qu'avec le bouton Run de l'IDE, à condition de lancer l'application depuis la racine du projet.

### Option B : variables d'environnement (PowerShell)

```powershell
$env:EDU_MAIL_USERNAME="votre-adresse@gmail.com"
$env:EDU_MAIL_PASSWORD="mot-de-passe-application-google"
$env:EDU_MAIL_ADMIN="admin@exemple.com"
mvn javafx:run
```

Ces variables ne valent que pour la fenêtre de terminal en cours. Pour les rendre permanentes, utiliser `setx NOM "valeur"`, puis rouvrir le terminal et l'IDE.

Les variables d'environnement ont la priorité sur `mail.properties`.

## Clés disponibles

| Clé | Obligatoire | Défaut |
|---|---|---|
| `EDU_MAIL_USERNAME` | oui | – |
| `EDU_MAIL_PASSWORD` | oui | – |
| `EDU_MAIL_ADMIN` | pour le rapport Excel | – |
| `EDU_MAIL_SENDER_NAME` | non | `EduManager` |
| `EDU_MAIL_HOST` | non | `smtp.gmail.com` |
| `EDU_MAIL_PORT` | non | `587` |

Les anciens noms (`EDUMANAGE_GMAIL`, `EDUMANAGE_GMAIL_APP_PASSWORD`, `EDUMANAGE_ADMIN_EMAIL`) restent acceptés.

## Autres fournisseurs

Pour un autre fournisseur SMTP, définir `EDU_MAIL_HOST` et `EDU_MAIL_PORT` selon ses paramètres. Le port `587` utilise STARTTLS ; le port `465` utilise TLS implicite.

La vérification du certificat du serveur reste activée. Sous Windows, EduManager utilise les autorités de certification approuvées par Windows pour la connexion SMTP. Si un antivirus ou un réseau d'entreprise intercepte TLS, son certificat racine doit être approuvé par Windows ; ne désactivez pas la vérification du certificat.
