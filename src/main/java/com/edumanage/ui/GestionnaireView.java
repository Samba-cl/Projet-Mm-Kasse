package com.edumanage.ui;

import com.edumanage.dao.GestionnaireDAO;
import com.edumanage.model.User;
import com.edumanage.service.EmailService;
import com.edumanage.util.Alerts;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Espace administrateur : comptes « Gestionnaire des inscriptions et pédagogie ».
 * Mot de passe par défaut : gestion2026, envoyé par e-mail avec l'identifiant.
 */
public class GestionnaireView {

    private static final String FONCTION = "Gestionnaire des inscriptions et pédagogie";

    private final Stage stage;
    private final User user;
    private final GestionnaireDAO dao = new GestionnaireDAO();
    private final TableView<User> table = new TableView<>();
    private final TextField search = new TextField();
    private final javafx.collections.ObservableList<User> gestionnaires = FXCollections.observableArrayList();

    public GestionnaireView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        VBox root = new VBox(12);
        root.setPadding(new Insets(18));
        root.setStyle("-fx-background-color:#f5f7fb;");

        Label title = new Label("Gestionnaires des inscriptions et pédagogie");
        title.setStyle("-fx-font-size:22px;-fx-font-weight:bold;");

        HBox header = new HBox(10, title);
        header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Button add = ActionButtons.primary(new Button("+  Ajouter un gestionnaire"));
        add.setOnAction(e -> addForm());

        Label info = new Label("Le gestionnaire reçoit par e-mail son identifiant et un mot de passe "
                + "provisoire. Il valide les candidatures et fixe le prix des formations.");
        info.setWrapText(true);
        info.setStyle("-fx-text-fill:#64748b;");

        TableColumn<User, String> nom = new TableColumn<>("Nom");
        nom.setCellValueFactory(c -> new SimpleStringProperty(
                (c.getValue().prenom() == null ? "" : c.getValue().prenom() + " ")
                        + (c.getValue().nom() == null ? "" : c.getValue().nom())));

