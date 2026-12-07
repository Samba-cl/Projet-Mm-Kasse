package com.edumanage.ui;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

import com.edumanage.config.Database;
import com.edumanage.dao.SubjectDAO;
import com.edumanage.dao.TrainerDAO;
import com.edumanage.model.Cohort;
import com.edumanage.model.Subject;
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
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class CohortDetailsView {

    private final Stage stage;
    private final User user;
    private final Cohort cohort;

    private final SubjectDAO subjectDAO = new SubjectDAO();
    private final TrainerDAO trainerDAO = new TrainerDAO();

    private final TableView<SubjectRow> table = new TableView<>();

    public CohortDetailsView(
            Stage stage,
            User user,
            Cohort cohort
    ) {
        this.stage = stage;
        this.user = user;
        this.cohort = cohort;
    }

    public Parent build() {

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color:#fcfbff;");

        // =====================================================
        // HEADER
        // =====================================================

        HBox header = new HBox(12);
        header.setPadding(new Insets(15));

        Button back = new Button("← Retour aux cohortes");

        back.setOnAction(e -> DashboardNavigation.showCohorts(stage, user));

        Label title = new Label(cohort.nom());
        title.setStyle(
                "-fx-font-size:24px;" +
                "-fx-font-weight:bold;"
        );

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        header.getChildren().addAll(
                back,
                title,
                spacer
        );

        root.setTop(header);

        // =====================================================
        // INFORMATIONS COHORTE
        // =====================================================

        VBox content = new VBox(15);
        content.setPadding(new Insets(15));

        GridPane info = new GridPane();
        info.setHgap(25);
        info.setVgap(10);

        Label formation = new Label();
        Label trainer = new Label();

        try {

            formation.setText(
                    getFormationName(cohort.formationId())
            );

            trainer.setText(
                    getTrainerName(cohort.trainerId())
            );

        } catch (Exception ex) {

            formation.setText("Inconnue");
            trainer.setText("Inconnu");
        }

        addInfo(info, 0, "Formation :", formation);
        addInfo(info, 1, "Formateur principal :", trainer);
        addInfo(info, 2, "Date de début :", new Label(cohort.dateDebut()));
        addInfo(info, 3, "Date de fin :", new Label(cohort.dateFin()));

        TitledPane details = new TitledPane(
                "INFORMATIONS DE LA COHORTE",
                info
        );

        details.setExpanded(true);

        // =====================================================
        // MATIERES
        // =====================================================

        Label matieresTitle =
                new Label("MATIÈRES DE " + cohort.nom());

        matieresTitle.setStyle(
                "-fx-font-size:18px;" +
                "-fx-font-weight:bold;"
        );

        Button add = new Button("+ Ajouter une matière");

        add.setStyle(
                "-fx-background-color:#5141ad;" +
                "-fx-text-fill:white;" +
                "-fx-font-weight:bold;"
        );

        Button edit = new Button("✏ Modifier");
        Button delete = new Button("🗑 Supprimer");

        HBox toolbar = new HBox(
                8,
                matieresTitle,
                new Region(),
                add,
                edit,
                delete
        );

        HBox.setHgrow(
                toolbar.getChildren().get(1),
                Priority.ALWAYS
        );

        // =====================================================
        // TABLE
        // =====================================================

        table.getColumns().addAll(
                column("Matière", SubjectRow::nom),
                column("Coefficient", SubjectRow::coefficient),
                column("Formateur", SubjectRow::trainer)
        );

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS
        );

        table.setPlaceholder(
                new Label("Aucune matière pour cette cohorte.")
        );

        add.setOnAction(e -> subjectForm(null));
        edit.setOnAction(e -> editSubject());
        delete.setOnAction(e -> deleteSubject());

        table.setOnMouseClicked(e -> {

            if (e.getClickCount() == 2) {
                editSubject();
            }
        });

        content.getChildren().addAll(
                details,
                toolbar,
                table
        );

        VBox.setVgrow(table, Priority.ALWAYS);

        root.setCenter(content);

        loadSubjects();

        return root;
    }

    private void addInfo(
            GridPane grid,
            int row,
            String label,
            Label value
    ) {

        Label l = new Label(label);

        l.setStyle(
                "-fx-font-weight:bold;"
        );

        grid.add(l, 0, row);
        grid.add(value, 1, row);
    }

    private TableColumn<SubjectRow, String> column(
            String title,
            java.util.function.Function<SubjectRow, String> getter
    ) {

        TableColumn<SubjectRow, String> column =
                new TableColumn<>(title);

        column.setCellValueFactory(
                cell ->
                        new javafx.beans.property.SimpleStringProperty(
                                getter.apply(cell.getValue())
                        )
        );

        return column;
    }

    // =========================================================
    // CHARGEMENT MATIERES
    // =========================================================

    private void loadSubjects() {

        try {

            var rows =
                    FXCollections.<SubjectRow>observableArrayList();

            for (Subject subject :
                    subjectDAO.forCohort(cohort.id())) {

                rows.add(
                        new SubjectRow(
                                subject.id(),
                                subject.nom(),
                                String.format(
                                        "%.2f",
                                        subject.coefficient()
                                ),
                                getTrainerName(subject.trainerId())
                        )
                );
            }

            table.setItems(rows);

        } catch (Exception ex) {

            Alerts.error(
                    "Matières",
                    ex.getMessage()
            );
        }
    }

    // =========================================================
    // AJOUT / MODIFICATION MATIERE
    // =========================================================

    private void subjectForm(Subject old) {

        Dialog<ButtonType> dialog =
                InternalFormLayout.dialog(stage);

        dialog.setTitle(
                old == null
                        ? "Ajouter une matière"
                        : "Modifier une matière"
        );

        ButtonType save =
                new ButtonType(
                        "Enregistrer",
                        ButtonBar.ButtonData.OK_DONE
                );

        dialog.getDialogPane()
                .getButtonTypes()
                .addAll(
                        save,
                        ButtonType.CANCEL
                );

        TextField nom = new TextField();

        nom.setPromptText(
                "Ex : Java"
        );

        TextField coefficient =
                new TextField();

        coefficient.setPromptText(
                "Ex : 2"
        );

        ComboBox<Trainer> trainer =
                new ComboBox<>();

        trainer.setPromptText(
                "Sélectionner un formateur"
        );

        try {

            trainer.setItems(
                    FXCollections.observableArrayList(
                            trainerDAO.findAll("")
                    )
            );

        } catch (Exception ex) {

            Alerts.error(
                    "Formateurs",
                    ex.getMessage()
            );

            return;
        }

        if (old != null) {

            nom.setText(old.nom());

            coefficient.setText(
                    String.valueOf(old.coefficient())
            );

            trainer.getItems()
                    .stream()
                    .filter(t ->
                            t.id() == old.trainerId()
                    )
                    .findFirst()
                    .ifPresent(trainer::setValue);
        }

        GridPane form = InternalFormLayout.grid();

        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(15));

        form.addRow(
                0,
                new Label("Matière *"),
                nom
        );

        form.addRow(
                1,
                new Label("Coefficient *"),
                coefficient
        );

        form.addRow(
                2,
                new Label("Formateur"),
                trainer
        );

        dialog.getDialogPane()
                .setContent(form);

        dialog.setResultConverter(button -> {

            if (button != save) {
                return null;
            }

            if (nom.getText().trim().isEmpty()) {

                Alerts.error(
                        "Validation",
                        "Le nom de la matière est obligatoire."
                );

                return null;
            }

            double coef;

            try {

                coef = Double.parseDouble(
                        coefficient.getText().trim()
                );

                if (coef <= 0) {
                    throw new NumberFormatException();
                }

            } catch (Exception ex) {

                Alerts.error(
                        "Validation",
                        "Le coefficient doit être un nombre supérieur à 0."
                );

                return null;
            }

            try {

                Subject subject =
                        new Subject(
                                old == null ? 0 : old.id(),
                                cohort.id(),
                                nom.getText().trim(),
                                "",
                                coef,
                                trainer.getValue() == null
                                        ? 0
                                        : trainer.getValue().id()
                        );

                subjectDAO.save(subject);

            } catch (java.sql.SQLIntegrityConstraintViolationException ex) {

                Alerts.error(
                        "Validation",
                        "Cette matière existe déjà dans cette cohorte."
                );

                return null;

            } catch (Exception ex) {

                Alerts.error(
                        "Matière",
                        ex.getMessage()
                );

                return null;
            }

            return button;
        });

        dialog.showAndWait();

        loadSubjects();
    }

    private void editSubject() {

        SubjectRow row =
                table.getSelectionModel()
                        .getSelectedItem();

        if (row == null) {

            Alerts.info(
                    "Matière",
                    "Sélectionnez une matière."
            );

            return;
        }

        try {

            Subject subject =
                    subjectDAO.forCohort(cohort.id())
                            .stream()
                            .filter(s ->
                                    s.id() == row.id()
                            )
                            .findFirst()
                            .orElse(null);

            if (subject != null) {
                subjectForm(subject);
            }

        } catch (Exception ex) {

            Alerts.error(
                    "Matière",
                    ex.getMessage()
            );
        }
    }

    private void deleteSubject() {

        SubjectRow row =
                table.getSelectionModel()
                        .getSelectedItem();

        if (row == null) {

            Alerts.info(
                    "Matière",
                    "Sélectionnez une matière."
            );

            return;
        }

        if (!Alerts.confirm(
                "Suppression",
                "Supprimer « " +
                        row.nom() +
                        " » de cette cohorte ?"
        )) {
            return;
        }

        try {

            subjectDAO.delete(row.id());

            loadSubjects();

        } catch (Exception ex) {

            Alerts.error(
                    "Suppression",
                    ex.getMessage()
            );
        }
    }

    // =========================================================
    // INFORMATIONS
    // =========================================================

    private String getFormationName(
            int id
    ) throws Exception {

        String sql =
                "SELECT nom FROM formations WHERE id=?";

        try (var c = Database.getConnection();
             PreparedStatement p =
                     c.prepareStatement(sql)) {

            p.setInt(1, id);

            try (ResultSet r =
                         p.executeQuery()) {

                return r.next()
                        ? r.getString(1)
                        : "Formation inconnue";
            }
        }
    }

    private String getTrainerName(
            int id
    ) throws Exception {

        if (id <= 0) {
            return "Non défini";
        }

        String sql =
                "SELECT CONCAT(prenom,' ',nom) " +
                "FROM formateurs WHERE id=?";

        try (var c = Database.getConnection();
             PreparedStatement p =
                     c.prepareStatement(sql)) {

            p.setInt(1, id);

            try (ResultSet r =
                         p.executeQuery()) {

                return r.next()
                        ? r.getString(1)
                        : "Formateur inconnu";
            }
        }
    }

    public record SubjectRow(
            int id,
            String nom,
            String coefficient,
            String trainer
    ) {}
}
