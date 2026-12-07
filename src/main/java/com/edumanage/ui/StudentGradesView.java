package com.edumanage.ui;

import com.edumanage.dao.GradeDAO;
import com.edumanage.dao.StudentDAO;
import com.edumanage.model.Grade;
import com.edumanage.model.Student;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.util.Locale;

/** Affiche les notes et résultats d'un apprenant. */
public class StudentGradesView {
    private final Stage stage;
    private final User user;
    private final StudentDAO studentDAO = new StudentDAO();
    private final GradeDAO gradeDAO = new GradeDAO();
    private final TableView<Grade> table = new TableView<>();
    private final Label average = new Label("Moyenne générale : -- / 20");

    public StudentGradesView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color:#f5f7fb;");
        Button back = new Button("← Retour");
        back.setOnAction(e -> DashboardNavigation.showHome(stage, user));
        Label title = new Label("Mes notes");
        title.setStyle("-fx-font-size:22px;-fx-font-weight:bold;");
        Button download = new Button("Télécharger le relevé PDF");
        download.setOnAction(e -> downloadTranscript());
        HBox header = new HBox(12, back, title, download);
        header.setPadding(new Insets(15));
        root.setTop(header);

        table.getColumns().addAll(column("Matière", Grade::matiere),
                column("Note /20", grade -> String.format(Locale.US, "%.2f", grade.note())),
                column("Coefficient", grade -> String.format(Locale.US, "%.2f", grade.coefficient())));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(new Label("Aucune note ajoutée par le formateur."));
        VBox center = new VBox(10, average, table);
        center.setPadding(new Insets(15));
        VBox.setVgrow(table, javafx.scene.layout.Priority.ALWAYS);
        root.setCenter(center);
        load();
        DashboardTheme.install(root);
        return root;
    }

    private TableColumn<Grade, String> column(String title, java.util.function.Function<Grade, String> value) {
        TableColumn<Grade, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(value.apply(cell.getValue())));
        return column;
    }

    private void load() {
        try {
            Student student = studentDAO.findByEmail(user.username());
            if (student == null) throw new IllegalStateException("Votre profil apprenant est introuvable.");
            table.setItems(FXCollections.observableArrayList(gradeDAO.findByStudent(student.id())));
            average.setText(String.format(Locale.US, "Moyenne générale : %.2f / 20", gradeDAO.weightedAverage(student.id())));
        } catch (Exception e) {
            Alerts.error("Mes notes", e.getMessage());
        }
    }

    private void downloadTranscript() {
        try {
            Student student = studentDAO.findByEmail(user.username());
            if (student == null) throw new IllegalStateException("Votre profil apprenant est introuvable.");

            // 1. Le relevé n'est disponible que lorsque toutes les matières de la cohorte sont notées.
            if (gradeDAO.countCohortSubjects(student.id()) == 0) {
                MaterialDialog.warning("Relevé indisponible",
                        "Aucune matière n'est encore définie pour votre cohorte. "
                                + "Votre relevé sera disponible lorsque toutes vos notes auront été saisies.");
                return;
            }
            java.util.List<String> manquantes = gradeDAO.missingSubjects(student.id());
            if (!manquantes.isEmpty()) {
                MaterialDialog.builder(MaterialDialog.Kind.WARNING, "Relevé pas encore disponible")
                        .message("Toutes les notes de votre cohorte ne sont pas encore saisies. "
                                + "Il manque la note des matières suivantes :")
                        .items(manquantes)
                        .note("Vous pourrez télécharger votre relevé dès que toutes ces notes seront disponibles.")
                        .show();
                return;
            }

            // 2. Le relevé doit avoir été signé par le gestionnaire pédagogique.
            if (new com.edumanage.dao.ReleveSignatureDAO().find(student.id()) == null) {
                MaterialDialog.warning("Relevé pas encore signé",
                        "Toutes vos notes sont saisies, mais votre relevé n'a pas encore été signé par le "
                                + "service pédagogique. Vous pourrez le télécharger dès sa signature.");
                return;
            }

            FileChooser chooser = new FileChooser();
            chooser.setTitle("Enregistrer mon relevé");
            chooser.setInitialFileName("Releve_" + student.matricule() + ".pdf");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));
            File file = chooser.showSaveDialog(stage);
            if (file == null) return;
            new ExportView(stage, user).generateForStudent(student, file);
        } catch (Exception e) {
            Alerts.error("Mes notes", e.getMessage());
        }
    }
}
