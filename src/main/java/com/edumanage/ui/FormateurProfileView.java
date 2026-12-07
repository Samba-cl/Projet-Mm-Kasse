package com.edumanage.ui;

import com.edumanage.dao.AuthDAO;
import com.edumanage.dao.TrainerDAO;
import com.edumanage.model.Trainer;
import com.edumanage.model.User;
import com.edumanage.service.FormateurDashboardService;
import com.edumanage.util.Alerts;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.Locale;

public class FormateurProfileView {
    private final Stage stage;
    private final User user;
    private final TextField nomField = new TextField();
    private final TextField prenomField = new TextField();
    private final TextField emailField = new TextField();
    private final TextField telephoneField = new TextField();
    private final TextField specialiteField = new TextField();
    private final Label avatar = FormateurLayout.label("", "trainer-avatar");
    private final Label fullName = FormateurLayout.label("", "trainer-section-title");
    private Trainer trainer;

    public FormateurProfileView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        try {
            trainer = new TrainerDAO().findByEmail(user.username());
        } catch (Exception ex) {
            Alerts.error("Mon profil", ex.getMessage());
        }

        VBox page = FormateurLayout.page("Mon profil", "Gérez vos coordonnées et le mot de passe de votre compte.");
        if (trainer == null) {
            page.getChildren().add(FormateurLayout.empty("Aucune fiche formateur associée à ce compte."));
            return FormateurLayout.view(stage, user, page);
        }

        nomField.setText(trainer.nom());
        prenomField.setText(trainer.prenom());
        emailField.setText(trainer.email());
        telephoneField.setText(trainer.telephone());
        specialiteField.setText(trainer.specialite() == null ? "" : trainer.specialite());
        specialiteField.setPromptText("Ex. : Développement Java, Réseaux...");
        updateIdentity();

        VBox identity = FormateurLayout.panel(avatar, fullName, FormateurLayout.label("Formateur", "trainer-badge"));
        identity.getStyleClass().add("trainer-avatar-panel");

