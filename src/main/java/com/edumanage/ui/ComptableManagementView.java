package com.edumanage.ui;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

import com.edumanage.config.Database;
import com.edumanage.dao.AuthDAO;
import com.edumanage.dao.PaymentDAO;
import com.edumanage.dao.UserDAO;
import com.edumanage.model.Payment;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Vue de gestion des comptables.
 *
 * L'administrateur peut :
 * - consulter les comptables existants ;
 * - créer un nouveau compte comptable ;
 * - actualiser la liste ;
 * - désactiver un compte comptable.
 *
 * Le mot de passe n'est jamais affiché.
 */
public class ComptableManagementView {

    private final Stage stage;
    private final User user;

    private final ObservableList<ComptableRow> comptables =
            FXCollections.observableArrayList();

    private final TableView<ComptableRow> table =
            new TableView<>();

    // Bouton principal de création
    private Button createButton;

    // Conteneur du formulaire
    private VBox formContainer;

    // Indicateurs affichés au-dessus du tableau
    private Label totalCountLabel;
    private Label activeCountLabel;
    private Label inactiveCountLabel;

    public ComptableManagementView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        if ("COMPTABLE".equalsIgnoreCase(user.role())) {
            return buildComptableDashboard();
        }


        // =====================================================
        // ROOT
        // =====================================================

        VBox root = new VBox(18);
        root.setPadding(new Insets(22, 30, 28, 30));
        root.setAlignment(Pos.TOP_CENTER);
        root.setStyle("-fx-background-color:#f5f7fb;");

        // =====================================================
        // TITRE
        // =====================================================

        Label title = new Label(
        "COMPTABLE".equalsIgnoreCase(user.role())
                ? "Tableau de bord comptable"
                : "Gestion des comptables"
);
        title.setStyle(
                "-fx-font-size:30px;" +
                "-fx-font-weight:bold;" +
                "-fx-text-fill:#172033;"
        );

        Label subtitle = new Label(
        "COMPTABLE".equalsIgnoreCase(user.role())
                ? "Gérez vos paiements, vos recherches et votre profil"
                : "Gérez les comptes, les accès et les informations des comptables"
);
        subtitle.setStyle(
                "-fx-font-size:13px;" +
                "-fx-text-fill:#64748b;"
        );

        // =====================================================
        // EN-TÊTE DE LA LISTE
        // =====================================================

        // Bouton retour vers le dashboard administrateur
        Button backButton = new Button("← Dashboard Admin");
        backButton.setPrefHeight(36);
        backButton.setPrefWidth(145);
        backButton.setStyle(
                "-fx-background-color:#172033;" +
                "-fx-text-fill:white;" +
                "-fx-font-weight:bold;" +
                "-fx-background-radius:8px;" +
                "-fx-cursor:hand;"
        );

        backButton.setOnAction(e ->
                stage.getScene().setRoot(
                        DashboardNavigation.home(stage, user)
                )
        );

        Label listTitle = new Label("Comptables déjà créés");

        listTitle.setStyle(
                "-fx-font-size:20px;" +
                "-fx-font-weight:bold;" +
                "-fx-text-fill:#172033;"
        );

        // Bouton créer
        createButton = new Button("＋ Créer un comptable");

        createButton.setPrefHeight(36);
        createButton.setStyle(
                "-fx-background-color:#2563eb;" +
                "-fx-text-fill:white;" +
                "-fx-font-weight:bold;" +
                "-fx-background-radius:8px;" +
                "-fx-cursor:hand;"
        );

        createButton.setOnAction(e -> afficherFormulaire());

        // Bouton actualiser


        // Bouton désactiver
        Button delete = new Button("🔒 Désactiver");
        delete.setPrefHeight(36);
        delete.setStyle(
                "-fx-background-color:#dc2626;" +
                "-fx-text-fill:white;" +
                "-fx-font-weight:bold;" +
                "-fx-background-radius:8px;" +
                "-fx-cursor:hand;"
        );

        delete.setOnAction(e -> desactiverComptableSelectionne());

        HBox listHeader = new HBox(10);
        listHeader.setAlignment(Pos.CENTER_LEFT);
        listHeader.setPadding(new Insets(0, 0, 2, 0));
        listHeader.getChildren().addAll(
                listTitle,
                createButton,
                delete
        );

