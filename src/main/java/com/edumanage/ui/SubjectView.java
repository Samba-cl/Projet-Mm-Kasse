package com.edumanage.ui;

import com.edumanage.dao.CohortDAO;
import com.edumanage.dao.SubjectDAO;
import com.edumanage.dao.TrainerDAO;
import com.edumanage.model.Cohort;
import com.edumanage.model.Subject;
import com.edumanage.model.Trainer;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

public class SubjectView {

    private final Stage stage;
    private final User user;

    private final SubjectDAO dao = new SubjectDAO();
    private final CohortDAO cohortDAO = new CohortDAO();
    private final TrainerDAO trainerDAO = new TrainerDAO();

    private final TableView<Row> table = new TableView<>();
    private final TextField search = new TextField();

    public SubjectView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color:#fcfbff;");

        // =========================
        // EN-TÊTE
        // =========================

        HBox header = new HBox(10);
        header.setPadding(new Insets(15));

        Button back = new Button("← Retour au tableau de bord");
        back.setOnAction(e -> dashboard());

        Label title = new Label("Gestion des matières par cohorte");
        title.setStyle("-fx-font-size:22px;-fx-font-weight:bold;");

        Button add = ActionButtons.primary(new Button("+  Ajouter une matière"));

        add.setOnAction(e -> form(null));

        header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        header.getChildren().addAll(
                back,
                title
        );

        root.setTop(header);

        // =========================
        // BARRE
        // =========================

        VBox center = new VBox(10);
        center.setPadding(new Insets(15));

        search.setPromptText(
                "Rechercher une matière ou une cohorte..."
        );

        Button edit = ActionButtons.edit(new Button("✎  Modifier"));
        Button delete = ActionButtons.danger(new Button("✕  Supprimer"));

        // Recherche · Ajouter · Modifier · Supprimer, alignés sur une ligne.
        HBox toolbar = new HBox(
                10,
                search,
                add,
                edit,
                delete
        );
        toolbar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        HBox.setHgrow(search, Priority.ALWAYS);

        // =========================
        // TABLEAU
        // =========================

