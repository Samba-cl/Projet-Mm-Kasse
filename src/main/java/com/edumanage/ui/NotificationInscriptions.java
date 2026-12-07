package com.edumanage.ui;

import com.edumanage.dao.CandidatureDAO;
import com.edumanage.service.PayTechCandidatureService;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

/**
 * Bannière de notification du parcours d'inscription, affichée en haut des tableaux de bord :
 *  - comptable : candidats PAYEE à transmettre à l'administrateur ;
 *  - administrateur : candidats TRANSMISE dont il faut créer le compte.
 *
 * Le comptage se fait en arrière-plan ; la bannière reste masquée s'il n'y a rien à signaler.
 */
final class NotificationInscriptions {
    private NotificationInscriptions() {}

    /**
     * @param statut          statut de candidature à compter (PAYEE ou TRANSMISE)
     * @param message         texte affiché, "%d" est remplacé par le nombre
     * @param libelleBouton   texte du bouton d'action
     * @param action          ouverture de l'écran correspondant
     * @param verifierPayTech true pour interroger d'abord PayTech (espace comptable)
     * @param utilisateurId   utilisateur connecté (enregistré comme auteur des versements)
     */
    static HBox banniere(String statut, String message, String libelleBouton,
                         Runnable action, boolean verifierPayTech, Integer utilisateurId) {

        Label texte = new Label();
        texte.setWrapText(true);
        texte.setStyle("-fx-font-size:14px;-fx-font-weight:bold;-fx-text-fill:#78350f;");

        Button bouton = new Button(libelleBouton);
        bouton.setStyle("-fx-background-color:#b45309;-fx-text-fill:white;"
                + "-fx-font-weight:bold;-fx-padding:8 14 8 14;-fx-background-radius:6;");
        bouton.setOnAction(e -> action.run());

        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);

        HBox banniere = new HBox(12, new Label("🔔"), texte, espace, bouton);
        banniere.setAlignment(Pos.CENTER_LEFT);
        banniere.setPadding(new Insets(12, 16, 12, 16));
        banniere.setStyle("-fx-background-color:#fef3c7;-fx-border-color:#f59e0b;"
                + "-fx-border-radius:8;-fx-background-radius:8;");
        banniere.setVisible(false);
        banniere.setManaged(false);

        Thread thread = new Thread(() -> {
            try {
                if (verifierPayTech) {
                    try {
                        new PayTechCandidatureService().verifierTous(utilisateurId);
                    } catch (Exception ex) {
                        System.err.println("Vérification PayTech impossible : " + ex.getMessage());
                    }
                }
                int nombre = new CandidatureDAO().compter(statut);
                Platform.runLater(() -> {
                    if (nombre > 0) {
                        texte.setText(String.format(message, nombre));
                        banniere.setVisible(true);
                        banniere.setManaged(true);
                    }
                });
            } catch (Exception ex) {
                System.err.println("Notification des inscriptions indisponible : " + ex.getMessage());
            }
        }, "notification-inscriptions");
        thread.setDaemon(true);
        thread.start();

        return banniere;
    }
}