        // =====================================================
        // TABLEAU
        // =====================================================

        TableColumn<ComptableRow, String> idColumn =
                new TableColumn<>("ID");

        idColumn.setCellValueFactory(
                c -> c.getValue().idProperty()
        );

        idColumn.setPrefWidth(55);

        TableColumn<ComptableRow, String> nomColumn =
                new TableColumn<>("Nom");

        nomColumn.setCellValueFactory(
                c -> c.getValue().nomProperty()
        );

        TableColumn<ComptableRow, String> prenomColumn =
                new TableColumn<>("Prénom");

        prenomColumn.setCellValueFactory(
                c -> c.getValue().prenomProperty()
        );

        TableColumn<ComptableRow, String> genreColumn =
                new TableColumn<>("Genre");

        genreColumn.setCellValueFactory(
                c -> c.getValue().genreProperty()
        );

        TableColumn<ComptableRow, String> emailColumn =
                new TableColumn<>("Email");

        emailColumn.setCellValueFactory(
                c -> c.getValue().emailProperty()
        );

        TableColumn<ComptableRow, String> telephoneColumn =
                new TableColumn<>("Téléphone");

        telephoneColumn.setCellValueFactory(
                c -> c.getValue().telephoneProperty()
        );

        TableColumn<ComptableRow, String> usernameColumn =
                new TableColumn<>("Nom d'utilisateur");

        usernameColumn.setCellValueFactory(
                c -> c.getValue().usernameProperty()
        );

        TableColumn<ComptableRow, String> roleColumn =
                new TableColumn<>("Rôle");

        roleColumn.setCellValueFactory(
                c -> c.getValue().roleProperty()
        );

        TableColumn<ComptableRow, String> actifColumn =
                new TableColumn<>("Statut");

