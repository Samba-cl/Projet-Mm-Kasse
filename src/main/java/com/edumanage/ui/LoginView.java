package com.edumanage.ui;

import com.edumanage.dao.AuthDAO;
import com.edumanage.model.User;
import com.edumanage.service.EmailService;
import com.edumanage.util.Alerts;
import com.edumanage.util.EssaisConnexion;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

public class LoginView {

    /** Historique des identifiants déjà utilisés pour se connecter sur ce poste. */
    private static final String CLE_HISTORIQUE = "connexion.identifiant";

    private final Stage stage;
    private final EssaisConnexion essais = EssaisConnexion.instance();

    public LoginView(Stage stage) {
        this.stage = stage;
    }

    public Parent build() {
        TextField usernameOrEmail = new TextField();
        usernameOrEmail.setPromptText("Saisissez votre identifiant");
        HistoriqueSaisie.activer(usernameOrEmail, CLE_HISTORIQUE);

        PasswordField password = new PasswordField();
        password.setPromptText("Saisissez votre mot de passe");
        Button login = PublicFormLayout.submit("Se connecter");
        login.setDefaultButton(true);

        // Blocage encore en cours si l'écran a été quitté puis rouvert.
        if (essais.estBloque()) {
            afficherBlocage(login);
        }

        login.setOnAction(e -> {
            if (essais.estBloque()) {
                return;
            }
            String identifier = usernameOrEmail.getText() == null
                    ? ""
                    : usernameOrEmail.getText().trim();
            String passwordValue = password.getText() == null
                    ? ""
                    : password.getText();

            if (identifier.isEmpty() || passwordValue.isEmpty()) {
                Alerts.error(
                        "Connexion",
                        "Veuillez renseigner l'identifiant et le mot de passe."
                );
                return;
            }

            try {
                User user = new AuthDAO().login(identifier, passwordValue);

                if (user == null) {
                    int restants = essais.echec();
                    if (restants == 0) {
                        afficherBlocage(login);
                        Alerts.error("Connexion", "Identifiants incorrects.\nVous avez atteint "
                                + EssaisConnexion.MAX_ESSAIS + " essais : la connexion est bloquée pendant "
                                + EssaisConnexion.DUREE_BLOCAGE.toMinutes() + " minutes.");
                    } else {
                        Alerts.error("Connexion", "Identifiants incorrects.\nIl vous reste "
                                + restants + (restants > 1 ? " essais." : " essai."));
                    }
                    return;
                }

                essais.reussite();
                HistoriqueSaisie.memoriser(usernameOrEmail);
                DashboardNavigation.showHome(stage, user);

            } catch (Exception ex) {
                String message = ex.getMessage();
                Alerts.error(
                        "Connexion",
                        message == null || message.isBlank()
                                ? "Une erreur est survenue pendant la connexion."
                                : message
                );
            }
        });

        Hyperlink forgotten = PublicFormLayout.link("Mot de passe oublié ?");
        forgotten.setOnAction(e -> {
            forgotten.setVisited(false);
            askPasswordReset(forgotten, usernameOrEmail.getText());
        });
        HBox forgottenRow = new HBox(forgotten);
        forgottenRow.setAlignment(Pos.CENTER);

        VBox card = PublicFormLayout.card(470, "Connexion",
                "Identifiez-vous pour accéder à votre espace " + AppBrand.NAME + ".");
        card.getChildren().addAll(
                PublicFormLayout.field("Nom d’utilisateur ou adresse e-mail", usernameOrEmail),
                PublicFormLayout.passwordField("Mot de passe", password),
                login,
                forgottenRow
        );
        return PublicFormLayout.page(stage, card);
    }

    /** Désactive le bouton de connexion et affiche le temps restant jusqu'à la fin du blocage. */
    private void afficherBlocage(Button login) {
        String texte = login.getText();
        login.setDisable(true);

        Timeline compteur = new Timeline();
        Runnable actualiser = () -> {
            long secondes = essais.secondesRestantes();
            if (secondes > 0) {
                login.setText(String.format("Réessayez dans %d:%02d", secondes / 60, secondes % 60));
            } else {
                compteur.stop();
                login.setText(texte);
                login.setDisable(false);
            }
        };
        compteur.getKeyFrames().add(new KeyFrame(Duration.seconds(1), e -> actualiser.run()));
        compteur.setCycleCount(Animation.INDEFINITE);
        compteur.play();
        actualiser.run();
    }

    /** Demande l'identifiant puis envoie un mot de passe provisoire par e-mail. */
    private void askPasswordReset(Hyperlink trigger, String identifierTyped) {
        TextField identifierField = new TextField(identifierTyped == null ? "" : identifierTyped.trim());
        identifierField.setPromptText("Nom d’utilisateur ou adresse e-mail");
        HistoriqueSaisie.activer(identifierField, CLE_HISTORIQUE);
        identifierField.setPrefWidth(320);

        boolean confirmed = MaterialDialog.builder(MaterialDialog.Kind.INFO, "Mot de passe oublié")
                .owner(stage)
                .message("Saisissez votre nom d’utilisateur ou votre adresse e-mail. "
                        + "Un mot de passe provisoire vous sera envoyé par e-mail.")
                .content(identifierField)
                .ok("Envoyer")
                .cancel("Annuler")
                .show();

        String identifier = identifierField.getText() == null ? "" : identifierField.getText().trim();
        if (!confirmed) {
            return;
        }
        if (identifier.isEmpty()) {
            Alerts.error("Mot de passe oublié", "Veuillez saisir votre identifiant.");
            return;
        }

        // L'envoi de l'e-mail peut prendre quelques secondes : on ne bloque pas la fenêtre.
        trigger.setDisable(true);
        trigger.setText("Envoi en cours…");

        Thread worker = new Thread(() -> {
            String error = null;
            AuthDAO dao = new AuthDAO();
            try {
                AuthDAO.Reinitialisation compte = dao.reinitialiserMotDePasse(identifier);
                if (compte != null) {
                    try {
                        EmailService.envoyerNouveauMotDePasse(
                                compte.email(), compte.prenom(), compte.nom(),
                                compte.username(), compte.nouveauMotDePasse());
                    } catch (Exception mailError) {
                        // L'e-mail n'est pas parti : l'ancien mot de passe reste valable.
                        dao.annulerReinitialisation(compte);
                        throw mailError;
                    }
                }
            } catch (Exception ex) {
                error = ex.getMessage() == null || ex.getMessage().isBlank()
                        ? "L'e-mail n'a pas pu être envoyé. Réessayez plus tard."
                        : ex.getMessage();
            }

            String finalError = error;
            Platform.runLater(() -> {
                trigger.setDisable(false);
                trigger.setText("Mot de passe oublié ?");
                if (finalError != null) {
                    Alerts.error("Mot de passe oublié", finalError);
                } else {
                    // Même message que le compte existe ou non, pour ne pas révéler les comptes.
                    MaterialDialog.success("Mot de passe oublié",
                            "Si un compte correspond à cet identifiant, un nouveau mot de passe "
                                    + "vient d'être envoyé à son adresse e-mail.");
                }
            });
        }, "reinitialisation-mot-de-passe");
        worker.setDaemon(true);
        worker.start();
    }
}
