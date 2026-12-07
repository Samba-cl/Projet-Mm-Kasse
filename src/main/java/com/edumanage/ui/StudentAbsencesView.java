package com.edumanage.ui;

import com.edumanage.dao.JustificatifDAO;
import com.edumanage.dao.JustificatifDAO.Absence;
import com.edumanage.dao.StudentDAO;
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
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Absences de l'apprenant et envoi de leurs justifications. */
public class StudentAbsencesView {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH);

    private final Stage stage;
    private final User user;
    private final JustificatifDAO dao = new JustificatifDAO();
    private final ListView<Absence> absences = new ListView<>();
    private final Label compteur = new Label();
    private Student student;

    public StudentAbsencesView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color:#f5f7fb;");

        Label title = new Label("Mes absences");
        title.setStyle("-fx-font-size:22px;-fx-font-weight:bold;-fx-text-fill:#211b34;");
        Label subtitle = new Label("Retrouvez les cours où vous avez été marqué absent et justifiez vos absences.");
        subtitle.setStyle("-fx-text-fill:#5d566d;");
        compteur.setStyle("-fx-font-size:13px;-fx-font-weight:bold;-fx-text-fill:#5d566d;");
        VBox header = new VBox(6, title, subtitle, compteur);
        header.setPadding(new Insets(15));
        root.setTop(header);

        absences.setPlaceholder(new Label("Aucune absence enregistrée. Bravo pour votre assiduité !"));
        absences.setCellFactory(list -> new ListCell<>() {
            @Override protected void updateItem(Absence a, boolean empty) {
                super.updateItem(a, empty);
                if (empty || a == null) {
                    setGraphic(null);
                    return;
                }
                Label cours = new Label(a.matiere() + " — " + capitalize(a.date().format(DATE)));
                cours.setStyle("-fx-font-size:15px;-fx-font-weight:bold;-fx-text-fill:#211b34;");
                Label details = new Label(a.debut() + " – " + a.fin()
                        + (a.formateur() == null || a.formateur().isBlank() ? "" : " • Formateur : " + a.formateur()));
                details.setStyle("-fx-font-size:12px;-fx-text-fill:#5d566d;");
                VBox texts = new VBox(4, cours, details);
                if (a.justifiee()) {
                    Label motif = new Label("Motif : " + a.motif()
                            + (a.nomFichier() == null ? "" : "  •  Pièce jointe : " + a.nomFichier()));
                    motif.setWrapText(true);
                    motif.setStyle("-fx-font-size:12px;-fx-text-fill:#211b34;");
                    texts.getChildren().add(motif);
                }
                texts.setMinWidth(0);
                HBox.setHgrow(texts, Priority.ALWAYS);

                Label statut = badge(a);
                Region spacer = new Region();
                HBox.setHgrow(spacer, Priority.SOMETIMES);
                HBox row = new HBox(12, texts, spacer, statut);
                row.setAlignment(Pos.CENTER_LEFT);
                row.setPadding(new Insets(8, 4, 8, 4));

                // Justifier (ou corriger une justification refusée / en attente) ; plus possible une fois acceptée.
                if (!"ACCEPTEE".equals(a.statut())) {
                    Button justifier = a.justifiee()
                            ? ActionButtons.edit(new Button("✎  Modifier"))
                            : ActionButtons.primary(new Button("Justifier"));
                    justifier.setOnAction(e -> justifier(a));
                    row.getChildren().add(justifier);
                }
                setGraphic(row);
            }
        });
        root.setCenter(absences);
        BorderPane.setMargin(absences, new Insets(0, 15, 15, 15));
        load();
        DashboardTheme.install(root);
        return root;
    }

    private void load() {
        try {
            student = new StudentDAO().findByEmail(user.username());
            if (student == null) throw new IllegalStateException("Votre profil apprenant est introuvable.");
            absences.setItems(FXCollections.observableArrayList(dao.forStudent(student.id())));

            // Compteur d'heures : au-delà de 8 h non justifiées, le relevé n'est pas délivré.
            int minutes = dao.minutesAbsenceNonJustifiees(student.id());
            boolean depasse = minutes > JustificatifDAO.MINUTES_ABSENCE_MAX;
            compteur.setText("Absences non justifiées : " + JustificatifDAO.duree(minutes) + " sur 8 h autorisées"
                    + (depasse ? " — limite dépassée : votre certificat ne pourra pas être délivré." : "."));
            compteur.setStyle("-fx-font-size:13px;-fx-font-weight:bold;-fx-text-fill:"
                    + (depasse ? "#c62828" : minutes > 0 ? "#b26a00" : "#1e7e34") + ";");
        } catch (Exception e) {
            MaterialDialog.error("Mes absences", e.getMessage());
        }
    }

    /** Fenêtre de justification : motif obligatoire, pièce jointe facultative. */
    private void justifier(Absence a) {
        TextArea motif = new TextArea(a.motif() == null ? "" : a.motif());
        motif.setPromptText("Ex : rendez-vous médical, problème de transport…");
        motif.setWrapText(true);
        motif.setPrefRowCount(4);

        File[] fichier = {null};
        Label nomFichier = new Label(a.nomFichier() == null ? "Aucune pièce jointe" : "Actuelle : " + a.nomFichier());
        nomFichier.setStyle("-fx-text-fill:#5d566d;");
        Button choisir = MaterialDialog.textButton("Joindre un justificatif…", () -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Choisir le justificatif");
            chooser.getExtensionFilters().addAll(
                    new FileChooser.ExtensionFilter("Justificatifs", "*.pdf", "*.png", "*.jpg", "*.jpeg", "*.doc", "*.docx"),
                    new FileChooser.ExtensionFilter("Tous les fichiers", "*.*"));
            File f = chooser.showOpenDialog(stage);
            if (f == null) return;
            if (f.length() > JustificatifDAO.TAILLE_MAX) {
                MaterialDialog.warning("Fichier trop volumineux", "La pièce jointe ne doit pas dépasser 10 Mo.");
                return;
            }
            fichier[0] = f;
            nomFichier.setText(f.getName());
        });
        HBox ligne = new HBox(10, choisir, nomFichier);
        ligne.setAlignment(Pos.CENTER_LEFT);

        Label libelle = new Label("Motif de l'absence *");
        libelle.setStyle("-fx-font-weight:bold;-fx-text-fill:#211b34;");
        VBox contenu = new VBox(8, libelle, motif, ligne);

        boolean ok = MaterialDialog.builder(MaterialDialog.Kind.INFO, "Justifier mon absence")
                .symbol("✎")
                .message(a.matiere() + " — " + capitalize(a.date().format(DATE)) + ", " + a.debut() + " – " + a.fin())
                .content(contenu)
                .note("Votre formateur examinera votre justification et l'acceptera ou la refusera.")
                .ok("Envoyer")
                .cancel("Annuler")
                .show();
        if (!ok) return;

        try {
            dao.justifier(a.presenceId(), student.id(), motif.getText(), fichier[0] == null ? null : fichier[0].toPath());
            MaterialDialog.success("Justification envoyée",
                    "Votre justification a été transmise à votre formateur. Son statut est « en attente ».");
            load();
        } catch (IllegalArgumentException e) {
            MaterialDialog.warning("Justification incomplète", e.getMessage());
        } catch (Exception e) {
            MaterialDialog.error("Mes absences", e.getMessage());
        }
    }

    /** Pastille de couleur selon l'état de la justification. */
    static Label badge(Absence a) {
        String couleur, fond;
        if (!a.justifiee()) { couleur = "#c62828"; fond = "#fde8e8"; }
        else if ("ACCEPTEE".equals(a.statut())) { couleur = "#1e7e34"; fond = "#e3f4e8"; }
        else if ("REFUSEE".equals(a.statut())) { couleur = "#c62828"; fond = "#fde8e8"; }
        else { couleur = "#b26a00"; fond = "#fff3dc"; }
        Label badge = new Label(a.statutLibelle());
        badge.setMinWidth(Region.USE_PREF_SIZE);
        badge.setStyle("-fx-font-size:12px;-fx-font-weight:bold;-fx-padding:5 12;-fx-background-radius:14;"
                + "-fx-text-fill:" + couleur + ";-fx-background-color:" + fond + ";");
        return badge;
    }

    private static String capitalize(String s) {
        return s == null || s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
