package com.edumanage.service;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMultipart;
import jakarta.activation.DataHandler;
import jakarta.activation.FileDataSource;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.util.Properties;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManagerFactory;

/**
 * Envoi des e-mails par SMTP.
 *
 * Configuration lue, par ordre de priorité :
 *  1. variables d'environnement ;
 *  2. fichier {@code mail.properties} dans le dossier de lancement (racine du projet).
 *
 * Clés : EDU_MAIL_USERNAME, EDU_MAIL_PASSWORD, EDU_MAIL_ADMIN (obligatoire pour le rapport Excel),
 * EDU_MAIL_HOST, EDU_MAIL_PORT, EDU_MAIL_SENDER_NAME (facultatives).
 */
public final class EmailService {
    private EmailService() {}

    private static final String CONFIG_FILE = "mail.properties";
    private static Properties fileConfig;

    public static void envoyerDecisionCandidature(
            String destinataire,
            String prenom,
            String nom,
            String formation,
            boolean acceptee,
            String motif)
        throws Exception {
        envoyerDecisionCandidature(destinataire, prenom, nom, formation, acceptee, motif, null, 0);
    }

    /**
     * E-mail de décision. Si la candidature est acceptée et qu'un lien de paiement est fourni,
     * l'e-mail contient le montant et un bouton « Payer mon inscription ».
     */
    public static void envoyerDecisionCandidature(
            String destinataire, String prenom, String nom,
            String formation, boolean acceptee, String motif,
            String lienPaiement, double montant) throws Exception {

        if (destinataire == null || destinataire.isBlank() || !destinataire.contains("@")) {
            throw new IllegalArgumentException("Adresse e-mail du candidat invalide.");
        }

        Session session = createSession();

        String prenomSafe = html(prenom);
        String nomSafe = html(nom);
        String formationSafe = html(formation);
        String subject;
        String body;

        if (acceptee) {
            subject = "EduManager - Votre candidature est acceptée";
            body = "Bonjour " + prenomSafe + " " + nomSafe + ","
                    + "<p>Nous avons le plaisir de vous informer que votre candidature à la formation <strong>"
                    + formationSafe + "</strong> a été <strong style='color:#15803d'>acceptée</strong>.</p>";
            if (lienPaiement != null && !lienPaiement.isBlank()) {
                body += "<p>Pour finaliser votre inscription, réglez les frais de <strong>"
                        + html(montantTexte(montant)) + "</strong> en ligne (Wave, Orange Money, carte bancaire…) :</p>"
                        + "<p style='margin:24px 0'><a href='" + html(lienPaiement) + "' "
                        + "style='background:#1d4ed8;color:#ffffff;padding:12px 22px;border-radius:6px;"
                        + "text-decoration:none;font-weight:bold'>Payer mon inscription</a></p>"
                        + "<p style='font-size:13px;color:#64748b'>Si le bouton ne fonctionne pas, copiez ce lien "
                        + "dans votre navigateur :<br>" + html(lienPaiement) + "</p>"
                        + "<p>Dès réception de votre paiement, vos identifiants de connexion vous seront "
                        + "envoyés par e-mail.</p>";
            } else {
                body += "<p>Notre équipe vous communiquera les prochaines étapes de votre inscription.</p>";
            }
        } else {
            subject = "EduManager - Décision concernant votre candidature";
            body = "Bonjour " + prenomSafe + " " + nomSafe + ","
                    + "<p>Après examen, nous sommes au regret de vous informer que votre candidature à la formation <strong>"
                    + formationSafe + "</strong> n'a pas été retenue.</p>"
                    + "<p><strong>Motif communiqué :</strong> " + html(motif) + "</p>"
                    + "<p>Nous vous remercions de l'intérêt porté à notre établissement.</p>";
        }

        MimeMessage message = new MimeMessage(session);
        message.setFrom(sender());
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destinataire, false));
        message.setSubject(subject, StandardCharsets.UTF_8.name());
        message.setContent("<html><body style='font-family:Arial,sans-serif;color:#1e293b;line-height:1.6'>"
                + "<h2 style='color:#1d4ed8'>EduManager</h2><p>" + body
                + "</p><hr><small>Ce message a été envoyé automatiquement. Merci de ne pas y répondre.</small>"
                + "</body></html>", "text/html; charset=UTF-8");
        envoyer(message);
    }

    /** Envoie au nouvel apprenant ses identifiants de connexion. */
    public static void envoyerIdentifiants(
            String destinataire, String prenom, String nom, String formation,
            String identifiant, String motDePasse, String matricule) throws Exception {

        if (destinataire == null || destinataire.isBlank() || !destinataire.contains("@")) {
            throw new IllegalArgumentException("Adresse e-mail de l'apprenant invalide.");
        }

        Session session = createSession();

        String body = "Bonjour " + html(prenom) + " " + html(nom) + ","
                + "<p>Votre paiement a bien été reçu et votre inscription à la formation <strong>"
                + html(formation) + "</strong> est confirmée. Bienvenue !</p>"
                + "<p>Voici vos identifiants pour vous connecter à l'application EduManager :</p>"
                + "<table style='border-collapse:collapse;margin:12px 0'>"
                + "<tr><td style='padding:6px 14px 6px 0;color:#64748b'>Identifiant</td><td><strong>"
                + html(identifiant) + "</strong></td></tr>"
                + "<tr><td style='padding:6px 14px 6px 0;color:#64748b'>Mot de passe provisoire</td><td>"
                + "<strong style='font-family:Consolas,monospace;font-size:15px'>" + html(motDePasse)
                + "</strong></td></tr>"
                + "<tr><td style='padding:6px 14px 6px 0;color:#64748b'>Matricule</td><td>"
                + html(matricule) + "</td></tr>"
                + "</table>"
                + "<p><strong>Changez ce mot de passe dès votre première connexion</strong> "
                + "(menu « Changer le mot de passe »).</p>";

        MimeMessage message = new MimeMessage(session);
        message.setFrom(sender());
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destinataire, false));
        message.setSubject("EduManager - Vos identifiants de connexion", StandardCharsets.UTF_8.name());
        message.setContent("<html><body style='font-family:Arial,sans-serif;color:#1e293b;line-height:1.6'>"
                + "<h2 style='color:#1d4ed8'>EduManager</h2><p>" + body
                + "</p><hr><small>Ce message a été envoyé automatiquement. Merci de ne pas y répondre.</small>"
                + "</body></html>", "text/html; charset=UTF-8");
        envoyer(message);
    }

    /** Envoie à un membre du personnel (gestionnaire…) ses identifiants de connexion. */
    public static void envoyerIdentifiantsPersonnel(
            String destinataire, String prenom, String nom, String fonction,
            String identifiant, String motDePasse) throws Exception {

        if (destinataire == null || destinataire.isBlank() || !destinataire.contains("@")) {
            throw new IllegalArgumentException("Adresse e-mail invalide.");
        }

        Session session = createSession();

        String body = "Bonjour " + html(prenom) + " " + html(nom) + ","
                + "<p>Un compte <strong>" + html(fonction) + "</strong> vient d'être créé pour vous "
                + "dans l'application EduManager.</p>"
                + "<p>Voici vos identifiants de connexion :</p>"
                + "<table style='border-collapse:collapse;margin:12px 0'>"
                + "<tr><td style='padding:6px 14px 6px 0;color:#64748b'>Identifiant</td><td><strong>"
                + html(identifiant) + "</strong></td></tr>"
                + "<tr><td style='padding:6px 14px 6px 0;color:#64748b'>Mot de passe provisoire</td><td>"
                + "<strong style='font-family:Consolas,monospace;font-size:15px'>" + html(motDePasse)
                + "</strong></td></tr>"
                + "</table>"
                + "<p><strong>Changez ce mot de passe dès votre première connexion.</strong></p>";

        MimeMessage message = new MimeMessage(session);
        message.setFrom(sender());
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destinataire, false));
        message.setSubject("EduManager - Vos identifiants de connexion", StandardCharsets.UTF_8.name());
        message.setContent("<html><body style='font-family:Arial,sans-serif;color:#1e293b;line-height:1.6'>"
                + "<h2 style='color:#1d4ed8'>EduManager</h2><p>" + body
                + "</p><hr><small>Ce message a été envoyé automatiquement. Merci de ne pas y répondre.</small>"
                + "</body></html>", "text/html; charset=UTF-8");
        envoyer(message);
    }

    /** Mot de passe oublié : envoie le mot de passe provisoire qui vient d'être attribué. */
    public static void envoyerNouveauMotDePasse(
            String destinataire, String prenom, String nom,
            String identifiant, String motDePasse) throws Exception {

        if (destinataire == null || destinataire.isBlank() || !destinataire.contains("@")) {
            throw new IllegalArgumentException("Adresse e-mail invalide.");
        }

        Session session = createSession();

        String body = "Bonjour " + html(prenom) + " " + html(nom) + ","
                + "<p>Une demande de réinitialisation du mot de passe a été faite pour votre compte "
                + "EduManager. Voici vos nouveaux identifiants :</p>"
                + "<table style='border-collapse:collapse;margin:12px 0'>"
                + "<tr><td style='padding:6px 14px 6px 0;color:#64748b'>Identifiant</td><td><strong>"
                + html(identifiant) + "</strong></td></tr>"
                + "<tr><td style='padding:6px 14px 6px 0;color:#64748b'>Mot de passe provisoire</td><td>"
                + "<strong style='font-family:Consolas,monospace;font-size:15px'>" + html(motDePasse)
                + "</strong></td></tr>"
                + "</table>"
                + "<p><strong>Changez ce mot de passe dès votre prochaine connexion.</strong></p>"
                + "<p>Si vous n'êtes pas à l'origine de cette demande, contactez l'administration.</p>";

        MimeMessage message = new MimeMessage(session);
        message.setFrom(sender());
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destinataire, false));
        message.setSubject("EduManager - Réinitialisation du mot de passe", StandardCharsets.UTF_8.name());
        message.setContent("<html><body style='font-family:Arial,sans-serif;color:#1e293b;line-height:1.6'>"
                + "<h2 style='color:#1d4ed8'>EduManager</h2><p>" + body
                + "</p><hr><small>Ce message a été envoyé automatiquement. Merci de ne pas y répondre.</small>"
                + "</body></html>", "text/html; charset=UTF-8");
        envoyer(message);
    }

    private static String montantTexte(double montant) {
        return java.text.NumberFormat.getIntegerInstance(java.util.Locale.FRANCE).format(Math.round(montant))
                + " FCFA";
    }

    /** Envoie à l'administrateur le rapport Excel des paiements réglés. */
    public static void sendExcelToAdmin(File excelFile) throws Exception {
        if (excelFile == null || !excelFile.isFile()) {
            throw new IllegalArgumentException("Le fichier Excel est introuvable.");
        }

        String admin = required("EDU_MAIL_ADMIN", "EDUMANAGE_ADMIN_EMAIL");
        Session session = createSession();

        MimeMessage message = new MimeMessage(session);
        message.setFrom(sender());
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(admin, true));
        message.setSubject("EduManager - Rapport des paiements totalement réglés", "UTF-8");

        MimeBodyPart textPart = new MimeBodyPart();
        textPart.setText(
                "Bonjour,\n\nVeuillez trouver en pièce jointe le rapport Excel "
                + "des paiements totalement réglés (statut PAYÉ) généré depuis EduManager.\n\n"
                + "Cordialement,\nEduManager",
                "UTF-8"
        );

        MimeBodyPart attachmentPart = new MimeBodyPart();
        attachmentPart.setDataHandler(new DataHandler(new FileDataSource(excelFile)));
        attachmentPart.setFileName(excelFile.getName());

        MimeMultipart multipart = new MimeMultipart();
        multipart.addBodyPart(textPart);
        multipart.addBodyPart(attachmentPart);
        message.setContent(multipart);
        envoyer(message);
    }

    // ---------------------------------------------------------------- configuration

    private static Session createSession() {
        String username = required("EDU_MAIL_USERNAME", "EDUMANAGE_GMAIL");
        String password = required("EDU_MAIL_PASSWORD", "EDUMANAGE_GMAIL_APP_PASSWORD")
                .replace(" ", ""); // les mots de passe d'application Google sont affichés avec des espaces

        String host = optional("EDU_MAIL_HOST", "smtp.gmail.com");
        String port = optional("EDU_MAIL_PORT", "587");
        // Gmail: STARTTLS sur 587, TLS implicite sur 465. Les deux modes
        // sont incompatibles ; le port choisi determine le mode SMTP.
        boolean implicitTls = "465".equals(port);

        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.ssl.enable", Boolean.toString(implicitTls));
        props.put("mail.smtp.starttls.enable", Boolean.toString(!implicitTls));
        props.put("mail.smtp.starttls.required", Boolean.toString(!implicitTls));
        props.put("mail.smtp.ssl.checkserveridentity", "true");
        props.put("mail.smtp.ssl.protocols", "TLSv1.2 TLSv1.3");
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", port);
        SSLSocketFactory windowsTrustFactory = windowsTrustSocketFactory();
        if (windowsTrustFactory != null) {
            // Utilise les autorités approuvées par Windows (dont le certificat
            // racine d'un proxy/antivirus TLS installé par l'administrateur).
            props.put("mail.smtp.ssl.socketFactory", windowsTrustFactory);
        }
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "15000");
        props.put("mail.smtp.writetimeout", "15000");

        return Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });
    }

    /** Sur Windows, aligne SMTP sur le magasin de certificats système sans désactiver TLS. */
    private static SSLSocketFactory windowsTrustSocketFactory() {
        if (!System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("windows")) {
            return null;
        }
        try {
            KeyStore windowsRoots = KeyStore.getInstance("Windows-ROOT");
            windowsRoots.load(null, null);
            TrustManagerFactory trustManagers = TrustManagerFactory.getInstance(
                    TrustManagerFactory.getDefaultAlgorithm());
            trustManagers.init(windowsRoots);
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, trustManagers.getTrustManagers(), null);
            return context.getSocketFactory();
        } catch (Exception e) {
            // En cas d'indisponibilité du magasin Windows, JavaMail conserve
            // son magasin JVM standard et sa validation normale des certificats.
            System.err.println("Magasin de certificats Windows indisponible pour SMTP : " + e.getMessage());
            return null;
        }
    }

    /** Rend visible la cause racine, souvent masquée par le message TLS générique. */
    private static void envoyer(MimeMessage message) throws MessagingException {
        try {
            Transport.send(message);
        } catch (MessagingException e) {
            Throwable cause = e;
            while (cause.getCause() != null && cause.getCause() != cause) {
                cause = cause.getCause();
            }
            String detail = cause.getMessage();
            if (detail == null || detail.isBlank()) detail = cause.getClass().getSimpleName();
            throw new MessagingException("Échec de la connexion SMTP sécurisée : " + detail, e);
        }
    }

    private static InternetAddress sender() throws Exception {
        String username = required("EDU_MAIL_USERNAME", "EDUMANAGE_GMAIL");
        String senderName = optional("EDU_MAIL_SENDER_NAME", "EduManager");
        return new InternetAddress(username, senderName, StandardCharsets.UTF_8.name());
    }

    /** Lit une clé ; {@code legacyKey} est l'ancien nom accepté pour compatibilité. */
    private static String required(String key, String legacyKey) {
        String value = lookup(key);
        if (value == null && legacyKey != null) value = lookup(legacyKey);
        if (value == null) {
            throw new IllegalStateException("Configuration e-mail manquante : " + key
                    + " (variable d'environnement ou fichier " + CONFIG_FILE + ")");
        }
        return value;
    }

    private static String optional(String key, String fallback) {
        String value = lookup(key);
        return value == null ? fallback : value;
    }

    private static String lookup(String key) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) value = loadFileConfig().getProperty(key);
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static synchronized Properties loadFileConfig() {
        if (fileConfig != null) return fileConfig;
        Properties props = new Properties();
        Path path = Path.of(CONFIG_FILE);
        if (Files.isRegularFile(path)) {
            try (InputStream in = Files.newInputStream(path);
                 Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                props.load(reader);
            } catch (Exception e) {
                System.err.println("Impossible de lire " + path.toAbsolutePath() + " : " + e.getMessage());
            }
        }
        fileConfig = props;
        return fileConfig;
    }

    private static String html(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }
}
