package com.edumanage.ui;
import com.edumanage.config.Database;
import com.edumanage.dao.PaymentDAO;
import com.edumanage.dao.PaymentObligationDAO;
import com.edumanage.model.Payment;
import com.edumanage.model.PaymentObligation;
import com.edumanage.model.User;

import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.LineSeparator;
import com.itextpdf.kernel.pdf.canvas.draw.SolidLine;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.UnitValue;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.HashMap;
import java.util.Map;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class PaymentView {

    private final Stage stage;
    private final User user;

    private final PaymentDAO paymentDAO = new PaymentDAO();
    private final PaymentObligationDAO obligationDAO = new PaymentObligationDAO();

    private final TableView<PaymentObligation> obligationsTable = new TableView<>();
    private final ObservableList<PaymentObligation> obligationRows = FXCollections.observableArrayList();
    private final DateTimeFormatter dateTimeFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final TableView<PaymentRow> table = new TableView<>();

    private final TextField searchField = new TextField();

    private final Label totalDuLabel =
            new Label("0 FCFA");

    private final Label totalPayeLabel =
            new Label("0 FCFA");

    private final Label totalResteLabel =
            new Label("0 FCFA");

    private final Label nombrePaiementsLabel =
            new Label("0");

    private final ObservableList<PaymentRow> rows =
            FXCollections.observableArrayList();

    private final NumberFormat money =
            NumberFormat.getNumberInstance(Locale.FRANCE);

    public PaymentView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
        money.setMaximumFractionDigits(0);
    }

    private static Label sectionTitle(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size:18px;-fx-font-weight:bold;-fx-text-fill:#211b34;");
        return label;
    }

    public Parent build() {

        BorderPane root = new BorderPane();
        root.getStyleClass().add("edumanage-root");
        root.setPadding(new Insets(24));

        // ============================
        // HEADER
        // ============================

        Button back =
                new Button("← Retour au tableau de bord");

        back.setOnAction(e -> dashboard());

        Label title =
                new Label("Gestion des paiements");

        title.setStyle(
                "-fx-font-size:25px;" +
                "-fx-font-weight:bold;" +
                "-fx-text-fill:#172554;"
        );

        HBox header =
                new HBox(15, back, title);

        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(0, 0, 18, 0));
        header.getStyleClass().add("edumanage-page-header");

        // Paiements des candidatures, avec les boutons d'action en haut.
        // Les statistiques de scolarité sont affichées sur le tableau de bord comptable.
        PaiementsCandidaturesView candidaturesView = new PaiementsCandidaturesView(stage, user, true);
        Parent candidatures = candidaturesView.build();

        Button add = new Button("+ Ajouter un nouveau paiement");
        add.setOnAction(e -> openForm(null));

        // Plus de tableau à l'écran : chaque bouton demande de choisir le paiement concerné.
        Button edit = new Button("Modifier");
        edit.setOnAction(e -> choisirPaiement("Modifier un paiement").ifPresent(this::openForm));

        Button delete = new Button("Supprimer");
        delete.setOnAction(e -> choisirPaiement("Supprimer un paiement").ifPresent(this::deleteSelected));

        Button receipt = new Button("🧾 Générer le reçu");
        receipt.setOnAction(e -> choisirPaiement("Générer le reçu").ifPresent(this::generateReceipt));

        TextField rechercheCandidats = candidaturesView.recherche();
        rechercheCandidats.setPrefWidth(220);
        rechercheCandidats.setMinWidth(150);
        HBox.setHgrow(rechercheCandidats, Priority.SOMETIMES);

        // Une seule ligne : « Envoyer à l'administrateur » reste aligné juste après « Générer le reçu ».
        HBox envoyer = candidaturesView.actions();
        envoyer.setAlignment(Pos.CENTER_LEFT);
        envoyer.getChildren().forEach(n -> n.setStyle(n.getStyle()
                .replace("-fx-padding:10 16 10 16;", "-fx-padding:6 14 6 14;")));

        HBox actions = new HBox(8,
                rechercheCandidats, add, edit, delete, receipt, envoyer);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox historiqueContent = new VBox(15,
                sectionTitle("Paiements"),
                actions,
                candidatures);
        historiqueContent.setPadding(new Insets(15, 0, 20, 0));

        ScrollPane historiqueScroll = new ScrollPane(historiqueContent);
        historiqueScroll.setFitToWidth(true);
        historiqueScroll.setStyle("-fx-background-color:transparent;-fx-background:transparent;");

        Tab historiqueTab = new Tab("Historique", historiqueScroll);
        historiqueTab.setClosable(false);

        Tab paytechTab = new Tab("PayTech", buildPayTechContent());
        paytechTab.setClosable(false);

        TabPane tabs = new TabPane(historiqueTab, paytechTab);
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        root.setTop(header);
        root.setCenter(tabs);
        DashboardTheme.install(root);

        loadObligations();

        return root;
    }

    // ============================
    // ONGLET PAYTECH
    // ============================

    private VBox buildPayTechContent() {
        Label info = new Label(
                "Consultation des obligations de paiement PayTech. " +
                "Les statuts sont mis à jour après confirmation serveur et ne sont pas modifiables ici."
        );
        info.setWrapText(true);
        info.setStyle("-fx-text-fill:#6b7280; -fx-font-size:12px;");


        TableColumn<PaymentObligation, String> refCol = new TableColumn<>("Référence inscription");
        refCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().inscriptionReference()));
        TableColumn<PaymentObligation, String> candidatCol = new TableColumn<>("Candidat");
        candidatCol.setCellValueFactory(c -> new SimpleStringProperty(
                safe(c.getValue().prenom()) + " " + safe(c.getValue().nom())));
        TableColumn<PaymentObligation, String> emailCol = new TableColumn<>("Email / Téléphone");
        emailCol.setCellValueFactory(c -> new SimpleStringProperty(
                safe(c.getValue().email()) + " / " + safe(c.getValue().telephone())));
        TableColumn<PaymentObligation, String> formationCol = new TableColumn<>("Formation");
        formationCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().formationNom()));
        TableColumn<PaymentObligation, String> montantCol = new TableColumn<>("Montant dû");
        montantCol.setCellValueFactory(c -> new SimpleStringProperty(
                formatMoney(c.getValue().montantDu().doubleValue())));
        TableColumn<PaymentObligation, String> statutCol = new TableColumn<>("Statut obligation");
        statutCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().statut()));
        TableColumn<PaymentObligation, String> dateCol = new TableColumn<>("Créée le");
        dateCol.setCellValueFactory(c -> new SimpleStringProperty(formatDateTime(c.getValue().dateCreation())));
        obligationsTable.getColumns().setAll(refCol, candidatCol, emailCol, formationCol, montantCol, statutCol, dateCol);
        obligationsTable.setItems(obligationRows);
        obligationsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        obligationsTable.setPrefHeight(260);

        Label obligationsTitle = new Label("Obligations de paiement");
        obligationsTitle.setStyle("-fx-font-size:16px; -fx-font-weight:bold;");

        VBox content = new VBox(12, info, obligationsTitle, obligationsTable);
        content.setPadding(new Insets(18, 0, 0, 0));
        content.getStyleClass().add("edumanage-content");
        VBox.setVgrow(obligationsTable, Priority.ALWAYS);
        return content;
    }

    private void loadObligations() {
        try {
            obligationRows.setAll(obligationDAO.findAll());
        } catch (Exception ex) {
            error("Impossible de charger les obligations PayTech : " + ex.getMessage());
        }
    }

    private String statutHistorique(Payment payment) {
        // Les anciennes lignes incomplètes restent en base, mais le statut PARTIEL
        // n'est plus présenté dans l'interface : elles apparaissent EN ATTENTE.
        return payment.montantPaye() >= payment.montantDu() ? "PAYÉ" : "EN ATTENTE";
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String modeHistorique(String mode) {
        if (mode == null || mode.isBlank()) return "";
        // Les anciennes opérations en espèces restent conservées en base,
        // mais ce moyen n'est plus proposé ni affiché comme moyen courant.
        return "Espèces".equalsIgnoreCase(mode.trim()) ? "Ancien mode" : mode;
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? "" : value.format(dateTimeFormat);
    }

    // ============================
    // CARTE STATISTIQUE
    // ============================

    private VBox statCard(
            String title,
            Label value
    ) {

        Label titleLabel =
                new Label(title);

        titleLabel.setStyle(
                "-fx-font-size:12px;" +
                "-fx-text-fill:#6b7280;"
        );

        value.setStyle(
                "-fx-font-size:18px;" +
                "-fx-font-weight:bold;" +
                "-fx-text-fill:#172033;"
        );

        VBox card =
                new VBox(
                        5,
                        titleLabel,
                        value
                );

        card.setPadding(
                new Insets(
                        12,
                        18,
                        12,
                        18
                )
        );

        card.setPrefWidth(190);

        card.getStyleClass().add("internal-list-card");

        return card;
    }

    // ============================
    // CHARGER LES PAIEMENTS
    // ============================

    private void loadPayments() {

        try {

            String search =
                    searchField.getText();

            List<Payment> payments =
                    (search == null ||
                            search.isBlank())
                            ? paymentDAO.findAll()
                            : paymentDAO.search(search);

            rows.clear();

            double totalDu = 0;
            double totalPaye = 0;
            double totalReste = 0;

            for (Payment p : payments) {

                StudentInfo student =
                        findStudent(
                                p.studentId()
                        );

                totalDu += p.montantDu();
                totalPaye += p.montantPaye();
                totalReste += p.reste();

                rows.add(
                        new PaymentRow(
                                p,
                                student.matricule(),
                                student.nom() +
                                        " " +
                                        student.prenom(),
                                formatMoney(
                                        p.montantDu()
                                ),
                                formatMoney(
                                        p.montantPaye()
                                ),
                                formatMoney(
                                        p.reste()
                                ),
                                p.datePaiement() == null
                                        ? ""
                                        : p.datePaiement()
                                        .toString(),
                                modeHistorique(p.modePaiement()),
                                statutHistorique(p)
                        )
                );
            }

            totalDuLabel.setText(
                    formatMoney(totalDu)
            );

            totalPayeLabel.setText(
                    formatMoney(totalPaye)
            );

            totalResteLabel.setText(
                    formatMoney(totalReste)
            );

            nombrePaiementsLabel.setText(
                    String.valueOf(
                            payments.size()
                    )
            );

        } catch (Exception e) {

            error(
                    "Paiements : " +
                            e.getMessage()
            );
        }
    }

    // ============================
    // RECHERCHER UN APPRENANT
    // ============================

    private StudentInfo findStudent(
            int studentId
    ) throws Exception {

        String sql =
                "SELECT matricule, nom, prenom " +
                "FROM apprenants WHERE id = ?";

        try (
                Connection c =
                        Database.getConnection();

                PreparedStatement ps =
                        c.prepareStatement(sql)
        ) {

            ps.setInt(1, studentId);

            try (
                    ResultSet rs =
                            ps.executeQuery()
            ) {

                if (rs.next()) {

                    return new StudentInfo(
                            rs.getString("matricule"),
                            rs.getString("nom"),
                            rs.getString("prenom")
                    );
                }
            }
        }

        return new StudentInfo(
                String.valueOf(studentId),
                "Inconnu",
                ""
        );
    }

    // ============================
    // FORMULAIRE PAIEMENT
    // ============================

    private void openForm(
            Payment existing
    ) {

        Dialog<Payment> dialog =
                InternalFormLayout.dialog(stage);

        dialog.setTitle(
                existing == null
                        ? "Ajouter un paiement"
                        : "Modifier un paiement"
        );

        ButtonType saveButton =
                new ButtonType(
                        "Enregistrer",
                        ButtonBar.ButtonData.OK_DONE
                );

        dialog.getDialogPane()
                .getButtonTypes()
                .addAll(
                        saveButton,
                        ButtonType.CANCEL
                );

        ComboBox<StudentChoice> studentBox =
                new ComboBox<>();

        studentBox.setPrefWidth(300);

        TextField montantDu =
                new TextField();

        montantDu.setPromptText(
                "Ex : 150000"
        );

        TextField montantPaye =
                new TextField();

        montantPaye.setPromptText(
                "Ex : 50000"
        );

        DatePicker datePicker =
                new DatePicker(
                        existing != null &&
                                existing.datePaiement() != null
                                ? existing.datePaiement()
                                : LocalDate.now()
                );

        ComboBox<String> modeBox =
                new ComboBox<>();

        modeBox.getItems().addAll(
                "Wave",
                "Orange Money",
                "Virement",
                "Carte"
        );

        loadStudents(studentBox);

        if (existing != null) {

            selectStudent(
                    studentBox,
                    existing.studentId()
            );

            montantDu.setText(
                    String.valueOf(
                            existing.montantDu()
                    )
            );

            montantPaye.setText(
                    String.valueOf(
                            existing.montantPaye()
                    )
            );

            modeBox.setValue(
                    existing.modePaiement()
            );
        }

        GridPane grid =
                InternalFormLayout.grid();

        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(
                new Insets(10)
        );

        grid.add(
                new Label("Apprenant *"),
                0,
                0
        );

        grid.add(
                studentBox,
                1,
                0
        );

        grid.add(
                new Label("Montant dû *"),
                0,
                1
        );

        grid.add(
                montantDu,
                1,
                1
        );

        grid.add(
                new Label("Montant payé *"),
                0,
                2
        );

        grid.add(
                montantPaye,
                1,
                2
        );

        grid.add(
                new Label("Date *"),
                0,
                3
        );

        grid.add(
                datePicker,
                1,
                3
        );

        grid.add(
                new Label("Mode de paiement"),
                0,
                4
        );

        grid.add(
                modeBox,
                1,
                4
        );

        dialog.getDialogPane()
                .setContent(grid);

        Button save =
                (Button)
                        dialog.getDialogPane()
                                .lookupButton(
                                        saveButton
                                );

        save.addEventFilter(
                javafx.event.ActionEvent.ACTION,
                event -> {

                    try {

                        if (studentBox.getValue()
                                == null) {

                            throw new IllegalArgumentException(
                                    "Veuillez sélectionner un apprenant."
                            );
                        }

                        double du =
                                parseAmount(
                                        montantDu.getText()
                                );

                        double paye =
                                parseAmount(
                                        montantPaye.getText()
                                );

                        if (du <= 0) {

                            throw new IllegalArgumentException(
                                    "Le montant dû doit être positif."
                            );
                        }

                        if (paye < 0) {

                            throw new IllegalArgumentException(
                                    "Le montant payé ne peut pas être négatif."
                            );
                        }

                        if (paye != du) {
                            throw new IllegalArgumentException(
                                    "Le paiement doit être réglé en totalité. Aucun paiement partiel n'est autorisé."
                            );
                        }

                        if (modeBox.getValue() == null || modeBox.getValue().isBlank()) {
                            throw new IllegalArgumentException(
                                    "Veuillez sélectionner un moyen de paiement."
                            );
                        }

                        if (datePicker.getValue()
                                == null) {

                            throw new IllegalArgumentException(
                                    "Veuillez sélectionner une date."
                            );
                        }

                        Payment payment =
                                new Payment(
                                        existing == null
                                                ? 0
                                                : existing.id(),

                                        studentBox
                                                .getValue()
                                                .id,

                                        du,
                                        paye,

                                        datePicker
                                                .getValue(),

                                        modeBox
                                                .getValue()
                                );

                        paymentDAO.save(
                                payment
                        );

                    } catch (Exception ex) {

                        event.consume();

                        error(
                                "Validation : " +
                                        ex.getMessage()
                        );
                    }
                }
        );

        dialog.setResultConverter(
                button -> {

                    if (button == saveButton) {
                        return existing;
                    }

                    return null;
                }
        );

        dialog.showAndWait();

        loadPayments();
    }

    // ============================
    // CHARGER LES APPRENANTS
    // ============================

    private void loadStudents(
            ComboBox<StudentChoice> combo
    ) {

        String sql =
                "SELECT id, matricule, nom, prenom " +
                "FROM apprenants WHERE cohort_id IS NOT NULL ORDER BY nom, prenom";

        try (
                Connection c =
                        Database.getConnection();

                PreparedStatement ps =
                        c.prepareStatement(sql);

                ResultSet rs =
                        ps.executeQuery()
        ) {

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

            error(
                    "Impossible de charger les apprenants : " +
                            e.getMessage()
            );
        }
    }

    // ============================
    // SELECTIONNER APPRENANT
    // ============================

    private void selectStudent(
            ComboBox<StudentChoice> combo,
            int studentId
    ) {

        for (StudentChoice s :
                combo.getItems()) {

            if (s.id == studentId) {

                combo.setValue(s);

                return;
            }
        }
    }

    // ============================
    // SUPPRIMER PAIEMENT
    // ============================

    /** Fenêtre de choix d'un paiement de scolarité (avec recherche par nom, matricule ou date). */
    private java.util.Optional<Payment> choisirPaiement(String titre) {
        List<Payment> payments;
        try {
            payments = paymentDAO.findAll();
        } catch (Exception ex) {
            error("Paiements : " + ex.getMessage());
            return java.util.Optional.empty();
        }
        if (payments.isEmpty()) {
            error("Aucun paiement enregistré.");
            return java.util.Optional.empty();
        }

        Map<Payment, String> libelles = new HashMap<>();
        for (Payment p : payments) {
            String eleve;
            try {
                StudentInfo s = findStudent(p.studentId());
                eleve = s.matricule() + " - " + s.prenom() + " " + s.nom();
            } catch (Exception ex) {
                eleve = "Apprenant #" + p.studentId();
            }
            libelles.put(p, eleve + " • " + formatMoney(p.montantPaye())
                    + (p.datePaiement() == null ? "" : " • " + p.datePaiement()));
        }

        ObservableList<Payment> tous = FXCollections.observableArrayList(payments);
        ListView<Payment> liste = new ListView<>(tous);
        liste.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Payment p, boolean empty) {
                super.updateItem(p, empty);
                setText(empty || p == null ? null : libelles.get(p));
            }
        });
        liste.setPrefSize(520, 300);

        TextField filtre = new TextField();
        filtre.setPromptText("Rechercher matricule, nom, prénom ou date...");
        filtre.textProperty().addListener((obs, a, texte) -> {
            String t = texte == null ? "" : texte.trim().toLowerCase(Locale.ROOT);
            liste.setItems(t.isEmpty() ? tous : tous.filtered(
                    p -> libelles.get(p).toLowerCase(Locale.ROOT).contains(t)));
        });

        Dialog<Payment> dialog = new Dialog<>();
        dialog.initOwner(stage);
        dialog.setTitle(titre);
        dialog.setHeaderText("Sélectionnez le paiement");
        ButtonType ok = new ButtonType("Valider", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);
        dialog.getDialogPane().setContent(new VBox(10, filtre, liste));

        Button valider = (Button) dialog.getDialogPane().lookupButton(ok);
        valider.disableProperty().bind(liste.getSelectionModel().selectedItemProperty().isNull());
        liste.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2 && liste.getSelectionModel().getSelectedItem() != null) {
                valider.fire();
            }
        });

        dialog.setResultConverter(b -> b == ok ? liste.getSelectionModel().getSelectedItem() : null);
        return dialog.showAndWait();
    }

    private void deleteSelected(Payment selected) {

        if (MaterialDialog.confirmDanger("Supprimer le paiement",
                "Voulez-vous supprimer ce paiement ? Cette action est définitive.", "Supprimer")) {
            try {
                paymentDAO.delete(selected.id());
                loadPayments();
            } catch (Exception e) {
                error("Suppression : " + e.getMessage());
            }
        }
    }

    // ============================
    // GÉNÉRER LE REÇU PDF
    // ============================

    private void generateReceipt(Payment payment) {

        // Le reçu est disponible uniquement lorsque la totalité
        // du montant dû a été payée.
        if (payment.montantPaye() < payment.montantDu()) {
            MaterialDialog.warning("Paiement incomplet",
                    "Le reçu ne peut être généré que lorsque la totalité du montant dû a été payée.");

            return;
        }

        StudentInfo student;

        try {
            student = findStudent(payment.studentId());
        } catch (Exception ex) {
            error(
                    "Impossible de récupérer les informations de l'apprenant : " +
                            ex.getMessage()
            );
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Enregistrer le reçu de paiement");
        fileChooser.setInitialFileName(
                "Recu_" +
                        student.matricule() +
                        "_" +
                        payment.id() +
                        ".pdf"
        );

        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "Fichier PDF",
                        "*.pdf"
                )
        );

        File file = fileChooser.showSaveDialog(stage);

        if (file == null) {
            return;
        }

        try {
            com.edumanage.service.ReceiptPdfService.generate(file, new com.edumanage.service.ReceiptPdfService.Recu(
                    String.valueOf(payment.id()),
                    student.matricule(),
                    student.nom(),
                    student.prenom(),
                    "Frais de scolarité",
                    payment.datePaiement() == null ? "" : payment.datePaiement().toString(),
                    payment.montantDu(),
                    payment.montantPaye(),
                    modeHistorique(payment.modePaiement()),
                    statutHistorique(payment),
                    user.prenom() + " " + user.nom()));

            MaterialDialog.success("Génération réussie", "Le reçu PDF a été généré avec succès.");

        } catch (Exception ex) {
            error(
                    "Impossible de générer le reçu PDF : " +
                            ex.getMessage()
            );
        }
    }

    // ============================
    // PARSER MONTANT
    // ============================

    private double parseAmount(
            String value
    ) {

        if (value == null ||
                value.isBlank()) {

            throw new IllegalArgumentException(
                    "Veuillez renseigner le montant."
            );
        }

        return Double.parseDouble(
                value.trim()
                        .replace(",", ".")
        );
    }

    // ============================
    // FORMAT MONNAIE
    // ============================

    private String formatMoney(
            double value
    ) {

        return money.format(value) +
                " FCFA";
    }

    // ============================
    // RETOUR DASHBOARD
    // ============================

    private void dashboard() {
        DashboardNavigation.showHome(stage, user);
    }

    // ============================
    // MESSAGE ERREUR
    // ============================

    private void error(
            String message
    ) {

        MaterialDialog.error("Erreur", message);
    }

    // ============================
    // INFORMATIONS ÉTUDIANT
    // ============================

    private record StudentInfo(
            String matricule,
            String nom,
            String prenom
    ) {
    }

    // ============================
    // CHOIX APPRENANT
    // ============================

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

            return matricule +
                    " - " +
                    prenom +
                    " " +
                    nom;
        }
    }

    // ============================
    // LIGNE TABLEAU
    // ============================

    private static class PaymentRow {

        private final Payment payment;

        private final StringProperty matricule =
                new SimpleStringProperty();

        private final StringProperty apprenant =
                new SimpleStringProperty();

        private final StringProperty du =
                new SimpleStringProperty();

        private final StringProperty paye =
                new SimpleStringProperty();

        private final StringProperty reste =
                new SimpleStringProperty();

        private final StringProperty date =
                new SimpleStringProperty();

        private final StringProperty mode =
                new SimpleStringProperty();

        private final StringProperty statut =
                new SimpleStringProperty();

        PaymentRow(
                Payment payment,
                String matricule,
                String apprenant,
                String du,
                String paye,
                String reste,
                String date,
                String mode,
                String statut
        ) {

            this.payment = payment;

            this.matricule.set(
                    matricule
            );

            this.apprenant.set(
                    apprenant
            );

            this.du.set(
                    du
            );

            this.paye.set(
                    paye
            );

            this.reste.set(
                    reste
            );

            this.date.set(
                    date
            );

            this.mode.set(
                    mode
            );

            this.statut.set(
                    statut
            );
        }

        Payment payment() {
            return payment;
        }

        StringProperty matriculeProperty() {
            return matricule;
        }

        StringProperty apprenantProperty() {
            return apprenant;
        }

        StringProperty duProperty() {
            return du;
        }

        StringProperty payeProperty() {
            return paye;
        }

        StringProperty resteProperty() {
            return reste;
        }

        StringProperty dateProperty() {
            return date;
        }

        StringProperty modeProperty() {
            return mode;
        }

        StringProperty statutProperty() {
            return statut;
        }
    }
}
