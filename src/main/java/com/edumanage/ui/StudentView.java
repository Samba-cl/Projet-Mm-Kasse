package com.edumanage.ui;

import com.edumanage.config.Database;
import com.edumanage.dao.CohortDAO;
import com.edumanage.dao.StudentDAO;
import com.edumanage.model.Cohort;
import com.edumanage.model.Student;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;

public class StudentView {
    private final Stage stage;
    private final User user;
    private final StudentDAO dao = new StudentDAO();
    private final CohortDAO cohortDAO = new CohortDAO();

    private final TableView<StudentRow> table = new TableView<>();
    private final TextField search = new TextField();

    public StudentView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        VBox root = new VBox(12);
        root.setPadding(new Insets(15));
        root.setStyle("-fx-background-color:#f5f7fb;");

        HBox header = new HBox(10);
        header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Label title = new Label("Gestion des apprenants");
        title.setStyle("-fx-font-size:22px;-fx-font-weight:bold;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Boutons « pilule » communs à toute l'application (voir ActionButtons).
        Button add = ActionButtons.primary(new Button("+  Ajouter un apprenant"));
        add.setOnAction(e -> openForm(null));

        header.getChildren().addAll(title, spacer);

        search.setPromptText("Rechercher matricule, nom, prénom ou email...");

        Button edit = ActionButtons.edit(new Button("✎  Modifier"));
        Button delete = ActionButtons.danger(new Button("✕  Supprimer"));

        HBox toolbar = new HBox(10, search, add, edit, delete);
        toolbar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox.setHgrow(search, Priority.ALWAYS);

        table.getColumns().addAll(
            col("Matricule", StudentRow::matricule),
            col("Nom", StudentRow::nom),
            col("Prénom", StudentRow::prenom),
            col("Email", StudentRow::email),
            col("Téléphone", StudentRow::telephone),
            col("Cohorte", StudentRow::cohort)
        );
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(new Label("Aucun apprenant enregistré"));

        search.textProperty().addListener((obs, oldValue, newValue) -> load());
        edit.setOnAction(e -> editSelected());
        delete.setOnAction(e -> deleteSelected());

        table.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) editSelected();
        });

        load();
        root.getChildren().addAll(header, toolbar, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        return root;
    }

    private TableColumn<StudentRow, String> col(
            String title, java.util.function.Function<StudentRow, String> getter) {
        TableColumn<StudentRow, String> c = new TableColumn<>(title);
        c.setCellValueFactory(x ->
                new javafx.beans.property.SimpleStringProperty(getter.apply(x.getValue())));
        return c;
    }

    private void load() {
        try {
            List<Student> students = dao.search(search.getText());
            var rows = FXCollections.<StudentRow>observableArrayList();

            for (Student s : students) {
                rows.add(new StudentRow(
                        s.id(), s.matricule(), s.nom(), s.prenom(),
                        s.email() == null ? "" : s.email(),
                        s.telephone(), s.cohortId(), cohortName(s.cohortId())
                ));
            }

            table.setItems(rows);
        } catch (Exception ex) {
            Alerts.error("Apprenants", ex.getMessage());
        }
    }

    private String cohortName(int id) throws Exception {
        String sql = "SELECT nom FROM cohortes WHERE id=?";
        try (var c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, id);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? r.getString(1) : "Cohorte inconnue";
            }
        }
    }

    private void openForm(StudentRow old) {
        Dialog<ButtonType> dialog = InternalFormLayout.dialog(stage);
        dialog.setTitle(old == null ? "Ajouter un apprenant" : "Modifier un apprenant");

        ButtonType save = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);

        TextField matricule = new TextField();
        TextField nom = new TextField();
        TextField prenom = new TextField();
        TextField email = new TextField();
        TextField telephone = new TextField();
        ComboBox<Cohort> cohort = new ComboBox<>();

        matricule.setPromptText("Ex : APP-2026-001");
        nom.setPromptText("Nom");
        prenom.setPromptText("Prénom");
        email.setPromptText("exemple@email.com");
        telephone.setPromptText("Téléphone");

        try {
            cohort.setItems(FXCollections.observableArrayList(cohortDAO.search("")));
        } catch (Exception ex) {
            Alerts.error("Chargement",
                    "Impossible de charger les cohortes : " + ex.getMessage());
            return;
        }

        if (cohort.getItems().isEmpty()) {
            Alerts.error("Apprenants",
                    "Aucune cohorte n'existe encore. Créez d'abord une cohorte.");
            return;
        }

        if (old != null) {
            matricule.setText(old.matricule());
            nom.setText(old.nom());
            prenom.setText(old.prenom());
            email.setText(old.email());
            telephone.setText(old.telephone());

            cohort.getItems().stream()
                    .filter(c -> c.id() == old.cohortId())
                    .findFirst()
                    .ifPresent(cohort::setValue);
        }

        GridPane form = InternalFormLayout.grid();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(15));

        form.addRow(0, new Label("Matricule *"), matricule);
        form.addRow(1, new Label("Nom *"), nom);
        form.addRow(2, new Label("Prénom *"), prenom);
        form.addRow(3, new Label("Email *"), email);
        form.addRow(4, new Label("Téléphone *"), telephone);
        form.addRow(5, new Label("Cohorte *"), cohort);

        dialog.getDialogPane().setContent(form);

        Node saveButton = dialog.getDialogPane().lookupButton(save);
        saveButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            String mat = matricule.getText().trim();
            String n = nom.getText().trim();
            String p = prenom.getText().trim();
            String em = email.getText().trim();
            String tel = telephone.getText().trim();

            if (mat.isEmpty() || n.isEmpty() || p.isEmpty() || em.isEmpty() || tel.isEmpty()) {
                Alerts.error("Validation",
                        "Les champs Matricule, Nom, Prénom, Email et Téléphone sont obligatoires. "
                        + "L'e-mail sert d'identifiant : les identifiants de connexion y sont envoyés.");
                event.consume();
                return;
            }

            if (cohort.getValue() == null) {
                Alerts.error("Validation", "Sélectionnez une cohorte.");
                event.consume();
                return;
            }

            if (!em.isEmpty() &&
                    !em.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
                Alerts.error("Validation", "Veuillez saisir une adresse email valide.");
                event.consume();
                return;
            }

            if (tel.length() < 8) {
                Alerts.error("Validation",
                        "Le numéro de téléphone doit contenir au moins 8 caractères.");
                event.consume();
                return;
            }

            try {
                String motDePasse = dao.save(new Student(
                        old == null ? 0 : old.id(),
                        mat, n, p,
                        em.isEmpty() ? null : em,
                        tel,
                        cohort.getValue().id()
                ));
                if (motDePasse != null) {
                    EnvoiIdentifiants.envoyer(p, n, em, "Apprenant", motDePasse, "créé");
                }
            } catch (java.sql.SQLIntegrityConstraintViolationException ex) {
                String msg = ex.getMessage() == null ? "" : ex.getMessage().toLowerCase();

                if (msg.contains("matricule")) {
                    Alerts.error("Validation", "Ce matricule existe déjà.");
                } else if (msg.contains("email")) {
                    Alerts.error("Validation", "Cet email existe déjà.");
                } else {
                    Alerts.error("Validation",
                            "Impossible d'enregistrer : une donnée existe déjà ou est invalide.");
                }
                event.consume();
            } catch (Exception ex) {
                Alerts.error("Apprenant", ex.getMessage());
                event.consume();
            }
        });

        dialog.showAndWait();
        load();
    }

    private void editSelected() {
        StudentRow row = table.getSelectionModel().getSelectedItem();
        if (row == null) {
            Alerts.info("Apprenant", "Sélectionnez un apprenant.");
            return;
        }
        openForm(row);
    }

    private void deleteSelected() {
        StudentRow row = table.getSelectionModel().getSelectedItem();
        if (row == null) {
            Alerts.info("Apprenant", "Sélectionnez un apprenant.");
            return;
        }

        if (!Alerts.confirm("Suppression",
                "Supprimer « " + row.prenom() + " " + row.nom() + " » ?")) {
            return;
        }

        try {
            dao.delete(row.id());
            load();
            Alerts.info("Apprenant", "Apprenant supprimé.");
        } catch (java.sql.SQLIntegrityConstraintViolationException ex) {
            Alerts.error("Suppression",
                    "Cet apprenant possède des données liées et ne peut pas être supprimé.");
        } catch (Exception ex) {
            Alerts.error("Suppression", ex.getMessage());
        }
    }

    public record StudentRow(
            int id, String matricule, String nom, String prenom,
            String email, String telephone, int cohortId, String cohort) {}
}