        table.getColumns().addAll(

                col("Cohorte", Row::cohort),

                col("Matière", Row::nom),

                col("Coefficient", Row::coefficient),

                col("Formateur", Row::formateur),

                col("Description", Row::description)
        );

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS
        );

        table.setPlaceholder(
                new Label("Aucune matière enregistrée")
        );

        // =========================
        // ÉVÉNEMENTS
        // =========================

        search.textProperty().addListener(
                (a, b, c) -> load()
        );


        edit.setOnAction(
                e -> edit()
        );

        delete.setOnAction(
                e -> delete()
        );

        table.setOnMouseClicked(e -> {

            if (e.getClickCount() == 2) {
                edit();
            }
        });

        load();

        center.getChildren().addAll(
                toolbar,
                table
        );

        VBox.setVgrow(
                table,
                Priority.ALWAYS
        );

        root.setCenter(center);

        return root;
    }

    // =========================
    // COLONNE
    // =========================

    private TableColumn<Row, String> col(
            String title,
            java.util.function.Function<Row, String> getter
    ) {

        TableColumn<Row, String> column =
                new TableColumn<>(title);

        column.setCellValueFactory(
                cell ->
                        new SimpleStringProperty(
                                getter.apply(cell.getValue())
                        )
        );

        return column;
    }

    // =========================
    // CHARGER LES MATIÈRES
    // =========================

    private void load() {

        try {

            var rows =
                    FXCollections.<Row>observableArrayList();

            for (Subject s :
                    dao.search(search.getText())) {

                String cohortName =
                        cohortName(s.cohortId());

                String trainerName =
                        trainerName(s.trainerId());

                rows.add(
                        new Row(
                                s.id(),
                                s.cohortId(),
                                s.nom(),
                                cohortName,
                                formatCoefficient(s.coefficient()),
                                trainerName,
                                s.description() == null
                                        ? ""
                                        : s.description(),
                                s.trainerId()
                        )
                );
            }

            table.setItems(rows);

        } catch (Exception e) {

            Alerts.error(
                    "Matières",
                    e.getMessage()
            );
        }
    }

    // =========================
    // NOM COHORTE
    // =========================

    private String cohortName(int id)
            throws Exception {

        for (Cohort c :
                cohortDAO.search("")) {

            if (c.id() == id) {
                return c.nom();
            }
        }

        return "Cohorte inconnue";
    }

    // =========================
    // NOM FORMATEUR
    // =========================

    private String trainerName(int id)
            throws Exception {

        if (id <= 0) {
            return "—";
        }

        for (Trainer t :
                trainerDAO.search("")) {

            if (t.id() == id) {

                return t.prenom()
                        + " "
                        + t.nom();
            }
        }

        return "Formateur inconnu";
    }

    // =========================
    // COEFFICIENT
    // =========================

    private String formatCoefficient(
            double coefficient
    ) {

        if (coefficient == (int) coefficient) {

            return String.valueOf(
                    (int) coefficient
            );
        }

        return String.valueOf(coefficient);
    }

    // =========================
    // FORMULAIRE
    // =========================

    private void form(Row old) {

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

        ComboBox<Cohort> cohort =
                new ComboBox<>();

        TextField nom =
                new TextField();

        TextField coefficient =
                new TextField();

        ComboBox<Trainer> trainer =
                new ComboBox<>();

        TextArea description =
                new TextArea();

        nom.setPromptText("Ex : Java");
        coefficient.setPromptText("Ex : 2");
        trainer.setPromptText(
                "Sélectionner un formateur"
        );
        description.setPromptText(
                "Description de la matière"
        );

        description.setPrefRowCount(3);

        // =========================
        // COHORTES
        // =========================

        try {

            cohort.setItems(
                    FXCollections.observableArrayList(
                            cohortDAO.search("")
                    )
            );

        } catch (Exception e) {

            Alerts.error(
                    "Chargement des cohortes",
                    e.getMessage()
            );

            return;
        }

        if (cohort.getItems().isEmpty()) {

            Alerts.error(
                    "Matières",
                    "Créez d'abord une cohorte."
            );

            return;
        }

        // =========================
        // FORMATEURS
        // =========================

        try {

            trainer.setItems(
                    FXCollections.observableArrayList(
                            trainerDAO.search("")
                    )
            );

        } catch (Exception e) {

            Alerts.error(
                    "Chargement des formateurs",
                    e.getMessage()
            );

            return;
        }

        // Afficher Prénom + Nom
        trainer.setCellFactory(list ->
                new ListCell<Trainer>() {

                    @Override
                    protected void updateItem(
                            Trainer item,
                            boolean empty
                    ) {

                        super.updateItem(
                                item,
                                empty
                        );

                        if (empty || item == null) {
                            setText(null);
                        } else {
                            setText(
                                    item.prenom()
                                            + " "
                                            + item.nom()
                            );
                        }
                    }
                }
        );

        trainer.setButtonCell(
                new ListCell<Trainer>() {

                    @Override
                    protected void updateItem(
                            Trainer item,
                            boolean empty
                    ) {

                        super.updateItem(
                                item,
                                empty
                        );

                        if (empty || item == null) {
                            setText(null);
                        } else {
                            setText(
                                    item.prenom()
                                            + " "
                                            + item.nom()
                            );
                        }
                    }
                }
        );

        // =========================
        // MODIFICATION
        // =========================

        if (old != null) {

            cohort.getItems()
                    .stream()
                    .filter(
                            c ->
                                    c.id()
                                            == old.cohortId()
                    )
                    .findFirst()
                    .ifPresent(
                            cohort::setValue
                    );

            nom.setText(old.nom());

            coefficient.setText(
                    old.coefficient()
            );

            description.setText(
                    old.description()
            );

            trainer.getItems()
                    .stream()
                    .filter(
                            t ->
                                    t.id()
                                            == old.trainerId()
                    )
                    .findFirst()
                    .ifPresent(
                            trainer::setValue
                    );
        }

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
                new Label("Cohorte *"),
                cohort
        );

        grid.addRow(
                1,
                new Label("Matière *"),
                nom
        );

        grid.addRow(
                2,
                new Label("Coefficient *"),
                coefficient
        );

        grid.addRow(
                3,
                new Label("Formateur"),
                trainer
        );

        grid.addRow(
                4,
                new Label("Description"),
                description
        );

        dialog.getDialogPane()
                .setContent(grid);

        // =========================
        // ENREGISTRER
        // =========================

        dialog.setResultConverter(button -> {

            if (button != save) {
                return null;
            }

            if (cohort.getValue() == null) {

                Alerts.error(
                        "Validation",
                        "La cohorte est obligatoire."
                );

                return null;
            }

            if (nom.getText()
                    .trim()
                    .isEmpty()) {

                Alerts.error(
                        "Validation",
                        "Le nom de la matière est obligatoire."
                );

                return null;
            }

            double coef;

            try {

                coef = Double.parseDouble(
                        coefficient.getText()
                                .trim()
                );

                if (coef <= 0) {
                    throw new NumberFormatException();
                }

            } catch (Exception e) {

                Alerts.error(
                        "Validation",
                        "Le coefficient doit être un nombre supérieur à 0."
                );

                return null;
            }

            int trainerId =
                    trainer.getValue() == null
                            ? 0
                            : trainer.getValue().id();

            try {

                Subject subject =
                        new Subject(
                                old == null
                                        ? 0
                                        : old.id(),

                                cohort.getValue().id(),

                                nom.getText()
                                        .trim(),

                                description.getText()
                                        .trim(),

                                coef,

                                trainerId
                        );

                dao.save(subject);

            } catch (
                    java.sql.SQLIntegrityConstraintViolationException e
            ) {

                Alerts.error(
                        "Validation",
                        "Cette matière existe déjà dans cette cohorte."
                );

                return null;

            } catch (Exception e) {

                Alerts.error(
                        "Matière",
                        e.getMessage()
                );

                return null;
            }

            return button;
        });

        dialog.showAndWait();

        load();
    }

    // =========================
    // MODIFIER
    // =========================

    private void edit() {

        Row row =
                table.getSelectionModel()
                        .getSelectedItem();

        if (row == null) {

            Alerts.info(
                    "Matières",
                    "Sélectionnez une matière."
            );

            return;
        }

        form(row);
    }

    // =========================
    // SUPPRIMER
    // =========================

    private void delete() {

        Row row =
                table.getSelectionModel()
                        .getSelectedItem();

        if (row == null) {

            Alerts.info(
                    "Matières",
                    "Sélectionnez une matière."
            );

            return;
        }

        if (!Alerts.confirm(
                "Suppression",
                "Supprimer « "
                        + row.nom()
                        + " » de « "
                        + row.cohort()
                        + " » ?"
        )) {

            return;
        }

        try {

            dao.delete(row.id());

            load();

        } catch (Exception e) {

            Alerts.error(
                    "Suppression",
                    e.getMessage()
            );
        }
    }

    // =========================
    // DASHBOARD
    // =========================

    private void dashboard() {
        DashboardNavigation.showHome(stage, user);
    }

    // =========================
    // ROW
    // =========================

    public record Row(
            int id,
            int cohortId,
            String nom,
            String cohort,
            String coefficient,
            String formateur,
            String description,
            int trainerId
    ) {}
}
