package com.edumanage.ui;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

import com.edumanage.config.Database;
import com.edumanage.dao.CohortDAO;
import com.edumanage.dao.FormationDAO;
import com.edumanage.dao.TrainerDAO;
import com.edumanage.model.Cohort;
import com.edumanage.model.Formation;
import com.edumanage.model.Trainer;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;

public class CohortView {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/uuuu");
    private final Stage stage;
    private final User user;
    private final CohortDAO dao = new CohortDAO();
    private final FormationDAO formationDAO = new FormationDAO();
    private final TrainerDAO trainerDAO = new TrainerDAO();

    private final TableView<CohortRow> table = new TableView<>();
    private final TextField search = new TextField();

    public CohortView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        Button add = new Button("+ Ajouter une cohorte");
        Button details = new Button("Voir la cohorte");
        Button edit = new Button("Modifier");
        Button delete = new Button("Supprimer");
        delete.getStyleClass().add("catalog-danger");
        search.setPromptText("Rechercher une cohorte...");

        var name = stringCol("Cohorte", CohortRow::nom, 175);
        name.getStyleClass().add("catalog-key-column");
        var formation = stringCol("Formation", CohortRow::formation, 180);
        var trainer = stringCol("Formateur", CohortRow::trainer, 160);
        var start = stringCol("Début", CohortRow::dateDebut, 112);
        var end = stringCol("Fin", CohortRow::dateFin, 112);
        DataListLayout.format(formation, value -> value, true);
        DataListLayout.format(start, CohortView::formatDate, false);
        DataListLayout.format(end, CohortView::formatDate, false);
        start.setMinWidth(88);
        end.setMinWidth(88);
        table.getColumns().setAll(List.of(name, formation, trainer, start, end));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);

        search.textProperty().addListener((obs, oldValue, newValue) -> load());
        add.setOnAction(e -> openForm(null));
        details.setOnAction(e -> openDetails());
        edit.setOnAction(e -> editSelected());
        delete.setOnAction(e -> deleteSelected());
        table.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2 && !details.isDisabled()) openDetails();
        });

        Parent root = DataListLayout.catalog(stage, user, "Cohortes", table, search, add, details, edit, delete);
        load();
        return root;
    }

    private TableColumn<CohortRow, String> stringCol(
            String title, java.util.function.Function<CohortRow, String> getter, double width) {
        TableColumn<CohortRow, String> col = new TableColumn<>(title);
        col.setCellValueFactory(x ->
            new javafx.beans.property.SimpleStringProperty(getter.apply(x.getValue())));
        col.setPrefWidth(width);
        DataListLayout.format(col, value -> value, false);
        return col;
    }

    private static String formatDate(String value) {
        if (value.isBlank()) return "—";
        try {
            return LocalDate.parse(value).format(DATE_FORMAT);
        } catch (DateTimeParseException ex) {
            return value;
        }
    }

    private void load() {
        try {
            List<Cohort> cohorts = dao.search(search.getText());
            var rows = FXCollections.<CohortRow>observableArrayList();

            for (Cohort c : cohorts) {
                String formation = formationName(c.formationId());
                String trainer = trainerName(c.trainerId());
                rows.add(new CohortRow(
                    c.id(), c.nom(), c.formationId(), c.trainerId(),
                    formation, trainer, c.dateDebut(), c.dateFin()
                ));
            }
            table.getItems().setAll(rows);
            table.sort();
        } catch (Exception ex) {
            Alerts.error("Cohortes", ex.getMessage());
        }
    }

    private String formationName(int id) throws Exception {
        String sql = "SELECT nom FROM formations WHERE id=?";
        try (var c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, id);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? r.getString(1) : "Formation inconnue";
            }
        }
    }

    private String trainerName(int id) throws Exception {
        String sql = "SELECT CONCAT(prenom,' ',nom) FROM formateurs WHERE id=?";
        try (var c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, id);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? r.getString(1) : "Formateur inconnu";
            }
        }
    }

    private void openForm(CohortRow old) {
        Dialog<ButtonType> dialog = InternalFormLayout.dialog(stage);
        dialog.setTitle(old == null ? "Ajouter une cohorte" : "Modifier une cohorte");

        ButtonType save = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);

        TextField nom = new TextField();
        nom.setPromptText("Ex : JAVA-2026-01");

        ComboBox<Formation> formation = new ComboBox<>();
        ComboBox<Trainer> trainer = new ComboBox<>();
        DatePicker debut = new DatePicker();
        DatePicker fin = new DatePicker();

        try {
            formation.setItems(FXCollections.observableArrayList(formationDAO.search("")));
            trainer.setItems(FXCollections.observableArrayList(trainerDAO.findAll("")));
        } catch (Exception ex) {
            Alerts.error("Chargement", "Impossible de charger les formations/formateurs : " + ex.getMessage());
            return;
        }

        if (old != null) {
            formation.getItems().stream()
                .filter(f -> f.id() == old.formationId())
                .findFirst().ifPresent(formation::setValue);

            trainer.getItems().stream()
                .filter(t -> t.id() == old.trainerId())
                .findFirst().ifPresent(trainer::setValue);

            nom.setText(old.nom());
            debut.setValue(java.time.LocalDate.parse(old.dateDebut()));
            fin.setValue(java.time.LocalDate.parse(old.dateFin()));
        }

        GridPane form = InternalFormLayout.grid();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(15));

        form.addRow(0, new Label("Nom *"), nom);
        form.addRow(1, new Label("Formation *"), formation);
        form.addRow(2, new Label("Formateur *"), trainer);
        form.addRow(3, new Label("Date de début *"), debut);
        form.addRow(4, new Label("Date de fin *"), fin);

        dialog.getDialogPane().setContent(form);

        dialog.setResultConverter(button -> {
            if (button != save) return null;

            String n = nom.getText().trim();

            if (n.isEmpty()) {
                Alerts.error("Validation", "Le nom de la cohorte est obligatoire.");
                return null;
            }
            if (formation.getValue() == null) {
                Alerts.error("Validation", "Sélectionnez une formation.");
                return null;
            }
            if (trainer.getValue() == null) {
                Alerts.error("Validation", "Sélectionnez un formateur.");
                return null;
            }
            if (debut.getValue() == null || fin.getValue() == null) {
                Alerts.error("Validation", "Les deux dates sont obligatoires.");
                return null;
            }
            if (fin.getValue().isBefore(debut.getValue())) {
                Alerts.error("Validation", "La date de fin doit être après la date de début.");
                return null;
            }

            try {
                dao.save(new Cohort(
                    old == null ? 0 : old.id(),
                    n,
                    formation.getValue().id(),
                    trainer.getValue().id(),
                    debut.getValue().toString(),
                    fin.getValue().toString()
                ));
                Alerts.info("Cohorte", "Cohorte enregistrée avec succès.");
            } catch (java.sql.SQLIntegrityConstraintViolationException ex) {
                Alerts.error("Validation", "Le nom de la cohorte existe déjà.");
                return null;
            } catch (Exception ex) {
                Alerts.error("Cohorte", ex.getMessage());
                return null;
            }
            return button;
        });

        dialog.showAndWait();
        load();
    }

    private void editSelected() {
        CohortRow row = table.getSelectionModel().getSelectedItem();
        if (row == null) {
            Alerts.info("Cohorte", "Sélectionnez une cohorte.");
            return;
        }
        openForm(row);
    }

    private void deleteSelected() {
        CohortRow row = table.getSelectionModel().getSelectedItem();
        if (row == null) {
            Alerts.info("Cohorte", "Sélectionnez une cohorte.");
            return;
        }

        if (!Alerts.confirm("Suppression", "Supprimer la cohorte « " + row.nom() + " » ?")) return;

        try {
            dao.delete(row.id());
            load();
        } catch (java.sql.SQLIntegrityConstraintViolationException ex) {
            Alerts.error("Suppression",
                "Cette cohorte possède des apprenants ou des sessions. " +
                "Supprimez d'abord les éléments qui en dépendent.");
        } catch (Exception ex) {
            Alerts.error("Suppression", ex.getMessage());
        }
    }

    private void openDetails() {

    CohortRow row =
            table.getSelectionModel()
                    .getSelectedItem();

    if (row == null) {
        Alerts.info(
                "Cohorte",
                "Sélectionnez une cohorte."
        );
        return;
    }

    try {

        Cohort cohort =
                dao.search("")
                        .stream()
                        .filter(c -> c.id() == row.id())
                        .findFirst()
                        .orElse(null);

        if (cohort == null) {
            Alerts.error(
                    "Cohorte",
                    "Impossible de retrouver cette cohorte."
            );
            return;
        }

        DashboardNavigation.showCohortDetails(stage, user, cohort);

    } catch (Exception ex) {

        Alerts.error(
                "Cohorte",
                ex.getMessage()
        );
    }
}

    public record CohortRow(
        int id, String nom, int formationId, int trainerId,
        String formation, String trainer, String dateDebut, String dateFin) {}
}
