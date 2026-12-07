package com.edumanage.ui;

import com.edumanage.service.EmailService;
import com.edumanage.util.Alerts;

import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;

/**
 * Envoi par e-mail des identifiants d'un compte créé par l'administrateur
 * (gestionnaire, comptable, formateur, apprenant).
 *
 * L'e-mail part en arrière-plan. S'il échoue, les identifiants sont montrés
 * à l'administrateur pour qu'il les transmette lui-même.
 */
final class EnvoiIdentifiants {
    private EnvoiIdentifiants() {}

    /**
     * @param fonction  libellé du rôle affiché dans l'e-mail (ex. « Comptable »)
     * @param action    « créé » ou « mis à jour », pour le message de confirmation
     */
    static void envoyer(String prenom, String nom, String email,
                        String fonction, String motDePasse, String action) {
        Thread thread = new Thread(() -> {
            try {
                EmailService.envoyerIdentifiantsPersonnel(
                        email, prenom, nom, fonction, email, motDePasse);
                Platform.runLater(() -> Alerts.info("Compte " + action,
                        "Le compte de " + prenom + " " + nom + " a été " + action + ".\n"
                                + "Les identifiants de connexion ont été envoyés à " + email + "."));
            } catch (Exception ex) {
                Platform.runLater(() -> afficherManuellement(prenom, nom, email, motDePasse, ex));
            }
        }, "email-identifiants");
        thread.setDaemon(true);
        thread.start();
    }

    private static void afficherManuellement(String prenom, String nom, String email,
                                             String motDePasse, Exception ex) {
        String identifiants = "Identifiant : " + email + "\nMot de passe provisoire : " + motDePasse;
        afficherIdentifiants("E-mail non envoyé — compte de " + prenom + " " + nom,
                "Le compte est prêt, mais l'e-mail n'a pas pu être envoyé :\n" + ex.getMessage()
                        + "\n\nNotez ces identifiants maintenant et transmettez-les à la personne.",
                identifiants);
    }

    /** Fenêtre d'avertissement affichant des identifiants, avec un bouton pour les copier. */
    static void afficherIdentifiants(String titre, String message, String identifiants) {
        Label bloc = new Label(identifiants);
        bloc.setWrapText(true);
        bloc.setMaxWidth(Double.MAX_VALUE);
        bloc.setStyle("-fx-font-family:'Consolas','Courier New',monospace;-fx-font-size:14px;"
                + "-fx-text-fill:#1d1b20;-fx-background-color:#f6f2fd;-fx-background-radius:10;"
                + "-fx-padding:12 14;");

        MaterialDialog.builder(MaterialDialog.Kind.WARNING, titre)
                .message(message)
                .content(bloc)
                .note("Pensez à lui demander de changer son mot de passe.")
                .extra("Copier les identifiants", () -> {
                    ClipboardContent contenu = new ClipboardContent();
                    contenu.putString(identifiants);
                    Clipboard.getSystemClipboard().setContent(contenu);
                })
                .show();
    }
}