        actifColumn.setCellValueFactory(
                c -> c.getValue().actifProperty()
        );
        actifColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    setAlignment(Pos.CENTER);
                    if ("Actif".equalsIgnoreCase(item)) {
                        setStyle(
                                "-fx-text-fill:#15803d;" +
                                "-fx-font-weight:bold;"
                        );
                    } else {
                        setStyle(
                                "-fx-text-fill:#dc2626;" +
                                "-fx-font-weight:bold;"
                        );
                    }
                }
            }
        });

        table.getColumns().setAll(
                idColumn,
                nomColumn,
                prenomColumn,
                genreColumn,
                emailColumn,
                telephoneColumn,
                usernameColumn,
                roleColumn,
                actifColumn
        );

        table.setItems(comptables);

        table.setPlaceholder(
                new Label("Aucun comptable n'est enregistré.")
        );

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS
        );

        table.setPrefHeight(350);
        table.setMinHeight(300);
        table.setMaxWidth(1200);
        table.setRowFactory(tv -> {
            TableRow<ComptableRow> row = new TableRow<>();
            row.setPrefHeight(34);
            return row;
        });

        // =====================================================
        // INDICATEURS
        // =====================================================

        totalCountLabel = new Label("0");
        activeCountLabel = new Label("0");
        inactiveCountLabel = new Label("0");

        HBox stats = new HBox(12);
        stats.setMaxWidth(1200);
        stats.setAlignment(Pos.CENTER);
        stats.getChildren().addAll(
                createStatCard("TOTAL COMPTABLES", totalCountLabel, "#2563eb", "#eff6ff"),
                createStatCard("COMPTES ACTIFS", activeCountLabel, "#16a34a", "#f0fdf4"),
                createStatCard("COMPTES INACTIFS", inactiveCountLabel, "#dc2626", "#fef2f2")
        );

        // =====================================================
        // FORMULAIRE
        // =====================================================

        formContainer = createFormContainer();

        // Caché au démarrage
        formContainer.setVisible(false);
        formContainer.setManaged(false);

        // =====================================================
        // CHARGEMENT
        // =====================================================

        loadComptables();

        // =====================================================
        // ROOT
        // =====================================================

        HBox navigation = new HBox(backButton);
        navigation.setAlignment(Pos.CENTER_LEFT);
        navigation.setMaxWidth(1200);

        root.getChildren().addAll(
                title,
                subtitle,
                navigation,
                listHeader,
                stats,
                table,
                formContainer
        );

        // =====================================================
        // SCROLLPANE
        // =====================================================

        ScrollPane scrollPane = new ScrollPane(root);

        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(false);

        scrollPane.setHbarPolicy(
                ScrollPane.ScrollBarPolicy.NEVER
        );

        scrollPane.setVbarPolicy(
                ScrollPane.ScrollBarPolicy.AS_NEEDED
        );

        scrollPane.setStyle(
                "-fx-background-color:transparent;" +
                "-fx-border-color:transparent;"
        );

        return scrollPane;
    }

    // =========================================================
    // DASHBOARD COMPTABLE
    // =========================================================

    private Parent buildComptableDashboard() {
        NumberFormat money = NumberFormat.getNumberInstance(Locale.FRANCE);
        money.setMaximumFractionDigits(0);

        VBox root = new VBox(20);
        root.setPadding(new Insets(25, 35, 30, 35));
        root.setStyle("-fx-background-color:#f5f7fb;");

        Label title = new Label("Tableau de bord comptable");
        title.setStyle("-fx-font-size:30px;-fx-font-weight:bold;-fx-text-fill:#172033;");

        String nom = ((user.prenom() == null ? "" : user.prenom()) + " " +
                (user.nom() == null ? "" : user.nom())).trim();
        if (nom.isBlank()) nom = user.username();

        Label subtitle = new Label("Bienvenue " + nom + " — gérez les opérations financières.");
        subtitle.setStyle("-fx-font-size:14px;-fx-text-fill:#64748b;");

        VBox titleBox = new VBox(5, title, subtitle);
        HBox header = new HBox(15, titleBox);
        header.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(titleBox, Priority.ALWAYS);

        Button logout = new Button("🚪 Déconnexion");
        logout.setStyle("-fx-background-color:#dc2626;-fx-text-fill:white;-fx-font-weight:bold;-fx-background-radius:8px;-fx-cursor:hand;");
        logout.setOnAction(e -> {
            if (MaterialDialog.builder(MaterialDialog.Kind.CONFIRM, "Déconnexion")
                    .message("Voulez-vous vraiment vous déconnecter ?")
                    .ok("Se déconnecter").cancel("Annuler").show()) {
                stage.setScene(new Scene(new LoginView(stage).build(), 1200, 750));
            }
        });
        header.getChildren().add(logout);

        Label totalDu = new Label("0 FCFA");
        Label totalPaye = new Label("0 FCFA");
        Label totalReste = new Label("0 FCFA");
        Label nombre = new Label("0");

        HBox stats = new HBox(15,
                financialCard("MONTANT TOTAL DÛ", totalDu, "#2563eb", "#eff6ff"),
                financialCard("TOTAL ENCAISSÉ", totalPaye, "#16a34a", "#f0fdf4"),
                financialCard("RESTE À ENCAISSER", totalReste, "#dc2626", "#fef2f2"),
                financialCard("PAIEMENTS", nombre, "#7c3aed", "#f5f3ff"));
        stats.setAlignment(Pos.CENTER);

        Label quick = new Label("Accès rapides");
        quick.setStyle("-fx-font-size:20px;-fx-font-weight:bold;-fx-text-fill:#172033;");

        Button payments = dashboardButton("💰 Gestion des paiements", "Gérer les paiements, reçus et encaissements.");
        Button candidatures = dashboardButton("📋 Paiements des candidatures", "Consulter les candidatures validées et enregistrer les versements.");
        Button search = dashboardButton("🔎 Recherche", "Rechercher rapidement dans les données.");
        Button profile = dashboardButton("👤 Mon profil", "Consulter et modifier vos informations.");
        Button password = dashboardButton("🔐 Changer le mot de passe", "Modifier votre mot de passe de connexion.");

        payments.setOnAction(e -> stage.getScene().setRoot(new PaymentView(stage, user).build()));
        candidatures.setOnAction(e -> stage.getScene().setRoot(new PaiementsCandidaturesView(stage, user).build()));
        search.setOnAction(e -> stage.getScene().setRoot(new SearchView(stage, user).build()));
        profile.setOnAction(e -> stage.setScene(new ProfilView(stage, user).build()));
        password.setOnAction(e -> changePassword());

        HBox actions1 = new HBox(15, payments, candidatures);
        HBox actions2 = new HBox(15, search, profile, password);
        for (Button b : new Button[]{payments, candidatures, search, profile, password}) {
            b.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(b, Priority.ALWAYS);
        }

        root.getChildren().addAll(header, stats, quick, actions1, actions2);
        loadComptableStats(totalDu, totalPaye, totalReste, nombre, money);

        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color:transparent;-fx-border-color:transparent;");
        return scroll;
    }

    private VBox financialCard(String title, Label value, String accent, String bg) {
        // Style commun des cartes de statistiques (voir StatCards).
        return StatCards.card(title, value, accent);
    }

    private Button dashboardButton(String title, String description) {
        Button b = new Button(title + "\n" + description);
        b.setAlignment(Pos.CENTER_LEFT);
        b.setWrapText(true);
        b.setPrefHeight(85);
        b.setStyle("-fx-background-color:white;-fx-text-fill:#172033;-fx-font-size:14px;-fx-font-weight:bold;-fx-border-color:#e2e8f0;-fx-border-radius:10px;-fx-background-radius:10px;-fx-cursor:hand;");
        return b;
    }

    private void loadComptableStats(Label du, Label paye, Label reste, Label nombre, NumberFormat money) {
        try {
            List<Payment> payments = new PaymentDAO().findAll();
            double a = 0, b = 0, c = 0;
            for (Payment p : payments) {
                a += p.montantDu();
                b += p.montantPaye();
                c += p.reste();
            }
            du.setText(money.format(a) + " FCFA");
            paye.setText(money.format(b) + " FCFA");
            reste.setText(money.format(c) + " FCFA");
            nombre.setText(String.valueOf(payments.size()));
        } catch (Exception ex) {
            Alerts.error("Statistiques", "Impossible de charger les statistiques : " + ex.getMessage());
        }
    }

    private void changePassword() {
        Dialog<ButtonType> dialog = InternalFormLayout.dialog(stage);
        dialog.setTitle("Changer le mot de passe");
        dialog.setHeaderText("Modification du mot de passe");
        ButtonType ok = new ButtonType("Modifier", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);

        PasswordField current = new PasswordField();
        PasswordField next = new PasswordField();
        PasswordField confirm = new PasswordField();
        current.setPromptText("Mot de passe actuel");
        next.setPromptText("Nouveau mot de passe");
        confirm.setPromptText("Confirmation");

        GridPane grid = InternalFormLayout.grid();
        grid.setHgap(12); grid.setVgap(12); grid.setPadding(new Insets(15));
        grid.add(new Label("Mot de passe actuel :"), 0, 0); grid.add(PasswordReveal.wrap(current), 1, 0);
        grid.add(new Label("Nouveau mot de passe :"), 0, 1); grid.add(PasswordReveal.wrap(next), 1, 1);
        grid.add(new Label("Confirmation :"), 0, 2); grid.add(PasswordReveal.wrap(confirm), 1, 2);
        dialog.getDialogPane().setContent(grid);

        Button button = (Button) dialog.getDialogPane().lookupButton(ok);
        button.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            if (current.getText().isBlank() || next.getText().isBlank() || confirm.getText().isBlank()) {
                event.consume(); Alerts.error("Mot de passe", "Veuillez remplir tous les champs."); return;
            }
            if (next.getText().length() < 6) {
                event.consume(); Alerts.error("Mot de passe", "Le nouveau mot de passe doit contenir au moins 6 caractères."); return;
            }
            if (!next.getText().equals(confirm.getText())) {
                event.consume(); Alerts.error("Mot de passe", "Les deux mots de passe ne correspondent pas."); return;
            }
            try {
                boolean changed = new AuthDAO().changePassword(user.id(), current.getText(), next.getText());
                if (!changed) {
                    event.consume(); Alerts.error("Mot de passe", "Le mot de passe actuel est incorrect."); return;
                }
                Alerts.info("Mot de passe", "Votre mot de passe a été modifié avec succès.");
            } catch (Exception ex) {
                event.consume(); Alerts.error("Mot de passe", "Impossible de modifier le mot de passe : " + ex.getMessage());
            }
        });
        dialog.showAndWait();
    }

    // =========================================================
    // CARTE STATISTIQUE
    // =========================================================

    private VBox createStatCard(
            String title,
            Label value,
            String accent,
            String background
    ) {
        // Style commun des cartes de statistiques (voir StatCards).
        return StatCards.card(title, value, accent);
    }

    // =========================================================
    // FORMULAIRE DE CRÉATION
    // =========================================================

    private VBox createFormContainer() {

        VBox container = new VBox(15);
        container.setPadding(new Insets(8, 0, 0, 0));
        container.setAlignment(Pos.CENTER);
        container.setMaxWidth(1100);

        Label formTitle = new Label(
                "Créer un nouveau compte comptable"
        );

        formTitle.setStyle(
                "-fx-font-size:19px;" +
                "-fx-font-weight:bold;" +
                "-fx-text-fill:#172033;"
        );

        // =====================================================
        // CHAMPS
        // =====================================================

        TextField nom = new TextField();
        nom.setPromptText("Nom");

        TextField prenom = new TextField();
        prenom.setPromptText("Prénom");

        ComboBox<String> genre = new ComboBox<>();

        genre.setItems(
                FXCollections.observableArrayList(
                        "FEMME",
                        "HOMME"
                )
        );

        genre.setPromptText("Sélectionner le genre");
        genre.setMaxWidth(Double.MAX_VALUE);

        TextField email = new TextField();
        email.setPromptText("exemple@email.com");

        TextField telephone = new TextField();
        telephone.setPromptText("77 123 45 67");

        TextField username = new TextField();
        username.setPromptText("Nom d'utilisateur");

        PasswordField password = new PasswordField();
        password.setPromptText("Mot de passe");

        Label role = new Label("COMPTABLE");

        role.setStyle(
                "-fx-font-weight:bold;" +
                "-fx-text-fill:#2563eb;"
        );

        // =====================================================
        // FORM GRID
        // =====================================================

        GridPane form = InternalFormLayout.grid();

        form.setHgap(20);
        form.setVgap(12);
        form.setPadding(new Insets(20));
        form.setMaxWidth(1100);

        form.getStyleClass().add("internal-form-card");

        form.add(new Label("Nom :"), 0, 0);
        form.add(nom, 1, 0);

        form.add(new Label("Prénom :"), 0, 1);
        form.add(prenom, 1, 1);

        form.add(new Label("Genre :"), 0, 2);
        form.add(genre, 1, 2);

        form.add(new Label("Email :"), 0, 3);
        form.add(email, 1, 3);

        form.add(new Label("Téléphone :"), 0, 4);
        form.add(telephone, 1, 4);

        form.add(new Label("Nom d'utilisateur :"), 0, 5);
        form.add(username, 1, 5);

        form.add(new Label("Mot de passe :"), 0, 6);
        form.add(password, 1, 6);

        form.add(new Label("Rôle :"), 0, 7);
        form.add(role, 1, 7);

        GridPane.setHgrow(nom, Priority.ALWAYS);
        GridPane.setHgrow(prenom, Priority.ALWAYS);
        GridPane.setHgrow(genre, Priority.ALWAYS);
        GridPane.setHgrow(email, Priority.ALWAYS);
        GridPane.setHgrow(telephone, Priority.ALWAYS);
        GridPane.setHgrow(username, Priority.ALWAYS);
        GridPane.setHgrow(password, Priority.ALWAYS);

        // =====================================================
        // BOUTON CRÉER
        // =====================================================

        Button create =
                new Button("Créer le compte comptable");

        create.setPrefWidth(280);
        create.setPrefHeight(40);

        create.getStyleClass().add("internal-form-primary");

        create.setOnAction(e -> creerComptable(
                nom,
                prenom,
                genre,
                email,
                telephone,
                username,
                password
        ));

        // =====================================================
        // BOUTON ANNULER
        // =====================================================

        Button cancel = new Button("Annuler");
        cancel.getStyleClass().add("internal-form-secondary");

        cancel.setPrefWidth(130);
        cancel.setPrefHeight(40);

        cancel.setOnAction(e -> {

            nom.clear();
            prenom.clear();
            genre.setValue(null);
            email.clear();
            telephone.clear();
            username.clear();
            password.clear();

            masquerFormulaire();
        });

        HBox actions = new HBox(
                15,
                create,
                cancel
        );

        actions.setAlignment(Pos.CENTER);

        container.getChildren().addAll(
                formTitle,
                form,
                actions
        );

        return container;
    }

    // =========================================================
    // AFFICHER LE FORMULAIRE
    // =========================================================

    private void afficherFormulaire() {

        formContainer.setVisible(true);
        formContainer.setManaged(true);

        createButton.setDisable(true);
    }

    // =========================================================
    // MASQUER LE FORMULAIRE
    // =========================================================

    private void masquerFormulaire() {

        formContainer.setVisible(false);
        formContainer.setManaged(false);

        createButton.setDisable(false);
    }

    // =========================================================
    // CHARGER LES COMPTABLES
    // =========================================================

    private void loadComptables() {

        comptables.clear();

        String sql = """
                SELECT id,
                       username,
                       nom,
                       prenom,
                       genre,
                       email,
                       telephone,
                       role,
                       actif
                FROM utilisateurs
                WHERE role = 'COMPTABLE'
                ORDER BY nom, prenom
                """;

        try (
                Connection c = Database.getConnection();
                PreparedStatement ps = c.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()
        ) {

            while (rs.next()) {

                comptables.add(
                        new ComptableRow(
                                rs.getInt("id"),
                                rs.getString("nom"),
                                rs.getString("prenom"),
                                rs.getString("genre"),
                                rs.getString("email"),
                                rs.getString("telephone"),
                                rs.getString("username"),
                                rs.getString("role"),
                                rs.getBoolean("actif")
                                        ? "Actif"
                                        : "Inactif"
                        )
                );
            }

            updateStatistics();

        } catch (Exception ex) {

            Alerts.error(
                    "Chargement des comptables",
                    "Impossible de charger les comptables : "
                            + ex.getMessage()
            );
        }
    }

    // =========================================================
    // ACTUALISER LES INDICATEURS
    // =========================================================

    private void updateStatistics() {

        int total = comptables.size();
        int actifs = 0;

        for (ComptableRow row : comptables) {
            if ("Actif".equalsIgnoreCase(row.actifProperty().get())) {
                actifs++;
            }
        }

        int inactifs = total - actifs;

        if (totalCountLabel != null) {
            totalCountLabel.setText(String.valueOf(total));
            activeCountLabel.setText(String.valueOf(actifs));
            inactiveCountLabel.setText(String.valueOf(inactifs));
        }
    }

    // =========================================================
    // DÉSACTIVER UN COMPTABLE
    // =========================================================

    private void desactiverComptableSelectionne() {

        ComptableRow selected =
                table.getSelectionModel().getSelectedItem();

        if (selected == null) {

            Alerts.error(
                    "Désactivation",
                    "Veuillez sélectionner un comptable."
            );

            return;
        }

        if ("Inactif".equals(
                selected.actifProperty().get()
        )) {

            Alerts.info(
                    "Compte déjà désactivé",
                    "Ce compte comptable est déjà inactif."
            );

            return;
        }

        boolean confirme = MaterialDialog.confirmDanger(
                "Désactiver le compte de "
                        + selected.prenomProperty().get()
                        + " "
                        + selected.nomProperty().get()
                        + " ?",
                "Le comptable ne pourra plus se connecter à EduManager.",
                "Désactiver");

        {
            if (confirme) {

                try {

                    int id = Integer.parseInt(
                            selected.idProperty().get()
                    );

                    new UserDAO()
                            .desactiverComptable(id);

                    Alerts.info(
                            "Compte désactivé",
                            "Le compte comptable de "
                                    + selected.prenomProperty().get()
                                    + " "
                                    + selected.nomProperty().get()
                                    + " a été désactivé avec succès."
                    );

                    loadComptables();

                } catch (Exception ex) {

                    Alerts.error(
                            "Désactivation",
                            "Impossible de désactiver le compte : "
                                    + ex.getMessage()
                    );
                }
            }
        }
    }

    // =========================================================
    // CRÉER UN COMPTABLE
    // =========================================================

    private void creerComptable(
            TextField nom,
            TextField prenom,
            ComboBox<String> genre,
            TextField email,
            TextField telephone,
            TextField username,
            PasswordField password
    ) {

        String nomValue =
                nom.getText().trim();

        String prenomValue =
                prenom.getText().trim();

        String genreValue =
                genre.getValue();

        String emailValue =
                email.getText().trim();

        String telephoneValue =
                telephone.getText().trim();

        String usernameValue =
                username.getText().trim();

        String passwordValue =
                password.getText();

        // =====================================================
        // VALIDATION
        // =====================================================

        if (
                nomValue.isEmpty()
                        || prenomValue.isEmpty()
                        || genreValue == null
                        || emailValue.isEmpty()
                        || telephoneValue.isEmpty()
                        || usernameValue.isEmpty()
                        || passwordValue.isEmpty()
        ) {

            Alerts.error(
                    "Création du compte",
                    "Veuillez remplir tous les champs."
            );

            return;
        }

        if (!emailValue.contains("@")) {

            Alerts.error(
                    "Création du compte",
                    "Veuillez saisir une adresse email valide."
            );

            return;
        }

        if (passwordValue.length() < 6) {

            Alerts.error(
                    "Création du compte",
                    "Le mot de passe doit contenir au moins 6 caractères."
            );

            return;
        }

        // =====================================================
        // CRÉATION EN BASE
        // =====================================================

        try {

            new UserDAO().createComptable(
                    usernameValue,
                    passwordValue,
                    nomValue,
                    prenomValue,
                    genreValue,
                    emailValue,
                    telephoneValue
            );

            Alerts.info(
                    "Création du compte",
                    "Le compte comptable a été créé avec succès."
            );

            // Vider les champs
            nom.clear();
            prenom.clear();
            genre.setValue(null);
            email.clear();
            telephone.clear();
            username.clear();
            password.clear();

            // Actualiser la liste
            loadComptables();

            // Masquer le formulaire
            masquerFormulaire();

        } catch (
                java.sql.SQLIntegrityConstraintViolationException ex
        ) {

            Alerts.error(
                    "Création du compte",
                    "Le nom d'utilisateur ou l'email est déjà utilisé."
            );

        } catch (Exception ex) {

            Alerts.error(
                    "Création du compte",
                    ex.getMessage()
            );
        }
    }

    // =========================================================
    // LIGNE DU TABLEAU
    // =========================================================

    private static class ComptableRow {

        private final javafx.beans.property.StringProperty id =
                new javafx.beans.property.SimpleStringProperty();

        private final javafx.beans.property.StringProperty nom =
                new javafx.beans.property.SimpleStringProperty();

        private final javafx.beans.property.StringProperty prenom =
                new javafx.beans.property.SimpleStringProperty();

        private final javafx.beans.property.StringProperty genre =
                new javafx.beans.property.SimpleStringProperty();

        private final javafx.beans.property.StringProperty email =
                new javafx.beans.property.SimpleStringProperty();

        private final javafx.beans.property.StringProperty telephone =
                new javafx.beans.property.SimpleStringProperty();

        private final javafx.beans.property.StringProperty username =
                new javafx.beans.property.SimpleStringProperty();

        private final javafx.beans.property.StringProperty role =
                new javafx.beans.property.SimpleStringProperty();

        private final javafx.beans.property.StringProperty actif =
                new javafx.beans.property.SimpleStringProperty();

        ComptableRow(
                int id,
                String nom,
                String prenom,
                String genre,
                String email,
                String telephone,
                String username,
                String role,
                String actif
        ) {

            this.id.set(String.valueOf(id));
            this.nom.set(valueOrEmpty(nom));
            this.prenom.set(valueOrEmpty(prenom));

            this.genre.set(
                    genre == null || genre.isBlank()
                            ? "Non renseigné"
                            : genre
            );

            this.email.set(valueOrEmpty(email));
            this.telephone.set(valueOrEmpty(telephone));
            this.username.set(valueOrEmpty(username));
            this.role.set(valueOrEmpty(role));
            this.actif.set(valueOrEmpty(actif));
        }

        private static String valueOrEmpty(String value) {
            return value == null ? "" : value;
        }

        javafx.beans.property.StringProperty idProperty() {
            return id;
        }

        javafx.beans.property.StringProperty nomProperty() {
            return nom;
        }

        javafx.beans.property.StringProperty prenomProperty() {
            return prenom;
        }

        javafx.beans.property.StringProperty genreProperty() {
            return genre;
        }

        javafx.beans.property.StringProperty emailProperty() {
            return email;
        }

        javafx.beans.property.StringProperty telephoneProperty() {
            return telephone;
        }

        javafx.beans.property.StringProperty usernameProperty() {
            return username;
        }

        javafx.beans.property.StringProperty roleProperty() {
            return role;
        }

        javafx.beans.property.StringProperty actifProperty() {
            return actif;
        }
    }
}
