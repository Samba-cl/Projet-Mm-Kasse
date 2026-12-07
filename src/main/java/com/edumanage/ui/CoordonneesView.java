package com.edumanage.ui;

import com.edumanage.dao.ParametreDAO;
import com.edumanage.model.User;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Espace administrateur : coordonnées du centre (téléphones, e-mail, adresse, horaires)
 * affichées dans la fenêtre « Contact » de la page d'accueil.
 */
public class CoordonneesView {

    private final Stage stage;
    private final User user;
    private final ParametreDAO dao = new ParametreDAO();

    public CoordonneesView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        VBox page = FormateurLayout.page("Coordonnées du centre",
                "Ces informations s'affichent dans la fenêtre « Contact » de la page d'accueil.");

        Map<String, String> actuel;
        try {
            actuel = dao.all();
        } catch (Exception ex) {
            page.getChildren().add(FormateurLayout.empty("Impossible de charger les coordonnées : " + ex.getMessage()));
            return FormateurLayout.view(stage, user, page);
        }

        // Champs : 4 téléphones, e-mail, adresse, horaires
        Map<String, TextInputControl> champs = new LinkedHashMap<>();
        VBox telephones = new VBox(10);
        HBox ligne = null;
        for (int i = 1; i <= ParametreDAO.NB_TELEPHONES; i++) {
            TextField tel = new TextField(actuel.getOrDefault("contact.telephone." + i, ""));
            tel.setPromptText("Ex : +221 77 123 45 67");
            champs.put("contact.telephone." + i, tel);
            VBox champ = field("Téléphone " + i, tel);
            // Deux téléphones par ligne
            if (i % 2 == 1) {
                ligne = new HBox(12, champ);
                telephones.getChildren().add(ligne);
            } else {
                ligne.getChildren().add(champ);
            }
        }

        TextField email = new TextField(actuel.getOrDefault("contact.email", ""));
        email.setPromptText("Ex : contact@edumanager.sn");
        TextArea adresse = new TextArea(actuel.getOrDefault("contact.adresse", ""));
        adresse.setPromptText("Ex : Rue 10, Point E, Dakar, Sénégal");
        adresse.setPrefRowCount(2);
        adresse.setWrapText(true);
        TextField horaires = new TextField(actuel.getOrDefault("contact.horaires", ""));
        horaires.setPromptText("Ex : Du lundi au vendredi, 8 h – 18 h");
        champs.put("contact.email", email);
        champs.put("contact.adresse", adresse);
        champs.put("contact.horaires", horaires);

        Button enregistrer = ActionButtons.primary(new Button("Enregistrer les coordonnées"));
        enregistrer.setOnAction(e -> {
            String mail = email.getText().trim();
            if (!mail.isEmpty() && !mail.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
                MaterialDialog.warning("E-mail invalide", "Veuillez saisir une adresse e-mail valide, ou laisser le champ vide.");
                return;
            }
            Map<String, String> valeurs = new LinkedHashMap<>();
            champs.forEach((cle, champ) -> valeurs.put(cle, champ.getText()));
            try {
                dao.saveAll(valeurs);
                MaterialDialog.success("Coordonnées enregistrées",
                        "Les visiteurs les verront dans la fenêtre « Contact » de la page d'accueil.");
            } catch (Exception ex) {
                MaterialDialog.error("Coordonnées du centre", ex.getMessage());
            }
        });

        page.getChildren().add(FormateurLayout.panel(
                FormateurLayout.label("Téléphones", "trainer-section-title"),
                FormateurLayout.label("Jusqu'à 4 numéros. Laissez vide un champ inutile : il ne sera pas affiché.", "trainer-caption"),
                telephones));
        page.getChildren().add(FormateurLayout.panel(
                FormateurLayout.label("Adresse et horaires", "trainer-section-title"),
                field("Adresse e-mail", email),
                field("Adresse du centre", adresse),
                field("Horaires d'ouverture", horaires),
                enregistrer));
        return FormateurLayout.view(stage, user, page);
    }

    private VBox field(String name, TextInputControl input) {
        Label label = FormateurLayout.label(name, "internal-form-label");
        label.setLabelFor(input);
        VBox field = new VBox(5, label, input);
        field.setMinWidth(0);
        HBox.setHgrow(field, Priority.ALWAYS);
        return field;
    }
}
