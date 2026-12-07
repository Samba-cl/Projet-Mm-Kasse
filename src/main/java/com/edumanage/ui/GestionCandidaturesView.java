
package com.edumanage.ui;

import com.edumanage.dao.CandidatureDAO;
import com.edumanage.dao.CandidatureDAO.Candidature;
import com.edumanage.service.EmailService;
import com.edumanage.service.PayTechCandidatureService;
import com.edumanage.service.PayTechService;
import com.edumanage.model.User;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class GestionCandidaturesView {

    private final Stage stage;
    private final User user;

    private final CandidatureDAO dao = new CandidatureDAO();

    private final ObservableList<Candidature> rows =
            FXCollections.observableArrayList();

    private final TableView<Candidature> table = new TableView<>();
    private final TextField search = new TextField();
    private final ComboBox<String> statusFilter = new ComboBox<>();

    private final Label feedback = new Label();

    private final Label totalValue = statValue();
    private final Label pendingValue = statValue();
    private final Label approvedValue = statValue();
    private final Label rejectedValue = statValue();

    private List<Candidature> allRows = new ArrayList<>();

    public GestionCandidaturesView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color:#fcfbff;");
        root.setPadding(new Insets(24));
        boolean embedded = DashboardNavigation.hasWorkspace(stage);

        Label logo = new Label("E");
        logo.setMinSize(42, 42);
        logo.setAlignment(Pos.CENTER);
        logo.setStyle(
                "-fx-background-color:#5141ad;" +
                "-fx-text-fill:white;" +
                "-fx-font-size:22px;" +
                "-fx-font-weight:bold;" +
                "-fx-background-radius:12;"
        );

        Label brand = new Label(AppBrand.NAME);
        brand.setStyle(
                "-fx-font-size:18px;" +
                "-fx-font-weight:bold;" +
                "-fx-text-fill:#211b34;"
        );

        VBox brandBox = new VBox(
                2,
                brand,
                new Label("Administration des inscriptions")
        );

        HBox brandGroup = new HBox(12, logo, brandBox);
        brandGroup.setAlignment(Pos.CENTER_LEFT);

        Button back = new Button("← Tableau de bord");
        styleSecondary(back);

        back.setOnAction(e -> DashboardNavigation.showHome(stage, user));


        Button logout = new Button("Déconnexion");
        stylePrimary(logout);

        logout.setOnAction(e ->
                stage.setScene(
                        new Scene(new LoginView(stage).build(), 1200, 750)
                )
        );

        HBox right = new HBox(10, back, logout);
        right.setAlignment(Pos.CENTER_RIGHT);

        HBox header = new HBox(18, brandGroup, right);
        header.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(brandGroup, Priority.ALWAYS);
        header.setPadding(new Insets(0, 0, 22, 0));

        Label title = new Label("Gestion des candidatures");
        title.setStyle(
                "-fx-font-size:27px;" +
                "-fx-font-weight:bold;" +
                "-fx-text-fill:#211b34;"
        );

        Label subtitle = new Label(
                "Consultez, recherchez et traitez les demandes d’inscription."
        );

        subtitle.setStyle(
                "-fx-font-size:13px;" +
                "-fx-text-fill:#5d566d;"
        );

        VBox titleBlock = new VBox(6, title, subtitle);
        subtitle.setWrapText(true);
        HBox moduleHeader = new HBox(10, titleBlock);
        if (embedded) {
            HBox.setHgrow(titleBlock, Priority.ALWAYS);
        }

        HBox stats = new HBox(
                14,
                statCard("TOTAL DES DOSSIERS", totalValue, "#5141ad"),
                statCard("EN ATTENTE", pendingValue, "#ea580c"),
                statCard("VALIDÉES", approvedValue, "#16a34a"),
                statCard("REJETÉES", rejectedValue, "#dc2626")
        );

        for (javafx.scene.Node node : stats.getChildren()) {
            HBox.setHgrow(node, Priority.ALWAYS);
        }

        search.setPromptText(
                "Nom, numéro, e-mail ou téléphone"
        );

        search.setPrefHeight(38);

        statusFilter.setItems(
                FXCollections.observableArrayList(
                        "Tous les statuts",
                        "EN_ATTENTE",
                        "VALIDEE",
                        "REJETEE",
                        "PAYEE",
                        "TRANSMISE",
                        "INSCRITE"
                )
        );

        statusFilter.setValue("Tous les statuts");
        statusFilter.setPrefHeight(38);
        statusFilter.setMinWidth(170);

        Button find = new Button("Rechercher");
        stylePrimary(find);
        find.setOnAction(e -> applyFilters());

        Button reset = new Button("Réinitialiser");
        styleSecondary(reset);

        reset.setOnAction(e -> {
            search.clear();
            statusFilter.setValue("Tous les statuts");
            applyFilters();
        });

        search.setOnAction(e -> applyFilters());
        statusFilter.setOnAction(e -> applyFilters());

        // Même disposition que les autres pages : la recherche s'étire, les boutons suivent sur la même ligne.
        ActionButtons.primary(find);
        ActionButtons.neutral(reset);
        HBox filters = new HBox(10, search, statusFilter, find, reset);
        filters.setAlignment(Pos.CENTER_LEFT);
        search.setPrefWidth(265);
        HBox.setHgrow(search, Priority.ALWAYS);

        configureTable();

        VBox tableCard = new VBox(12);
        tableCard.setPadding(new Insets(18));

        tableCard.getStyleClass().add("internal-list-card");

        Label tableTitle = new Label("Liste des candidatures");
        tableTitle.setStyle(
                "-fx-font-size:16px;" +
                "-fx-font-weight:bold;" +
                "-fx-text-fill:#211b34;"
        );

        tableCard.getChildren().addAll(tableTitle, table);
        VBox.setVgrow(table, Priority.ALWAYS);

        table.setRowFactory(tv -> {
            TableRow<Candidature> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (!row.isEmpty() && event.getClickCount() == 2) {
                    table.getSelectionModel().select(row.getItem());
                    showDetails(row.getItem());
                }
            });
            return row;
        });

        feedback.setStyle(
                "-fx-text-fill:#475569;" +
                "-fx-font-size:12px;"
        );

        VBox content = new VBox(
                18,
                moduleHeader,
                stats,
                filters,
                tableCard,
                feedback
        );

        VBox.setVgrow(tableCard, Priority.ALWAYS);

        if (!embedded) root.setTop(header);
        root.setCenter(content);

        loadData();

        return root;
    }

    private void configureTable() {

        TableColumn<Candidature, String> id =
                col("N°", c -> String.valueOf(c.id));
        id.setMinWidth(48);
        id.setMaxWidth(68);

        TableColumn<Candidature, String> nom =
                col("Nom", c -> safe(c.nom));

        TableColumn<Candidature, String> prenom =
                col("Prénom", c -> safe(c.prenom));

        TableColumn<Candidature, String> formation =
                col("Formation", c -> safe(c.formation));

        TableColumn<Candidature, String> statut =
                col("Statut", c -> labelStatus(c.statut));

        table.getStyleClass().add("candidatures-table");
        table.getColumns().setAll(List.of(id, nom, prenom, formation, statut, actionsColumn()));

        table.setItems(rows);

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS
        );

        table.setPlaceholder(
                new Label("Aucune candidature ne correspond à votre recherche.")
        );

        table.setPrefHeight(360);
    }

    private TableColumn<Candidature, Candidature> actionsColumn() {
        TableColumn<Candidature, Candidature> column = new TableColumn<>("Actions");
        column.getStyleClass().add("candidature-actions-column");
        column.setSortable(false);
        column.setReorderable(false);
        column.setResizable(false);
        column.setMinWidth(156);
        column.setPrefWidth(156);
        column.setMaxWidth(156);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue()));
        column.setCellFactory(ignored -> new TableCell<>() {
            private final Button details = button("↗", "Voir le dossier", "details", GestionCandidaturesView.this::showDetails);
            private final Button approve = button("✓", "Valider la candidature", "approve", GestionCandidaturesView.this::approve);
            private final Button reject = button("×", "Rejeter la candidature", "reject", GestionCandidaturesView.this::reject);
            private final Button mail = button("✉", "Envoyer l’e-mail de validation", "mail", GestionCandidaturesView.this::sendMail);
            private final HBox actions = new HBox(5, details, approve, reject, mail);

            {
                actions.getStyleClass().add("candidature-actions");
                actions.setAlignment(Pos.CENTER_RIGHT);
                actions.addEventHandler(MouseEvent.MOUSE_CLICKED, MouseEvent::consume);
            }

            private Button button(String icon, String label, String style, Consumer<Candidature> action) {
                Button button = new Button(icon);
                button.getStyleClass().addAll("candidature-action", "candidature-" + style);
                button.setAccessibleText(label);
                button.setTooltip(new Tooltip(label));
                button.setOnAction(event -> {
                    Candidature item = getItem();
                    if (item != null && !isEmpty()) action.accept(item);
                });
                return button;
            }

            @Override
            protected void updateItem(Candidature item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                boolean pending = "EN_ATTENTE".equals(item.statut);
                approve.setDisable(!pending);
                reject.setDisable(!pending);
                mail.setDisable(!"VALIDEE".equals(item.statut));
                setGraphic(actions);
            }
        });
        return column;
    }

    private TableColumn<Candidature, String> col(
            String title,
            java.util.function.Function<Candidature, String> getter
    ) {

        TableColumn<Candidature, String> c =
                new TableColumn<>(title);

        c.setCellValueFactory(
                d -> new ReadOnlyStringWrapper(
                        getter.apply(d.getValue())
                )
        );

        return c;
    }

    private void loadData() {

        try {

            allRows = dao.rechercher("");

            totalValue.setText(String.valueOf(allRows.size()));

            pendingValue.setText(String.valueOf(
                    allRows.stream()
                            .filter(c -> "EN_ATTENTE".equals(c.statut))
                            .count()
            ));

            approvedValue.setText(String.valueOf(
                    allRows.stream()
                            .filter(c -> "VALIDEE".equals(c.statut))
                            .count()
            ));

            rejectedValue.setText(String.valueOf(
                    allRows.stream()
                            .filter(c -> "REJETEE".equals(c.statut))
                            .count()
            ));

            applyFilters();

        } catch (SQLException ex) {

            showError("Impossible de charger les candidatures.", ex);
        }
    }

    private void applyFilters() {

        String q = search.getText() == null
                ? ""
                : search.getText().trim().toLowerCase(Locale.ROOT);

        String selectedStatus = statusFilter.getValue();

        List<Candidature> filtered = allRows.stream()
                .filter(c -> {

                    boolean matchesText = q.isEmpty()
                            || String.valueOf(c.id).contains(q)
                            || safe(c.nom).toLowerCase(Locale.ROOT).contains(q)
                            || safe(c.prenom).toLowerCase(Locale.ROOT).contains(q)
                            || safe(c.email).toLowerCase(Locale.ROOT).contains(q)
                            || safe(c.telephone).toLowerCase(Locale.ROOT).contains(q)
                            || safe(c.formation).toLowerCase(Locale.ROOT).contains(q);

                    boolean matchesStatus =
                            selectedStatus == null
                            || selectedStatus.equals("Tous les statuts")
                            || selectedStatus.equals(c.statut);

                    return matchesText && matchesStatus;

                }).toList();

        rows.setAll(filtered);

        feedback.setText(
                filtered.size() +
                " candidature(s) affichée(s) sur " +
                allRows.size() + "."
        );
    }

    private void approve(Candidature c) {
        if (!"EN_ATTENTE".equals(c.statut)) {
            info("Seules les candidatures en attente peuvent être validées.");
            return;
        }

        if (c.email == null || c.email.isBlank()) {
            info("Cette candidature ne possède pas d'adresse e-mail.");
            return;
        }

        // Le montant à payer est le prix de la formation, fixé par le gestionnaire
        // à la création de la formation (écran Formations).
        double montant = c.prixFormation;
        if (montant < PayTechService.MONTANT_MINIMUM) {
            info((montant <= 0
                    ? "Le prix de la formation « " + c.formation + " » n'est pas encore fixé."
                    : "Le prix de la formation « " + c.formation + " » est inférieur au minimum de "
                            + PayTechService.MONTANT_MINIMUM + " FCFA accepté par PayTech.")
                    + "\n\nCorrigez-le dans l'écran Formations (bouton Modifier), "
                    + "puis validez à nouveau cette candidature.");
            return;
        }

        // Capacité de la formation : si elle est atteinte, la candidature ne peut
        // pas être validée ; on propose de la rejeter avec le motif correspondant.
        String places;
        try {
            com.edumanage.dao.FormationDAO formations = new com.edumanage.dao.FormationDAO();
            Integer capacite = formations.capacite(c.formationId);
            int occupees = formations.placesOccupees(c.formationId);
            if (capacite != null && occupees >= capacite) {
                proposerRejetCapacite(c, capacite);
                return;
            }
            places = capacite == null
                    ? "Places : capacité illimitée"
                    : "Places occupées : " + occupees + " / " + capacite
                            + " (reste " + (capacite - occupees) + ")";
        } catch (SQLException ex) {
            showError("Impossible de vérifier la capacité de la formation.", ex);
            return;
        }

        boolean confirme = MaterialDialog.builder(MaterialDialog.Kind.CONFIRM,
                        "Valider la candidature n°" + c.id + " ?")
                .items(java.util.List.of(
                        c.prenom + " " + c.nom,
                        "Formation : " + c.formation,
                        places,
                        "Montant à payer : "
                                + java.text.NumberFormat.getIntegerInstance(java.util.Locale.FRANCE)
                                .format(Math.round(montant)) + " FCFA"))
                .note("Le candidat recevra un e-mail de validation contenant le lien de paiement PayTech.")
                .ok("Valider")
                .cancel("Annuler")
                .show();

        if (!confirme) {
            return;
        }

        try {

            if (dao.valider(c.id, user.id(), montant)) {

                c.statut = "VALIDEE";
                c.montant = montant;

                feedback.setText("Candidature n°" + c.id
                        + " validée. Création du lien de paiement et envoi de l'e-mail en cours...");

                loadData();

                envoyerNotification(c, true, null);

            } else {

                info("La candidature n'est plus en attente.");
                loadData();
            }

        } catch (CandidatureDAO.CapaciteAtteinteException ex) {
            // La dernière place a été prise entre-temps.
            loadData();
            proposerRejetCapacite(c, ex.capacite);

        } catch (SQLException ex) {

            showError("Erreur lors de la validation.", ex);
        }
    }

    private void proposerRejetCapacite(Candidature c, int capacite) {
        boolean rejeter = MaterialDialog.builder(MaterialDialog.Kind.CONFIRM,
                        "Formation complète")
                .items(java.util.List.of(
                        "Formation : " + c.formation,
                        "Capacité : " + capacite + " places, toutes occupées"))
                .note("Cette candidature ne peut pas être validée. "
                        + "Voulez-vous la rejeter avec le motif « capacité atteinte » ?")
                .ok("Rejeter")
                .cancel("Annuler")
                .show();
        if (rejeter) {
            reject(c, CandidatureDAO.motifCapaciteAtteinte(c.formation));
        }
    }

    private void reject(Candidature c) {
        reject(c, null);
    }

    private void reject(Candidature c, String motifPropose) {
        if (!"EN_ATTENTE".equals(c.statut)) {
            info("Seules les candidatures en attente peuvent être rejetées.");
            return;
        }

        if (c.email == null || c.email.isBlank()) {
            info("Cette candidature ne possède pas d'adresse e-mail.");
            return;
        }

        TextInputDialog d = InternalFormLayout.textInput(stage);

        d.setTitle("Rejeter une candidature");

        d.setHeaderText(
                "Candidature n°" + c.id +
                " — " + c.prenom + " " + c.nom
        );

        d.setContentText("Motif du rejet :");
        if (motifPropose != null) {
            d.getEditor().setText(motifPropose);
        }

        Optional<String> result = d.showAndWait();

        if (result.isEmpty()) {
            return;
        }

        if (result.get().isBlank()) {
            info("Le motif du rejet est obligatoire.");
            return;
        }

        try {

            if (dao.rejeter(c.id, user.id(), result.get().trim())) {

                feedback.setText(
                        "Candidature rejetée. Envoi de l'e-mail en cours..."
                );

                loadData();

                envoyerNotification(c, false, result.get().trim());

            } else {

                info("La candidature n'est plus en attente.");
                loadData();
            }

        } catch (SQLException ex) {

            showError("Erreur lors du rejet.", ex);
        }
    }

    private void sendMail(Candidature c) {
        if (!"VALIDEE".equals(c.statut)) {
            info("L'e-mail de validation ne peut être envoyé que pour une candidature validée.");
            return;
        }
        if (c.email == null || c.email.isBlank()) {
            info("Cette candidature ne possède pas d'adresse e-mail.");
            return;
        }
        feedback.setText("Envoi de l'e-mail à " + c.email + " en cours...");
        envoyerNotification(c, true, null);
    }

    /**
     * Envoi des notifications en arrière-plan.
     * Affiche le détail complet de l'erreur en cas d'échec.
     */
    private void envoyerNotification(
            Candidature c,
            boolean acceptee,
            String motif
    ) {
        System.out.println(">>> DASHBOARD : envoyerNotification() appelée");

        CompletableFuture.runAsync(() -> {

            try {

                System.out.println("\n========== TEST ENVOI EMAIL ==========");

                System.out.println("Destinataire : " + c.email);

                System.out.println(
                        "Décision : " +
                        (acceptee ? "ACCEPTÉE" : "REJETÉE")
                );

                // Candidature acceptée : l'e-mail contient le lien de paiement PayTech
                // (le lien encore en attente est réutilisé s'il existe déjà).
                String lienPaiement = null;
                if (acceptee) {
                    if (!PayTechService.estConfigure()) {
                        throw new IllegalStateException(
                                "PayTech n'est pas configuré (fichier paytech.properties) : "
                                        + "impossible de créer le lien de paiement. "
                                        + "L'e-mail n'a pas été envoyé.");
                    }
                    lienPaiement = new PayTechCandidatureService().lienPaiement(c);
                }

                System.out.println("Connexion au serveur SMTP...");

                EmailService.envoyerDecisionCandidature(
                        c.email,
                        c.prenom,
                        c.nom,
                        c.formation,
                        acceptee,
                        motif,
                        lienPaiement,
                        c.montant
                );

                System.out.println("EMAIL ENVOYÉ AVEC SUCCÈS");

                Platform.runLater(() -> {

                    feedback.setText(
                            "E-mail envoyé avec succès à " + c.email
                    );

                    MaterialDialog.success(
                            "Envoi réussi !",
                            "La décision a été envoyée par e-mail à :\n" + c.email
                    );
                });

            } catch (Exception ex) {

                System.err.println("\n========== ERREUR SMTP ==========");

                System.err.println(
                        "Type : " + ex.getClass().getName()
                );

                System.err.println(
                        "Message : " + ex.getMessage()
                );

                ex.printStackTrace();

                Platform.runLater(() -> {

                    feedback.setText(
                            "Échec de l'envoi de l'e-mail à " + c.email
                    );

                    MaterialDialog.error(
                            "L'e-mail n'a pas été envoyé",
                            "Destinataire : " + c.email +
                            "\nDécision : " +
                            (acceptee ? "Acceptation" : "Rejet") +
                            "\nType d'erreur : " +
                            ex.getClass().getSimpleName() +
                            "\nDétail : " + ex.getMessage() +
                            "\n\nConsultez également la console CMD."
                    );
                });
            }
        });

    }

    private void showDetails(Candidature c) {

        if (c == null) {
            return;
        }

        Dialog<ButtonType> dialog = InternalFormLayout.dialog(stage);
        dialog.setTitle("Dossier du candidat");
        dialog.setHeaderText("Candidature n°" + c.id + " — "
                + safe(c.prenom) + " " + safe(c.nom));

        ButtonType approveType = new ButtonType(
                "Valider la candidature", ButtonBar.ButtonData.YES);
        ButtonType rejectType = new ButtonType(
                "Rejeter la candidature", ButtonBar.ButtonData.NO);
        ButtonType sendMailType = new ButtonType(
                "Envoyer l'e-mail de validation", ButtonBar.ButtonData.OK_DONE);
        ButtonType closeType = new ButtonType(
                "Fermer", ButtonBar.ButtonData.CANCEL_CLOSE);

        if ("EN_ATTENTE".equals(c.statut)) {
            dialog.getDialogPane().getButtonTypes().addAll(
                    approveType, rejectType, closeType);
        } else if ("VALIDEE".equals(c.statut)) {
            dialog.getDialogPane().getButtonTypes().addAll(
                    sendMailType, closeType);
        } else {
            dialog.getDialogPane().getButtonTypes().add(closeType);
        }

        GridPane details = InternalFormLayout.grid();
        details.setHgap(18);
        details.setVgap(12);
        details.setPadding(new Insets(12, 8, 12, 8));

        addDetail(details, 0, "Numéro de candidature", String.valueOf(c.id));
        addDetail(details, 1, "Nom", safe(c.nom));
        addDetail(details, 2, "Prénom", safe(c.prenom));
        addDetail(details, 3, "Adresse e-mail", safe(c.email));
        addDetail(details, 4, "Téléphone", safe(c.telephone));
        addDetail(details, 5, "Formation demandée", safe(c.formation));
        addDetail(details, 6, "Statut", labelStatus(c.statut));
        // Le montant du dossier n'est fixé qu'à la validation : avant, on affiche
        // le prix actuel de la formation demandée.
        double montantAffiche = c.montant > 0 ? c.montant : c.prixFormation;
        addDetail(details, 7, "Montant à payer",
                String.format(Locale.FRANCE, "%,.0f FCFA", montantAffiche));
        addDetail(details, 8, "Date de candidature", safe(c.dateCandidature));

        dialog.getDialogPane().setContent(details);
        dialog.getDialogPane().setPrefWidth(520);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == approveType) {
            approve(c);
        } else if (result.isPresent() && result.get() == rejectType) {
            reject(c);
        } else if (result.isPresent() && result.get() == sendMailType) {
            sendMail(c);
        }
    }

    private void addDetail(GridPane grid, int row, String label, String value) {
        Label name = new Label(label + " :");
        name.setStyle("-fx-font-weight:bold;-fx-text-fill:#334155;");
        Label content = new Label(value.isBlank() ? "Non renseigné" : value);
        content.setWrapText(true);
        content.setStyle("-fx-text-fill:#0f172a;");
        grid.add(name, 0, row);
        grid.add(content, 1, row);
    }

    private VBox statCard(
            String title,
            Label value,
            String accent
    ) {

        // Modèle commun des cartes de statistiques (voir StatCards).
        return StatCards.card(title, value, accent);
    }

    private Label statValue() {

        Label l = new Label("0");

        l.setStyle(
                "-fx-text-fill:#211b34;" +
                "-fx-font-size:25px;" +
                "-fx-font-weight:bold;"
        );

        return l;
    }

    private void stylePrimary(Button b) {

        b.setStyle(
                "-fx-background-color:#5141ad;" +
                "-fx-text-fill:white;" +
                "-fx-font-weight:bold;" +
                "-fx-background-radius:22;" +
                "-fx-padding:10 14 10 14;"
        );
    }

    private void styleSecondary(Button b) {

        b.setStyle(
                "-fx-background-color:white;" +
                "-fx-text-fill:#3f307e;" +
                "-fx-border-color:#c5b8df;" +
                "-fx-background-radius:22;" +
                "-fx-border-radius:22;" +
                "-fx-padding:9 13 9 13;"
        );
    }

    private String labelStatus(String s) {

        return "VALIDEE".equals(s)
                ? "Validée"
                : "REJETEE".equals(s)
                ? "Rejetée"
                : "PAYEE".equals(s)
                ? "Payée"
                : "TRANSMISE".equals(s)
                ? "Transmise à l'admin"
                : "INSCRITE".equals(s)
                ? "Inscrite"
                : "En attente";
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }

    private void info(String text) {

        MaterialDialog.info("Information", text);
    }

    private void showError(String text, Exception ex) {

        ex.printStackTrace();

        MaterialDialog.error(text, ex.getMessage());
    }
}
