package com.edumanage.ui;

import com.edumanage.dao.CandidatureDAO;
import com.edumanage.dao.FormationDAO;
import com.edumanage.model.Formation;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.sql.SQLException;
import java.util.List;

/** Formulaire public permettant à un visiteur de candidater à une formation. */
public class CandidaturePublicView {
    private final Stage stage;
    private boolean embedded;
    private final TextField nom = new TextField();
    private final TextField prenom = new TextField();
    private final TextField email = new TextField();
    private final TextField telephone = new TextField();
    private final ComboBox<Formation> formation = new ComboBox<>();

    public CandidaturePublicView(Stage stage) {
        this.stage = stage;
    }

    public Parent build() {
        return build(false);
    }

    Parent buildEmbedded() {
        return build(true);
    }

    private Parent build(boolean embedded) {
        this.embedded = embedded;
        nom.setPromptText("Ex. : Diop");
        prenom.setPromptText("Ex. : Aïssatou");
        email.setPromptText("Ex. : nom@exemple.com");
        telephone.setPromptText("Ex. : 77 000 00 00");
        formation.setPromptText("Choisir une formation");

        ColumnConstraints left = new ColumnConstraints();
        left.setPercentWidth(50);
        ColumnConstraints right = new ColumnConstraints();
        right.setPercentWidth(50);
        GridPane fields = new GridPane();
        fields.setHgap(16);
        fields.setVgap(16);
        fields.getColumnConstraints().addAll(left, right);
        fields.addRow(0, PublicFormLayout.field("Nom *", nom), PublicFormLayout.field("Prénom *", prenom));
        fields.addRow(1, PublicFormLayout.field("Adresse e-mail *", email), PublicFormLayout.field("Téléphone *", telephone));
        fields.add(PublicFormLayout.field("Formation souhaitée *", formation), 0, 2, 2, 1);

        Button envoyer = PublicFormLayout.submit("Envoyer ma candidature  →");
        envoyer.setOnAction(e -> envoyerCandidature());
        VBox card = PublicFormLayout.card(640, "Candidater à une formation",
                "Renseignez vos coordonnées et choisissez la formation qui vous intéresse.");
        card.getChildren().addAll(fields,
                PublicFormLayout.label("Les champs marqués d’un * sont obligatoires.", "form-note"), envoyer);

        chargerFormations();
        return embedded ? PublicFormLayout.embedded(card) : PublicFormLayout.page(stage, card);
    }

    private void chargerFormations() {
        try {
            List<Formation> formations = new FormationDAO().search("");
            formation.getItems().setAll(formations);
            if (formations.isEmpty()) {
                formation.setPromptText("Aucune formation disponible");
            }
        } catch (SQLException ex) {
            afficherAlerte(Alert.AlertType.ERROR, "Connexion impossible",
                    "Impossible de charger les formations. Vérifiez la connexion à la base de données.");
        }
    }

    private void envoyerCandidature() {
        String emailValue = email.getText() == null ? "" : email.getText().trim();
        if (nom.getText().isBlank() || prenom.getText().isBlank()
                || emailValue.isBlank() || telephone.getText().isBlank()
                || formation.getValue() == null) {
            afficherAlerte(Alert.AlertType.WARNING, "Formulaire incomplet",
                    "Veuillez renseigner tous les champs et choisir une formation.");
            return;
        }
        if (!emailValue.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            afficherAlerte(Alert.AlertType.WARNING, "Adresse e-mail invalide",
                    "Veuillez saisir une adresse e-mail valide.");
            return;
        }

        try {
            int id = new CandidatureDAO().creer(
                    nom.getText(), prenom.getText(), emailValue,
                    telephone.getText(), formation.getValue().id());
            MaterialDialog.success("Votre demande a bien été enregistrée !",
                    "Votre numéro de candidature est : " + id
                    + "\nLe centre pourra examiner votre demande.");
            nom.clear();
            prenom.clear();
            email.clear();
            telephone.clear();
            formation.getSelectionModel().clearSelection();
            // Formulaire public : retour à l'accueil. Le gestionnaire, lui, reste dans son espace.
            if (!embedded) {
                PublicFormLayout.showHome(stage);
            }
        } catch (IllegalArgumentException ex) {
            afficherAlerte(Alert.AlertType.ERROR, "Envoi impossible", ex.getMessage());
        } catch (SQLException ex) {
            afficherAlerte(Alert.AlertType.ERROR, "Envoi impossible",
                    "La candidature n'a pas pu être enregistrée.\n"
                    + "Vérifiez la structure de la table apprenants et la connexion MySQL.\n\nDétail : "
                    + ex.getMessage());
        }
    }

    private void afficherAlerte(Alert.AlertType type, String titre, String message) {
        switch (type) {
            case ERROR -> MaterialDialog.error(titre, message);
            case WARNING -> MaterialDialog.warning(titre, message);
            default -> MaterialDialog.info(titre, message);
        }
    }

}
