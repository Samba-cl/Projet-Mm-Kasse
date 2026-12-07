package com.edumanage.ui;

import com.edumanage.dao.StudentDAO;
import com.edumanage.dao.SupportCoursDAO;
import com.edumanage.dao.SupportCoursDAO.SupportCours;
import com.edumanage.model.Student;
import com.edumanage.model.User;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.format.DateTimeFormatter;

/** Supports de cours déposés par les formateurs pour la cohorte de l'apprenant. */
public class StudentCoursesView {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Stage stage;
    private final User user;
    private final StudentDAO studentDAO = new StudentDAO();
    private final SupportCoursDAO supportDAO = new SupportCoursDAO();
    private final ListView<SupportCours> courses = new ListView<>();

    public StudentCoursesView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color:#f5f7fb;");

        Label title = new Label("Mes cours");
        title.setStyle("-fx-font-size:22px;-fx-font-weight:bold;-fx-text-fill:#211b34;");
        Label subtitle = new Label("Téléchargez les supports déposés par vos formateurs.");
        subtitle.setStyle("-fx-text-fill:#5d566d;");
        VBox header = new VBox(6, title, subtitle);
        header.setPadding(new Insets(15));
        root.setTop(header);

        courses.setPlaceholder(new Label("Aucun support de cours n'a encore été déposé pour votre cohorte."));
        courses.getStyleClass().add("course-list");
        courses.setCellFactory(list -> new ListCell<>() {
            @Override protected void updateItem(SupportCours support, boolean empty) {
                super.updateItem(support, empty);
                if (empty || support == null) {
                    setGraphic(null);
                    return;
                }
                Label name = new Label(support.titre());
                name.getStyleClass().add("course-name");
                name.setStyle("-fx-font-size:15px;-fx-font-weight:bold;-fx-text-fill:#211b34;");

                String infos = "Séance du " + support.seance()
                        + " • Formateur : " + support.formateur()
                        + (support.dateDepot() == null ? "" : " • Déposé le " + support.dateDepot().format(DATE))
                        + " • " + FormateurCoursView.taille(support.taille());
                Label details = new Label(infos);
                details.setStyle("-fx-font-size:12px;-fx-text-fill:#5d566d;");

                VBox texts = new VBox(4, name, details);
                if (support.description() != null && !support.description().isBlank()) {
                    Label description = new Label(support.description());
                    description.setWrapText(true);
                    description.getStyleClass().add("course-description");
                    description.setStyle("-fx-text-fill:#211b34;");
                    texts.getChildren().add(description);
                }
                texts.setMinWidth(0);
                HBox.setHgrow(texts, Priority.ALWAYS);

                Button download = ActionButtons.primary(new Button("Télécharger"));
                download.setOnAction(e -> download(support));

                Region spacer = new Region();
                HBox.setHgrow(spacer, Priority.SOMETIMES);
                HBox row = new HBox(12, texts, spacer, download);
                row.setAlignment(Pos.CENTER_LEFT);
                row.setPadding(new Insets(8, 4, 8, 4));
                setGraphic(row);
            }
        });
        root.setCenter(courses);
        BorderPane.setMargin(courses, new Insets(0, 15, 15, 15));
        load();
        DashboardTheme.install(root);
        return root;
    }

    private void load() {
        try {
            Student student = studentDAO.findByEmail(user.username());
            if (student == null) throw new IllegalStateException("Votre profil apprenant est introuvable.");
            courses.setItems(FXCollections.observableArrayList(supportDAO.forCohort(student.cohortId())));
        } catch (Exception e) {
            MaterialDialog.error("Mes cours", e.getMessage());
        }
    }

    private void download(SupportCours support) {
        Path source;
        try {
            source = SupportCoursDAO.fichier(support);
        } catch (Exception e) {
            MaterialDialog.error("Mes cours", e.getMessage());
            return;
        }
        if (!Files.exists(source)) {
            MaterialDialog.error("Fichier introuvable",
                    "Le fichier de ce support n'est plus disponible. Contactez votre formateur.");
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Télécharger le support de cours");
        chooser.setInitialFileName(support.nomFichier());
        File file = chooser.showSaveDialog(stage);
        if (file == null) return;
        try {
            Files.copy(source, file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            MaterialDialog.success("Téléchargement terminé", "Le support a été enregistré :\n" + file.getAbsolutePath());
        } catch (Exception e) {
            MaterialDialog.error("Mes cours", e.getMessage());
        }
    }
}