        VBox main = new VBox(16, infoCard(), passwordCard());
        HBox.setHgrow(main, Priority.ALWAYS);
        VBox summary = new VBox(16, identity, activityCard());
        summary.setPrefWidth(210);
        summary.setMinWidth(168);
        page.getChildren().add(new HBox(16, main, summary));
        return FormateurLayout.view(stage, user, page);
    }

    private VBox infoCard() {
        HBox name = new HBox(12, field("Prénom", prenomField), field("Nom", nomField));
        Button save = primary("Enregistrer les modifications", this::saveProfile);
        return FormateurLayout.panel(FormateurLayout.label("Informations personnelles", "trainer-section-title"),
                name, field("Adresse e-mail", emailField), field("Téléphone", telephoneField),
                field("Spécialité", specialiteField), save);
    }

    private VBox field(String name, TextField input) {
        Label label = FormateurLayout.label(name, "internal-form-label");
        label.setLabelFor(input);
        VBox field = new VBox(5, label, input);
        field.setMinWidth(0);
        HBox.setHgrow(field, Priority.ALWAYS);
        return field;
    }

    private void updateIdentity() {
        avatar.setText((initial(trainer.prenom()) + initial(trainer.nom())).toUpperCase(Locale.FRENCH));
        fullName.setText(String.join(" ", trainer.prenom() == null ? "" : trainer.prenom(),
                trainer.nom() == null ? "" : trainer.nom()).strip());
    }

    private String initial(String name) {
        return name == null || name.isBlank() ? "" : name.strip().substring(0, 1);
    }

    private void saveProfile() {
        try {
            Trainer updated = new Trainer(trainer.id(), nomField.getText().trim(), prenomField.getText().trim(),
                    emailField.getText().trim(), telephoneField.getText().trim(),
                    specialiteField.getText().trim());
            new TrainerDAO().save(updated);
            trainer = updated;
            updateIdentity();
            Alerts.info("Profil", "Modifications enregistrées.");
        } catch (Exception ex) {
            Alerts.error("Mon profil", ex.getMessage());
        }
    }

    private VBox activityCard() {
        VBox card = FormateurLayout.panel(FormateurLayout.label("Mon activité", "trainer-section-title"));
        try {
            var stats = new FormateurDashboardService().stats(trainer.id());
            for (var stat : stats.entrySet()) {
                Label title = FormateurLayout.label(stat.getKey(), "trainer-caption");
                Label value = FormateurLayout.label(stat.getValue().toString(), "trainer-badge");
                value.setMinWidth(Region.USE_PREF_SIZE);
                Region spacer = new Region();
                HBox.setHgrow(spacer, Priority.ALWAYS);
                HBox row = new HBox(6, title, spacer, value);
                row.setAlignment(Pos.CENTER_LEFT);
                card.getChildren().add(row);
            }
        } catch (Exception ex) {
            card.getChildren().add(FormateurLayout.label("Indicateurs indisponibles.", "trainer-caption"));
        }
        return card;
    }

    private TitledPane passwordCard() {
        PasswordField current = new PasswordField();
        PasswordField replacement = new PasswordField();
        PasswordField confirmation = new PasswordField();
        Button change = primary("Changer le mot de passe", () -> changePassword(current, replacement, confirmation));

        VBox fields = new VBox(12, passwordInput("Mot de passe actuel", current),
                passwordInput("Nouveau mot de passe", replacement),
                passwordInput("Confirmer le nouveau mot de passe", confirmation), change);
        TitledPane card = new TitledPane("Changer mon mot de passe", fields);
        card.getStyleClass().add("trainer-security");
        card.setExpanded(false);
        card.setAnimated(false);
        return card;
    }

    private VBox passwordInput(String title, PasswordField password) {
        TextField revealed = new TextField();
        revealed.textProperty().bindBidirectional(password.textProperty());
        password.setAccessibleText(title);
        revealed.setAccessibleText(title);

        ToggleButton toggle = new ToggleButton("Afficher");
        toggle.getStyleClass().add("trainer-reveal");
        toggle.setAccessibleText("Afficher " + title.toLowerCase(Locale.FRENCH));
        password.visibleProperty().bind(toggle.selectedProperty().not());
        password.managedProperty().bind(password.visibleProperty());
        revealed.visibleProperty().bind(toggle.selectedProperty());
        revealed.managedProperty().bind(revealed.visibleProperty());

        Label label = FormateurLayout.label(title, "internal-form-label");
        label.setLabelFor(password);
        toggle.selectedProperty().addListener((obs, previous, show) -> {
            toggle.setText(show ? "Masquer" : "Afficher");
            toggle.setAccessibleText(toggle.getText() + " " + title.toLowerCase(Locale.FRENCH));
            label.setLabelFor(show ? revealed : password);
        });
        StackPane input = new StackPane(password, revealed);
        HBox.setHgrow(input, Priority.ALWAYS);
        return new VBox(5, label, new HBox(8, input, toggle));
    }

    private void changePassword(PasswordField current, PasswordField replacement, PasswordField confirmation) {
        String newPassword = replacement.getText();
        if (newPassword.isBlank() || newPassword.length() < 8) {
            Alerts.error("Mot de passe", "Le nouveau mot de passe doit contenir au moins 8 caractères.");
            return;
        }
        if (!newPassword.equals(confirmation.getText())) {
            Alerts.error("Mot de passe", "La confirmation ne correspond pas au nouveau mot de passe.");
            return;
        }
        try {
            if (!new AuthDAO().changePassword(user.id(), current.getText(), newPassword)) {
                Alerts.error("Mot de passe", "Mot de passe actuel incorrect.");
                return;
            }
            current.clear();
            replacement.clear();
            confirmation.clear();
            Alerts.info("Mot de passe", "Mot de passe modifié.");
        } catch (Exception ex) {
            Alerts.error("Mot de passe", ex.getMessage());
        }
    }

    private Button primary(String text, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add("internal-form-primary");
        button.setOnAction(event -> action.run());
        return button;
    }
}
