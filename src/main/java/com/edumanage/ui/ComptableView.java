package com.edumanage.ui;

import com.edumanage.dao.ComptableDAO;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

public class ComptableView {

    private final Stage stage;
    private final User user;
    private final ComptableDAO dao = new ComptableDAO();

    private final TableView<User> table = new TableView<>();
    private final TextField search = new TextField();
    private final javafx.collections.ObservableList<User> comptables = FXCollections.observableArrayList();

    public ComptableView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {

        VBox root = new VBox(12);
        root.setPadding(new Insets(18));
        root.setStyle("-fx-background-color:#f5f7fb;");

        // =========================
        // EN-TÊTE
        // =========================

        HBox header = new HBox(10);
        header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Label title = new Label("Gestion des comptables");
        title.setStyle(
            "-fx-font-size:22px;" +
            "-fx-font-weight:bold;"
        );

        header.getChildren().add(title);

        Button add = ActionButtons.primary(new Button("+  Ajouter un comptable"));
        add.setOnAction(e -> addForm());

        // =========================
        // COLONNES DU TABLEAU
        // =========================

        TableColumn<User, String> username =
                new TableColumn<>("Identifiant");

        username.setCellValueFactory(
            c -> new SimpleStringProperty(
                c.getValue().username()
            )
        );

        TableColumn<User, String> nom = new TableColumn<>("Nom");
        nom.setCellValueFactory(c -> new SimpleStringProperty(texte(c.getValue().nom())));

        TableColumn<User, String> prenom = new TableColumn<>("Prénom");
        prenom.setCellValueFactory(c -> new SimpleStringProperty(texte(c.getValue().prenom())));

        TableColumn<User, String> telephone = new TableColumn<>("Téléphone");
        telephone.setCellValueFactory(c -> new SimpleStringProperty(texte(c.getValue().telephone())));

        TableColumn<User, String> role =
                new TableColumn<>("Rôle");

        role.setCellValueFactory(
            c -> new SimpleStringProperty(
                c.getValue().role()
            )
        );

        table.getColumns().setAll(
            nom,
            prenom,
            username,
            telephone,
            role
        );

        table.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) editSelected();
        });

        table.setColumnResizePolicy(
            TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS
        );

        table.setPlaceholder(
            new Label("Aucun comptable enregistré")
        );

        // =========================
        // BOUTONS
        // =========================


        Button edit = ActionButtons.edit(new Button("✎  Modifier"));
        edit.setOnAction(e -> editSelected());

        Button delete = ActionButtons.danger(new Button("✕  Supprimer"));
        delete.setOnAction(e -> deleteSelected());

        // Même disposition que les autres pages : Ajouter · Modifier · Supprimer.
        search.setPromptText("Rechercher par nom, prénom, email ou téléphone...");
        search.textProperty().addListener((obs, oldValue, newValue) -> filtrer());

        HBox actions = new HBox(10, search, add, edit, delete);
        actions.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox.setHgrow(search, Priority.ALWAYS);

        // =========================
        // ASSEMBLAGE
        // =========================

        root.getChildren().addAll(
            header,
            actions,
            table
        );

        VBox.setVgrow(
            table,
            Priority.ALWAYS
        );

        load();

        return root;
    }

    // =====================================================
    // CHARGEMENT DES COMPTABLES
    // =====================================================

    private void load() {

        try {

            comptables.setAll(dao.findAll());
            filtrer();

        } catch (Exception e) {

            Alerts.error(
                "Comptables",
                e.getMessage()
            );
        }
    }

    // =====================================================
    // FORMULAIRE AJOUT COMPTABLE
    // =====================================================

    private void addForm() {

        Dialog<ButtonType> dialog =
                InternalFormLayout.dialog(stage);

        dialog.setTitle(
                "Ajouter un comptable"
        );

        ButtonType save =
                new ButtonType(
                    "Créer",
                    ButtonBar.ButtonData.OK_DONE
                );

        dialog.getDialogPane()
              .getButtonTypes()
              .addAll(
                  save,
                  ButtonType.CANCEL
              );

        // =========================
        // CHAMPS
        // =========================

        TextField nom =
                new TextField();

        nom.setPromptText("Nom");

        TextField prenom =
                new TextField();

        prenom.setPromptText("Prénom");

        TextField email =
                new TextField();

        email.setPromptText(
                "exemple@email.com"
        );

        TextField telephone =
                new TextField();

        telephone.setPromptText(
                "Téléphone"
        );

        // =========================
        // GRILLE
        // =========================

        GridPane grid =
                InternalFormLayout.grid();

        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(
                new Insets(15)
        );

        grid.addRow(
                0,
                new Label("Nom *"),
                nom
        );

        grid.addRow(
                1,
                new Label("Prénom *"),
                prenom
        );

        grid.addRow(
                2,
                new Label("Email *"),
                email
        );

        grid.addRow(
                3,
                new Label("Téléphone *"),
                telephone
        );

        dialog.getDialogPane()
              .setContent(grid);

        // =================================================
        // VALIDATION ET CRÉATION
        // =================================================

        dialog.setResultConverter(button -> {

            if (button != save) {
                return null;
            }

            String nomValue =
                    nom.getText().trim();

            String prenomValue =
                    prenom.getText().trim();

            String emailValue =
                    email.getText().trim();

            String telephoneValue =
                    telephone.getText().trim();

            // =========================
            // VALIDATION CHAMPS VIDES
            // =========================

            if (
                nomValue.isBlank()
                || prenomValue.isBlank()
                || emailValue.isBlank()
                || telephoneValue.isBlank()
            ) {

                Alerts.error(
                    "Validation",
                    "Tous les champs sont obligatoires."
                );

                return null;
            }

            // =========================
            // VALIDATION EMAIL
            // =========================

            if (
                !emailValue.matches(
                    "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$"
                )
            ) {

                Alerts.error(
                    "Validation",
                    "Veuillez saisir une adresse email valide."
                );

                return null;
            }

            // =========================
            // VÉRIFICATION EXISTENCE
            // =========================

            try {

                if (dao.exists(emailValue)) {

                    Alerts.error(
                        "Validation",
                        "Un utilisateur utilisant cet email existe déjà."
                    );

                    return null;
                }

                // =========================
                // CRÉATION
                // =========================

                String motDePasse = dao.create(
                    nomValue,
                    prenomValue,
                    emailValue,
                    telephoneValue
                );

                // Identifiants envoyés par e-mail au comptable.
                EnvoiIdentifiants.envoyer(
                    prenomValue, nomValue, emailValue,
                    "Comptable", motDePasse, "créé"
                );

            } catch (Exception e) {

                Alerts.error(
                    "Création du comptable",
                    e.getMessage()
                );

                return null;
            }

            return button;
        });

        dialog.showAndWait();

        load();
    }

    // =====================================================
    // MODIFICATION
    // =====================================================

    private void editSelected() {

        User selected = table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            Alerts.info("Comptables", "Sélectionnez un comptable à modifier.");
            return;
        }

        Dialog<ButtonType> dialog = InternalFormLayout.dialog(stage);
        dialog.setTitle("Modifier un comptable");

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
        grid.addRow(2, new Label("Email *"), email);
        grid.addRow(3, new Label("Téléphone *"), telephone);
        dialog.getDialogPane().setContent(grid);

        // La fenêtre reste ouverte tant que la saisie n'est pas valide.
        Button saveButton = (Button) dialog.getDialogPane().lookupButton(save);
        saveButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            String nomValue = nom.getText().trim();
            String prenomValue = prenom.getText().trim();
            String emailValue = email.getText().trim();
            String telephoneValue = telephone.getText().trim();

            if (nomValue.isBlank() || prenomValue.isBlank() || emailValue.isBlank() || telephoneValue.isBlank()) {
                Alerts.error("Validation", "Tous les champs sont obligatoires.");
                event.consume();
                return;
            }
            if (!emailValue.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
                Alerts.error("Validation", "Veuillez saisir une adresse email valide.");
                event.consume();
                return;
            }
            try {
                if (dao.existsForOther(emailValue, selected.id())) {
                    Alerts.error("Validation", "Un autre utilisateur utilise déjà cet email.");
                    event.consume();
                    return;
                }
                dao.update(selected.id(), nomValue, prenomValue, emailValue, telephoneValue);
            } catch (Exception e) {
                Alerts.error("Modification du comptable", e.getMessage());
                event.consume();
            }
        });

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == save) {
            MaterialDialog.success("Comptable modifié", "Les informations du comptable ont été enregistrées.");
        }
        load();
    }

    /** Filtre la liste selon la recherche (nom, prénom, identifiant, email ou téléphone). */
    private void filtrer() {
        String t = search.getText() == null ? "" : search.getText().trim().toLowerCase(java.util.Locale.FRENCH);
        if (t.isEmpty()) {
            table.setItems(comptables);
            return;
        }
        table.setItems(comptables.filtered(u -> String.join(" ",
                        texte(u.nom()), texte(u.prenom()), texte(u.username()),
                        texte(u.email()), texte(u.telephone()))
                .toLowerCase(java.util.Locale.FRENCH).contains(t)));
    }

    private String texte(String value) {
        return value == null ? "" : value;
    }

    // =====================================================
    // SUPPRESSION
    // =====================================================

    private void deleteSelected() {

        User selected =
                table.getSelectionModel()
                     .getSelectedItem();

        if (selected == null) {

            Alerts.info(
                "Comptables",
                "Sélectionnez un comptable."
            );

            return;
        }

        if (
            !Alerts.confirm(
                "Suppression",
                "Supprimer le compte « "
                + selected.username()
                + " » ?"
            )
        ) {
            return;
        }

        try {

            dao.delete(
                selected.id()
            );

            load();

        } catch (Exception e) {

            Alerts.error(
                "Suppression",
                e.getMessage()
            );
        }
    }
}