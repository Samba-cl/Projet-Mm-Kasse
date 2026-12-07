package com.edumanage.ui;

import com.edumanage.config.Database;
import com.edumanage.dao.CertificateDAO;
import com.edumanage.service.CertificatePdfService;
import com.edumanage.model.Certificate;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.stage.FileChooser;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class CertificateView {

    private final Stage stage;
    private final User user;
    private final CertificateDAO dao = new CertificateDAO();

    private final TableView<CertificateRow> table = new TableView<>();
    private final ObservableList<CertificateRow> rows =
            FXCollections.observableArrayList();
    private final TextField search = new TextField();

    public CertificateView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color:#fcfbff;");
        root.setPadding(new Insets(20));

        Button back = new Button("← Retour au tableau de bord");
        back.setOnAction(e -> DashboardNavigation.showHome(stage, user));

        Label title = new Label("Gestion des certificats");
        title.setStyle("-fx-font-size:24px;-fx-font-weight:bold;");

        HBox header = new HBox(15, back, title);
        header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        search.setPromptText(
                "Rechercher matricule, nom, prénom, formation ou numéro..."
        );

        Button generate = ActionButtons.primary(new Button("+  Générer un certificat"));
        Button pdf = ActionButtons.edit(new Button("Générer PDF"));
        Button delete = ActionButtons.danger(new Button("✕  Supprimer"));

        // Recherche · Générer · PDF · Supprimer, alignés sur une ligne.
        HBox actions = new HBox(10, search, generate, pdf, delete);
        actions.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox.setHgrow(search, Priority.ALWAYS);

        TableColumn<CertificateRow, String> matricule =
                new TableColumn<>("Matricule");
        matricule.setCellValueFactory(
                c -> c.getValue().matricule
        );

        TableColumn<CertificateRow, String> apprenant =
                new TableColumn<>("Apprenant");
        apprenant.setCellValueFactory(
                c -> c.getValue().apprenant
        );

        TableColumn<CertificateRow, String> formation =
                new TableColumn<>("Formation");
        formation.setCellValueFactory(
                c -> c.getValue().formation
        );

        TableColumn<CertificateRow, String> numero =
                new TableColumn<>("N° certificat");
        numero.setCellValueFactory(
                c -> c.getValue().numero
        );

        TableColumn<CertificateRow, String> date =
                new TableColumn<>("Date de génération");
        date.setCellValueFactory(
                c -> c.getValue().date
        );

        table.getColumns().addAll(
                matricule, apprenant, formation, numero, date
        );
        table.setItems(rows);
        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS
        );

        search.textProperty().addListener(
                (obs, oldValue, newValue) -> load()
        );

        generate.setOnAction(e -> openGenerateDialog());
        pdf.setOnAction(e -> generateSelectedPdf());
        delete.setOnAction(e -> deleteSelected());

        VBox top = new VBox(15, header, actions);
        top.setPadding(new Insets(0, 0, 15, 0));

        root.setTop(top);
        root.setCenter(table);

        load();

        return root;
    }

    private void load() {
        try {
            String value = search.getText();
            var certificates =
                    value == null || value.isBlank()
                            ? dao.findAll()
                            : dao.find(value);

            rows.clear();

            for (Certificate c : certificates) {
                rows.add(new CertificateRow(c));
            }

        } catch (Exception e) {
            Alerts.error("Certificats", e.getMessage());
        }
    }

    private void openGenerateDialog() {
        Dialog<Integer> dialog = InternalFormLayout.dialog(stage);
        dialog.setTitle("Générer un certificat");

        ButtonType generateButton =
                new ButtonType(
                        "Générer",
                        ButtonBar.ButtonData.OK_DONE
                );

        dialog.getDialogPane().getButtonTypes().addAll(
                generateButton,
                ButtonType.CANCEL
        );

        ComboBox<StudentChoice> students = new ComboBox<>();
        students.setPrefWidth(350);

        loadStudents(students);

        Label studentLabel = new Label("Apprenant *");
        studentLabel.getStyleClass().add("internal-form-label");
        studentLabel.setLabelFor(students);
        Label help = new Label("La formation sera automatiquement récupérée depuis la cohorte de l’apprenant.");
        help.setWrapText(true);
        VBox box = new VBox(
                10,
                studentLabel,
                students,
                help
        );
        box.setPadding(new Insets(15));

        dialog.getDialogPane().setContent(box);

        Button generate =
                (Button) dialog.getDialogPane()
                        .lookupButton(generateButton);

        generate.addEventFilter(
                javafx.event.ActionEvent.ACTION,
                event -> {
                    if (students.getValue() == null) {
                        event.consume();
                        Alerts.error(
                                "Validation",
                                "Veuillez sélectionner un apprenant."
                        );
                    }
                }
        );

        dialog.setResultConverter(button ->
                button == generateButton && students.getValue() != null
                        ? students.getValue().id
                        : null
        );

        dialog.showAndWait().ifPresent(studentId -> {
            try {
                dao.generate(studentId);
                load();

                Alerts.info(
                        "Certificat",
                        "Certificat généré avec succès."
                );

            } catch (Exception e) {
                Alerts.error("Certificat", e.getMessage());
            }
        });
    }

    private void loadStudents(
            ComboBox<StudentChoice> combo
    ) {
        String sql =
                "SELECT s.id, s.matricule, s.nom, s.prenom " +
                "FROM apprenants s " +
                "JOIN cohortes c ON c.id = s.cohort_id " +
                "JOIN formations f ON f.id = c.formation_id " +
                "WHERE NOT EXISTS (" +
                "  SELECT 1 FROM certificats cert " +
                "  WHERE cert.student_id = s.id" +
                ") " +
                "ORDER BY s.nom, s.prenom";

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                combo.getItems().add(
                        new StudentChoice(
                                rs.getInt("id"),
                                rs.getString("matricule"),
                                rs.getString("nom"),
                                rs.getString("prenom")
                        )
                );
            }

        } catch (Exception e) {
            Alerts.error(
                    "Certificats",
                    "Impossible de charger les apprenants : "
                            + e.getMessage()
            );
        }
    }

    private void generateSelectedPdf() {
        CertificateRow selected =
                table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            Alerts.error(
                    "Certificats",
                    "Veuillez sélectionner un certificat à exporter."
            );
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Enregistrer le certificat PDF");
        chooser.setInitialFileName(
                selected.certificate.numero() + ".pdf"
        );
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Fichier PDF", "*.pdf")
        );

        var file = chooser.showSaveDialog(stage);
        if (file == null) return;

        try {
            CertificatePdfService.generate(
                    selected.certificate,
                    file.toPath()
            );

            Alerts.info(
                    "Certificat",
                    "Le certificat PDF a été généré avec succès."
            );
        } catch (Exception e) {
            Alerts.error(
                    "Certificat PDF",
                    "Impossible de générer le PDF : " + e.getMessage()
            );
        }
    }

    private void deleteSelected() {
        CertificateRow selected =
                table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            Alerts.error(
                    "Certificats",
                    "Veuillez sélectionner un certificat."
            );
            return;
        }

        if (MaterialDialog.confirmDanger("Supprimer le certificat",
                "Voulez-vous supprimer ce certificat ? Cette action est définitive.", "Supprimer")) {
            try {
                dao.delete(selected.certificate.id());
                load();
            } catch (Exception e) {
                Alerts.error(
                        "Certificats",
                        e.getMessage()
                );
            }
        }
    }

    private static class StudentChoice {
        final int id;
        final String matricule;
        final String nom;
        final String prenom;

        StudentChoice(
                int id,
                String matricule,
                String nom,
                String prenom
        ) {
            this.id = id;
            this.matricule = matricule;
            this.nom = nom;
            this.prenom = prenom;
        }

        @Override
        public String toString() {
            return matricule + " - " + prenom + " " + nom;
        }
    }

    private static class CertificateRow {
        final Certificate certificate;
        final javafx.beans.property.StringProperty matricule =
                new javafx.beans.property.SimpleStringProperty();
        final javafx.beans.property.StringProperty apprenant =
                new javafx.beans.property.SimpleStringProperty();
        final javafx.beans.property.StringProperty formation =
                new javafx.beans.property.SimpleStringProperty();
        final javafx.beans.property.StringProperty numero =
                new javafx.beans.property.SimpleStringProperty();
        final javafx.beans.property.StringProperty date =
                new javafx.beans.property.SimpleStringProperty();

        CertificateRow(Certificate c) {
            certificate = c;
            matricule.set(c.matricule());
            apprenant.set(c.prenom() + " " + c.nom());
            formation.set(c.formation());
            numero.set(c.numero());
            date.set(c.dateGeneration().toString());
        }
    }
}
