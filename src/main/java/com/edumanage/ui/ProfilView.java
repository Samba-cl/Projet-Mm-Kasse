package com.edumanage.ui;

import com.edumanage.config.Database;
import com.edumanage.dao.AuthDAO;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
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

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * « Mon profil » commun au personnel (comptable, administrateur, gestionnaire),
 * sur le même modèle que le profil formateur : coordonnées modifiables
 * (e-mail, téléphone), changement de mot de passe, carte d'identité
 * et résumé de l'activité adapté au rôle.
 */
public class ProfilView {

    private final Stage stage;
    private final User user;
    private final TextField nomField = new TextField();
    private final TextField prenomField = new TextField();
    private final TextField emailField = new TextField();
    private final TextField telephoneField = new TextField();
    private final Label avatar = FormateurLayout.label("", "trainer-avatar");
    private final Label fullName = FormateurLayout.label("", "trainer-section-title");

    public ProfilView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Scene build() {
        return new Scene(buildContent(), 1100, 700);
    }

    Parent buildContent() {
        VBox page = FormateurLayout.page("Mon profil", "Gérez vos coordonnées et le mot de passe de votre compte.");

        nomField.setText(texte(user.nom()));
        prenomField.setText(texte(user.prenom()));
        emailField.setText(texte(user.email()));
        telephoneField.setText(texte(user.telephone()));
        updateIdentity(user.prenom(), user.nom());

        // Le nom et le prénom sont affichés mais ne sont pas modifiables depuis le profil.
        for (TextField lectureSeule : new TextField[]{nomField, prenomField}) {
            lectureSeule.setEditable(false);
            lectureSeule.setFocusTraversable(false);
            lectureSeule.setStyle("-fx-opacity:0.75;-fx-background-color:#f1eef8;");
        }

        VBox identity = FormateurLayout.panel(avatar, fullName, FormateurLayout.label(libelleRole(), "trainer-badge"));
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
                name, field("Adresse e-mail", emailField), field("Téléphone", telephoneField), save);
    }

    private VBox field(String name, TextField input) {
        Label label = FormateurLayout.label(name, "internal-form-label");
        label.setLabelFor(input);
        VBox field = new VBox(5, label, input);
        field.setMinWidth(0);
        HBox.setHgrow(field, Priority.ALWAYS);
        return field;
    }

    private void updateIdentity(String prenom, String nom) {
        avatar.setText((initial(prenom) + initial(nom)).toUpperCase(Locale.FRENCH));
        fullName.setText(String.join(" ", texte(prenom), texte(nom)).strip());
    }

    private String initial(String name) {
        return name == null || name.isBlank() ? "" : name.strip().substring(0, 1);
    }

    private String texte(String value) {
        return value == null ? "" : value;
    }

    private void saveProfile() {
        String email = emailField.getText().trim();
        String telephone = telephoneField.getText().trim();

        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            Alerts.error("Mon profil", "Veuillez saisir une adresse e-mail valide.");
            return;
        }
        if (telephone.isBlank()) {
            Alerts.error("Mon profil", "Veuillez renseigner votre numéro de téléphone.");
            return;
        }

        String sql = """
                UPDATE utilisateurs
                SET email = ?, telephone = ?
                WHERE id = ? AND actif = TRUE
                """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, telephone);
            ps.setInt(3, user.id());
            if (ps.executeUpdate() == 1) {
                Alerts.info("Profil", "Modifications enregistrées.");
            } else {
                Alerts.error("Mon profil", "Aucune modification n'a été enregistrée.");
            }
        } catch (Exception ex) {
            String message = ex.getMessage() != null && ex.getMessage().toLowerCase(Locale.ROOT).contains("duplicate")
                    ? "Cette adresse e-mail est déjà utilisée par un autre compte."
                    : ex.getMessage();
            Alerts.error("Mon profil", message);
        }
    }

    private VBox activityCard() {
        VBox card = FormateurLayout.panel(FormateurLayout.label("Mon activité", "trainer-section-title"));
        try {
            for (var stat : activite().entrySet()) {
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

    /** Indicateurs adaptés au rôle de l'utilisateur connecté (libellé → requête de comptage). */
    private Map<String, Integer> activite() throws Exception {
        Map<String, String> requetes = new LinkedHashMap<>();
        switch (role()) {
            case "COMPTABLE" -> {
                requetes.put("Paiements", "SELECT COUNT(*) FROM paiements WHERE type_paiement IN ('INSCRIPTION','SCOLARITE')");
                requetes.put("À transmettre", "SELECT COUNT(*) FROM apprenants WHERE statut_inscription = 'PAYEE'");
                requetes.put("Transmis", "SELECT COUNT(*) FROM apprenants WHERE statut_inscription = 'TRANSMISE'");
            }
            case "GESTIONNAIRE_INSCRIPTIONS", "DIRECTEUR_PEDAGOGIQUE" -> {
                requetes.put("Candidatures en attente", "SELECT COUNT(*) FROM apprenants WHERE statut_inscription = 'EN_ATTENTE'");
                requetes.put("Candidatures validées", "SELECT COUNT(*) FROM apprenants WHERE statut_inscription = 'VALIDEE'");
                requetes.put("Cohortes", "SELECT COUNT(*) FROM cohortes");
            }
            default -> {
                requetes.put("Apprenants", "SELECT COUNT(*) FROM apprenants WHERE cohort_id IS NOT NULL");
                requetes.put("Formateurs", "SELECT COUNT(*) FROM formateurs");
                requetes.put("Inscriptions à finaliser", "SELECT COUNT(*) FROM apprenants WHERE statut_inscription = 'TRANSMISE'");
            }
        }
        Map<String, Integer> stats = new LinkedHashMap<>();
        try (Connection c = Database.getConnection()) {
            for (var requete : requetes.entrySet()) {
                try (PreparedStatement ps = c.prepareStatement(requete.getValue());
                     ResultSet rs = ps.executeQuery()) {
                    stats.put(requete.getKey(), rs.next() ? rs.getInt(1) : 0);
                }
            }
        }
        return stats;
    }

    private String role() {
        return user.role() == null ? "" : user.role().trim().toUpperCase(Locale.ROOT);
    }

    /** Libellé du rôle affiché dans le badge. */
    private String libelleRole() {
        return switch (role()) {
            case "COMPTABLE" -> "Comptable";
            case "ADMINISTRATEUR", "ADMIN" -> "Administrateur";
            case "GESTIONNAIRE_INSCRIPTIONS" -> "Gestionnaire des inscriptions";
            case "DIRECTEUR_PEDAGOGIQUE" -> "Directeur pédagogique";
            case "FORMATEUR" -> "Formateur";
            default -> user.role() == null ? "" : user.role();
        };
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