        TableColumn<User, String> identifiant = new TableColumn<>("Identifiant (e-mail)");
        identifiant.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().username()));

        TableColumn<User, String> telephone = new TableColumn<>("Téléphone");
        telephone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().telephone()));

        table.getColumns().setAll(java.util.List.of(nom, identifiant, telephone));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(new Label("Aucun gestionnaire enregistré"));


        table.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) editSelected();
        });

        Button edit = ActionButtons.edit(new Button("✎  Modifier"));
        edit.setOnAction(e -> editSelected());

        Button delete = ActionButtons.danger(new Button("✕  Supprimer"));
        delete.setOnAction(e -> deleteSelected());

        search.setPromptText("Rechercher par nom, e-mail ou téléphone...");
        search.textProperty().addListener((obs, oldValue, newValue) -> filtrer());

        // Même disposition que les autres pages : Recherche · Ajouter · Modifier · Supprimer.
        HBox actions = new HBox(10, search, add, edit, delete);
        actions.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox.setHgrow(search, Priority.ALWAYS);

        root.getChildren().addAll(header, info, actions, table);
        VBox.setVgrow(table, Priority.ALWAYS);

        load();
        return root;
    }

    private void load() {
        try {
            gestionnaires.setAll(dao.findAll());
            filtrer();
        } catch (Exception e) {
            Alerts.error("Gestionnaires", e.getMessage());
        }
    }

    private void addForm() {
        Dialog<ButtonType> dialog = InternalFormLayout.dialog(stage);
        dialog.setTitle("Ajouter un gestionnaire des inscriptions et pédagogie");

        ButtonType save = new ButtonType("Créer et envoyer", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);

        TextField nom = new TextField();
        nom.setPromptText("Nom");
        TextField prenom = new TextField();
        prenom.setPromptText("Prénom");
        TextField email = new TextField();
        email.setPromptText("exemple@email.com");
        TextField telephone = new TextField();
        telephone.setPromptText("Téléphone");

        GridPane grid = InternalFormLayout.grid();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(15));
        grid.addRow(0, new Label("Nom *"), nom);
        grid.addRow(1, new Label("Prénom *"), prenom);
        grid.addRow(2, new Label("E-mail *"), email);
        grid.addRow(3, new Label("Téléphone *"), telephone);
        grid.add(new Label("Mot de passe par défaut : gestion2026 (envoyé à cette adresse avec l'identifiant)."), 0, 4, 2, 1);
        dialog.getDialogPane().setContent(grid);

        // La validation garde la fenêtre ouverte en cas d'erreur de saisie.
        dialog.getDialogPane().lookupButton(save).addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
            String n = nom.getText().trim();
            String p = prenom.getText().trim();
            String m = email.getText().trim();
            String t = telephone.getText().trim();

            if (n.isBlank() || p.isBlank() || m.isBlank() || t.isBlank()) {
                Alerts.error("Validation", "Tous les champs sont obligatoires.");
                ev.consume();
                return;
            }
            if (!m.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
                Alerts.error("Validation", "Veuillez saisir une adresse e-mail valide.");
                ev.consume();
                return;
            }

            try {
                String motDePasse = dao.create(n, p, m, t);
                load();
                EnvoiIdentifiants.envoyer(p, n, m, FONCTION, motDePasse, "créé");
            } catch (IllegalArgumentException ex) {
                Alerts.error("Validation", ex.getMessage());
                ev.consume();
            } catch (Exception ex) {
                Alerts.error("Création du gestionnaire", ex.getMessage());
                ev.consume();
            }
        });

        dialog.showAndWait();
    }

    /** Filtre la liste selon la recherche (nom, prénom, e-mail ou téléphone). */
    private void filtrer() {
        String t = search.getText() == null ? "" : search.getText().trim().toLowerCase(java.util.Locale.FRENCH);
        if (t.isEmpty()) {
            table.setItems(gestionnaires);
            return;
        }
        table.setItems(gestionnaires.filtered(u -> String.join(" ",
                        texte(u.nom()), texte(u.prenom()), texte(u.username()),
                        texte(u.email()), texte(u.telephone()))
                .toLowerCase(java.util.Locale.FRENCH).contains(t)));
    }

    private void editSelected() {
        User selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Alerts.info("Gestionnaires", "Sélectionnez un gestionnaire à modifier.");
            return;
        }

        Dialog<ButtonType> dialog = InternalFormLayout.dialog(stage);
        dialog.setTitle("Modifier un gestionnaire");

        ButtonType save = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);

        TextField nom = new TextField(texte(selected.nom()));
        TextField prenom = new TextField(texte(selected.prenom()));
        TextField email = new TextField(texte(selected.email() != null ? selected.email() : selected.username()));
        TextField telephone = new TextField(texte(selected.telephone()));

        GridPane grid = InternalFormLayout.grid();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(15));
        grid.addRow(0, new Label("Nom *"), nom);
        grid.addRow(1, new Label("Prénom *"), prenom);
        grid.addRow(2, new Label("E-mail *"), email);
        grid.addRow(3, new Label("Téléphone *"), telephone);
        dialog.getDialogPane().setContent(grid);

        // La validation garde la fenêtre ouverte en cas d'erreur de saisie.
        dialog.getDialogPane().lookupButton(save).addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
            String n = nom.getText().trim();
            String p = prenom.getText().trim();
            String m = email.getText().trim();
            String t = telephone.getText().trim();

            if (n.isBlank() || p.isBlank() || m.isBlank() || t.isBlank()) {
                Alerts.error("Validation", "Tous les champs sont obligatoires.");
                ev.consume();
                return;
            }
            if (!m.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
                Alerts.error("Validation", "Veuillez saisir une adresse e-mail valide.");
                ev.consume();
                return;
            }
            try {
                if (dao.existsForOther(m, selected.id())) {
                    Alerts.error("Validation", "Un autre utilisateur utilise déjà cet e-mail.");
                    ev.consume();
                    return;
                }
                dao.update(selected.id(), n, p, m, t);
            } catch (Exception ex) {
                Alerts.error("Modification du gestionnaire", ex.getMessage());
                ev.consume();
            }
        });

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == save) {
            MaterialDialog.success("Gestionnaire modifié", "Les informations du gestionnaire ont été enregistrées.");
        }
        load();
    }

    private String texte(String value) {
        return value == null ? "" : value;
    }

    private void deleteSelected() {
        User selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Alerts.info("Gestionnaires", "Sélectionnez un gestionnaire.");
            return;
        }
        if (!Alerts.confirm("Suppression", "Supprimer le compte « " + selected.username() + " » ?")) {
            return;
        }
        try {
            dao.delete(selected.id());
            load();
        } catch (Exception e) {
            Alerts.error("Suppression", e.getMessage());
        }
    }
}
