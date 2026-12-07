package com.edumanage.ui;

import java.util.Locale;

import com.edumanage.dao.GradeDAO;
import com.edumanage.dao.StudentDAO;
import com.edumanage.dao.SubjectDAO;
import com.edumanage.model.Grade;
import com.edumanage.model.Student;
import com.edumanage.model.Subject;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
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
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class GradeView {

    private final Stage stage;
    private final User user;
    private final GradeDAO dao = new GradeDAO();
    private final StudentDAO studentDAO = new StudentDAO();
    private final SubjectDAO subjectDAO = new SubjectDAO();

    private final TableView<Row> table = new TableView<>();
    private final TextField search = new TextField();
    private final Label average = new Label("Moyenne générale : -- / 20");
    private final Label statutReleve = new Label("Sélectionnez une note pour voir l'état du relevé de l'apprenant.");
    private final com.edumanage.dao.ReleveSignatureDAO signatureDAO = new com.edumanage.dao.ReleveSignatureDAO();

    public GradeView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color:#fcfbff;");
        root.setTop(header());

        VBox center = new VBox(12);
        center.setPadding(new Insets(15));

        HBox bar = new HBox(8);
        search.setPromptText("Rechercher matière, nom, prénom ou matricule...");
        Button add = ActionButtons.primary(new Button("+  Ajouter une note"));
        add.setOnAction(e -> form(null));
        Button edit = ActionButtons.edit(new Button("✎  Modifier"));
        Button del = ActionButtons.danger(new Button("✕  Supprimer"));
        Button signer = ActionButtons.primary(new Button("✍  Signer le relevé"));
        signer.setOnAction(e -> signerReleve());

        // Recherche · Ajouter · Modifier · Supprimer · Signer, alignés sur une ligne.
        bar.setSpacing(10);
        HBox.setHgrow(search, Priority.ALWAYS);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getChildren().addAll(search, add, edit, del, signer);

        average.setStyle(
            "-fx-font-size:18px;" +
            "-fx-font-weight:bold;" +
            "-fx-text-fill:#211b34;"
        );

        table.getColumns().addAll(
            col("Matricule", Row::matricule),
            col("Nom", Row::nom),
            col("Prénom", Row::prenom),
            col("Matière", Row::matiere),
            col("Note /20", Row::note),
            col("Coefficient", Row::coefficient)
        );

        table.setColumnResizePolicy(
            TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS
        );
        table.setPlaceholder(new Label("Aucune note enregistrée"));

        search.textProperty().addListener((a,b,c) -> load());
        edit.setOnAction(e -> edit());
        del.setOnAction(e -> delete());

        table.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) edit();
        });

        table.getSelectionModel().selectedItemProperty().addListener(
            (o,a,b) -> {
                if (b != null) {
                    updateAverage(b.studentId());
                    updateSignature(b);
                }
            }
        );

        statutReleve.setStyle("-fx-font-size:13px;-fx-text-fill:#5d566d;");
        center.getChildren().addAll(bar, average, statutReleve, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        root.setCenter(center);

        load();
        return root;
    }

    private HBox header() {
        HBox h = new HBox(10);
        h.setPadding(new Insets(15));
        h.setAlignment(Pos.CENTER_LEFT);

        Button back = new Button("← Retour au tableau de bord");
        back.setOnAction(e -> dashboard());

        Label title = new Label("Gestion des notes");
        title.setStyle("-fx-font-size:22px;-fx-font-weight:bold;");

        h.getChildren().addAll(back, title);
        return h;
    }

    private TableColumn<Row,String> col(
            String title,
            java.util.function.Function<Row,String> getter) {
        TableColumn<Row,String> c = new TableColumn<>(title);
        c.setCellValueFactory(x ->
            new javafx.beans.property.SimpleStringProperty(getter.apply(x.getValue())));
        return c;
    }

    private void load() {
        try {
            var rows = FXCollections.<Row>observableArrayList();

            for (Grade g : dao.search(search.getText())) {
                Student s = find(g.studentId());

                if (s != null) {
                    rows.add(new Row(
                        g.id(),
                        s.id(),
                        s.matricule(),
                        s.nom(),
                        s.prenom(),
                        g.matiere(),
                        String.format(Locale.US, "%.2f", g.note()),
                        String.format(Locale.US, "%.2f", g.coefficient())
                    ));
                }
            }

            table.setItems(rows);
            // La liste est rechargée (et une note modifiée annule la signature) : l'état est réaffiché à la sélection.
            statutReleve.setText("Sélectionnez une note pour voir l'état du relevé de l'apprenant.");
            statutReleve.setStyle("-fx-font-size:13px;-fx-text-fill:#5d566d;");

        } catch (Exception e) {
            Alerts.error("Notes", e.getMessage());
        }
    }

    private Student find(int id) throws Exception {
        for (Student s : studentDAO.search("")) {
            if (s.id() == id) return s;
        }
        return null;
    }

    private void form(Row old) {

        Dialog<ButtonType> d = InternalFormLayout.dialog(stage);
        d.setTitle(
            old == null ? "Ajouter une note" : "Modifier une note"
        );

        ButtonType save = new ButtonType(
            "Enregistrer", ButtonBar.ButtonData.OK_DONE
        );

        d.getDialogPane().getButtonTypes()
            .addAll(save, ButtonType.CANCEL);

        ComboBox<Student> student = new ComboBox<>();
        ComboBox<Subject> subject = new ComboBox<>();

        TextField note = new TextField();
        TextField coef = new TextField("1");

        note.setPromptText("0 à 20");
        coef.setPromptText("Coefficient > 0");

        try {
            student.setItems(
                FXCollections.observableArrayList(
                    studentDAO.search("")
                )
            );
        } catch (Exception e) {
            Alerts.error("Chargement", e.getMessage());
            return;
        }

        if (student.getItems().isEmpty()) {
            Alerts.error(
                "Notes",
                "Aucun apprenant n'existe encore."
            );
            return;
        }

        student.valueProperty().addListener((obs, oldStudent, newStudent) -> {
            subject.getItems().clear();

            if (newStudent == null) return;

            try {
                subject.setItems(
                    FXCollections.observableArrayList(
                        subjectDAO.forStudent(newStudent.id())
                    )
                );
            } catch (Exception e) {
                Alerts.error("Matières", e.getMessage());
            }
        });

        if (old != null) {

            for (Student s : student.getItems()) {
                if (s.id() == old.studentId()) {
                    student.setValue(s);
                    break;
                }
            }

            try {
                subject.setItems(
                    FXCollections.observableArrayList(
                        subjectDAO.forStudent(old.studentId())
                    )
                );

                subject.getItems().stream()
                    .filter(s -> s.nom().equalsIgnoreCase(old.matiere()))
                    .findFirst()
                    .ifPresent(subject::setValue);

            } catch (Exception e) {
                Alerts.error("Matières", e.getMessage());
                return;
            }

            note.setText(old.note());
            coef.setText(old.coefficient());
        }

        GridPane g = InternalFormLayout.grid();
        g.setHgap(10);
        g.setVgap(10);
        g.setPadding(new Insets(15));

        g.addRow(0, new Label("Apprenant *"), student);
        g.addRow(1, new Label("Matière *"), subject);
        g.addRow(2, new Label("Note /20 *"), note);
        g.addRow(3, new Label("Coefficient *"), coef);

        d.getDialogPane().setContent(g);

        d.setResultConverter(b -> {

            if (b != save) return null;

            if (student.getValue() == null) {
                Alerts.error(
                    "Validation",
                    "Sélectionnez un apprenant."
                );
                return null;
            }

            if (subject.getValue() == null) {
                Alerts.error(
                    "Validation",
                    "Sélectionnez une matière de la formation de l'apprenant."
                );
                return null;
            }

            double n;
            double c;

            try {
                n = Double.parseDouble(
                    note.getText().trim().replace(',', '.')
                );

                c = Double.parseDouble(
                    coef.getText().trim().replace(',', '.')
                );

            } catch (Exception e) {
                Alerts.error(
                    "Validation",
                    "La note et le coefficient doivent être numériques."
                );
                return null;
            }

            if (n < 0 || n > 20) {
                Alerts.error(
                    "Validation",
                    "La note doit être comprise entre 0 et 20."
                );
                return null;
            }

            if (c <= 0) {
                Alerts.error(
                    "Validation",
                    "Le coefficient doit être supérieur à 0."
                );
                return null;
            }

            try {

                dao.save(
                    new Grade(
                        old == null ? 0 : old.id(),
                        student.getValue().id(),
                        subject.getValue().nom(),
                        n,
                        c
                    )
                );

            } catch (Exception e) {
                Alerts.error("Note", e.getMessage());
                return null;
            }

            return b;
        });

        d.showAndWait();
        load();
    }

    private void edit() {
        Row r = table.getSelectionModel().getSelectedItem();

        if (r == null) {
            Alerts.info("Notes", "Sélectionnez une note.");
            return;
        }

        form(r);
    }

    private void delete() {
        Row r = table.getSelectionModel().getSelectedItem();

        if (r == null) {
            Alerts.info("Notes", "Sélectionnez une note.");
            return;
        }

        if (!Alerts.confirm(
            "Suppression",
            "Supprimer la note de " +
            r.prenom() + " " + r.nom() +
            " en " + r.matiere() + " ?"
        )) {
            return;
        }

        try {
            dao.delete(r.id());
            load();
        } catch (Exception e) {
            Alerts.error("Suppression", e.getMessage());
        }
    }

    private void updateAverage(int id) {
        try {
            average.setText(
                String.format(
                    Locale.FRANCE,
                    "Moyenne générale : %.2f / 20",
                    dao.weightedAverage(id)
                )
            );
        } catch (Exception e) {
            average.setText("Moyenne générale : -- / 20");
        }
    }

    // =========================================================
    // SIGNATURE DU RELEVÉ
    // =========================================================

    /** Affiche si le relevé de l'apprenant sélectionné est signé. */
    private void updateSignature(Row r) {
        try {
            var s = signatureDAO.find(r.studentId());
            if (s == null) {
                statutReleve.setText("Relevé de " + r.prenom() + " " + r.nom()
                        + " : non signé — l'apprenant ne peut pas encore le télécharger.");
                statutReleve.setStyle("-fx-font-size:13px;-fx-font-weight:bold;-fx-text-fill:#b26a00;");
            } else {
                statutReleve.setText("Relevé de " + r.prenom() + " " + r.nom() + " : signé par " + s.signataire()
                        + " le " + s.dateSignature().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy à HH:mm")));
                statutReleve.setStyle("-fx-font-size:13px;-fx-font-weight:bold;-fx-text-fill:#1e7e34;");
            }
        } catch (Exception e) {
            statutReleve.setText("État du relevé indisponible.");
        }
    }

    /**
     * Signe le relevé de l'apprenant sélectionné. Possible uniquement si toutes
     * les matières de sa cohorte ont une note. Modifier une note annule la signature.
     */
    private void signerReleve() {
        Row r = table.getSelectionModel().getSelectedItem();
        if (r == null) {
            Alerts.info("Signer le relevé", "Sélectionnez une note de l'apprenant dont vous voulez signer le relevé.");
            return;
        }
        String apprenant = r.prenom() + " " + r.nom();
        try {
            if (dao.countCohortSubjects(r.studentId()) == 0) {
                MaterialDialog.warning("Signature impossible",
                        "Aucune matière n'est définie pour la cohorte de " + apprenant + ".");
                return;
            }
            java.util.List<String> manquantes = dao.missingSubjects(r.studentId());
            if (!manquantes.isEmpty()) {
                MaterialDialog.builder(MaterialDialog.Kind.WARNING, "Signature impossible")
                        .message("Toutes les notes de " + apprenant + " ne sont pas encore saisies. Il manque :")
                        .items(manquantes)
                        .show();
                return;
            }

            var deja = signatureDAO.find(r.studentId());
            String signataire = ((user.prenom() == null ? "" : user.prenom()) + " "
                    + (user.nom() == null ? "" : user.nom())).trim();
            if (signataire.isBlank()) signataire = user.username();

            boolean ok = MaterialDialog.builder(MaterialDialog.Kind.CONFIRM,
                            deja == null ? "Signer le relevé" : "Signer de nouveau le relevé")
                    .message("Signer le relevé de notes de " + apprenant + " ?")
                    .items(java.util.List.of(
                            String.format(Locale.FRANCE, "Moyenne générale : %.2f / 20", dao.weightedAverage(r.studentId())),
                            "Signataire : " + signataire))
                    .note("Une fois signé, l'apprenant pourra télécharger son relevé. "
                            + "Toute modification d'une de ses notes annulera la signature.")
                    .ok("Signer")
                    .cancel("Annuler")
                    .show();
            if (!ok) return;

            signatureDAO.signer(r.studentId(), user.id(), signataire);
            updateSignature(r);
            MaterialDialog.success("Relevé signé",
                    "Le relevé de " + apprenant + " est signé : l'apprenant peut maintenant le télécharger.");
        } catch (Exception e) {
            Alerts.error("Signer le relevé", e.getMessage());
        }
    }

    private void dashboard() {
        DashboardNavigation.showHome(stage, user);
    }

    public record Row(
        int id,
        int studentId,
        String matricule,
        String nom,
        String prenom,
        String matiere,
        String note,
        String coefficient
    ) {}
}
