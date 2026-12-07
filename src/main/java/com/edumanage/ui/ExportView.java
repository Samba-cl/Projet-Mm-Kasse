package com.edumanage.ui;

import com.edumanage.dao.CohortDAO;
import com.edumanage.dao.GradeDAO;
import com.edumanage.dao.StudentDAO;
import com.edumanage.model.Cohort;
import com.edumanage.model.Grade;
import com.edumanage.model.Student;
import com.edumanage.model.User;
import com.edumanage.service.TranscriptPdfService;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.util.List;

public class ExportView {
    private final Stage stage;
    private final User user;
    private final StudentDAO studentDAO = new StudentDAO();
    private final CohortDAO cohortDAO = new CohortDAO();
    private final GradeDAO gradeDAO = new GradeDAO();

    public ExportView(Stage stage, User user) { this.stage = stage; this.user = user; }

    public Parent build() {
        VBox v = new VBox(12);
        v.setPadding(new Insets(20));
        v.setStyle("-fx-background-color:#f5f7fb;");

        HBox header = new HBox(10);
        Button back = new Button("← Retour au tableau de bord");
        back.setOnAction(e -> stage.setScene(new javafx.scene.Scene(DashboardNavigation.home(stage, user), 1200, 750)));
        Label title = new Label("Exportation et impression");
        title.setStyle("-fx-font-size:22px;-fx-font-weight:bold;");
        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);
        header.getChildren().addAll(back, spacer, title);

        ComboBox<Student> students = new ComboBox<>();
        students.setPromptText("Sélectionner un apprenant");
        try { students.getItems().addAll(studentDAO.search("")); } catch (Exception ex) { showError(ex); }

        Button generate = new Button("Générer le relevé PDF");
        generate.setOnAction(e -> generateTranscript(students.getValue()));

        v.getChildren().addAll(header,
                new Label("Relevé de notes de l'apprenant"), students, generate,
                new Separator(),
                new Label("• Les certificats sont générés depuis le module Certificats."),
                new Label("• Les listes pourront être imprimées depuis les modules concernés."));
        return v;
    }

    private void generateTranscript(Student student) {
        if (student == null) { showError(new IllegalArgumentException("Sélectionnez un apprenant.")); return; }
        try {
            Cohort cohort = cohortDAO.search("").stream()
                    .filter(c -> c.id() == student.cohortId()).findFirst().orElse(null);
            if (cohort == null) throw new IllegalStateException("La cohorte de l'apprenant est introuvable.");

            List<Grade> grades = gradeDAO.search("").stream()
                    .filter(g -> g.studentId() == student.id()).toList();
            double average = gradeDAO.weightedAverage(student.id());

            FileChooser chooser = new FileChooser();
            chooser.setTitle("Enregistrer le relevé de notes");
            chooser.setInitialFileName("Releve_" + student.matricule() + ".pdf");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));
            File file = chooser.showSaveDialog(stage);
            if (file == null) return;

            TranscriptPdfService.generate(student, cohort, grades, average, file.toPath());
            MaterialDialog.success("Relevé de notes", "Relevé PDF généré avec succès.");
        } catch (Exception ex) { showError(ex); }
    }

    public void generateForStudent(Student student, File file) throws Exception {
        if (student == null || file == null) {
            throw new IllegalArgumentException("L'apprenant et le fichier sont obligatoires.");
        }
        Cohort cohort = cohortDAO.search("").stream()
                .filter(c -> c.id() == student.cohortId()).findFirst().orElse(null);
        if (cohort == null) throw new IllegalStateException("La cohorte de l'apprenant est introuvable.");
        List<Grade> grades = gradeDAO.search("").stream()
                .filter(g -> g.studentId() == student.id()).toList();
        TranscriptPdfService.generate(student, cohort, grades,
                gradeDAO.weightedAverage(student.id()), file.toPath());
    }

    private void showError(Exception ex) {
        MaterialDialog.error("Erreur", ex.getMessage() == null ? ex.toString() : ex.getMessage());
    }
}
