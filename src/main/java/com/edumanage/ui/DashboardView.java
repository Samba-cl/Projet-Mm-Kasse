package com.edumanage.ui;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import com.edumanage.config.Database;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class DashboardView {

    private final Stage stage;
    private final User user;

    /** Cadre commun (le même que le comptable) : menu fixe à gauche, seul le contenu change. */
    private final FixedDashboard workspace = new FixedDashboard();

    private Button students;
    private Button trainers;
    private Button comptables;
    private Button attendance;
    private Button gestionnaires;
    private Button nouveauxInscrits;

    public DashboardView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    // ============================================================
    // TABLEAU DE BORD
    // ============================================================

    public Parent build() {
        Button home = workspace.section("📊   Tableau de bord", this::content);
        return workspace.build(topBar(), sidebar(home), home);
    }

    // ============================================================
    // CONTENU DE L'ACCUEIL
    // ============================================================

    private Parent content() {

        VBox content = new VBox(20);

        content.setPadding(
                new Insets(25, 30, 30, 30)
        );

        // ========================================================
        // TITRE
        // ========================================================

        Label title = new Label(
                "Tableau de bord administrateur"
        );

        title.setStyle(
                "-fx-font-size:28px;" +
                "-fx-font-weight:bold;" +
                "-fx-text-fill:#211b34;"
        );

        // ========================================================
        // BIENVENUE
        // ========================================================

        Label welcome = new Label(
                "Bienvenue " +
                user.username() +
                " • " +
                LocalDate.now().format(
                        DateTimeFormatter.ofPattern("dd/MM/yyyy")
                )
        );

        welcome.setStyle(
                "-fx-font-size:14px;" +
                "-fx-text-fill:#5d566d;"
        );

        // ========================================================
        // CARTES STATISTIQUES
        // ========================================================

        // Cartes au style commun (barre de couleur à gauche), sur une seule ligne.
        HBox cards = new HBox(14);

        try {

            int formateurs = count("SELECT COUNT(*) FROM formateurs");
            int apprenants = count("SELECT COUNT(*) FROM apprenants WHERE cohort_id IS NOT NULL");
            int cohortes = count("SELECT COUNT(*) FROM cohortes");
            int nbComptables = count(
                    "SELECT COUNT(*) FROM utilisateurs WHERE role = 'COMPTABLE' AND actif = 1");
            int formations = count("SELECT COUNT(*) FROM formations");
            int gestionnaires = count(
                    "SELECT COUNT(*) FROM utilisateurs WHERE role = 'GESTIONNAIRE_INSCRIPTIONS' AND actif = 1");

            cards.getChildren().addAll(
                    StatCards.card("Formateurs", String.valueOf(formateurs), StatCards.VIOLET),
                    StatCards.card("Apprenants", String.valueOf(apprenants), StatCards.VERT),
                    StatCards.card("Cohortes", String.valueOf(cohortes), StatCards.ORANGE),
                    StatCards.card("Comptables", String.valueOf(nbComptables), StatCards.BLEU),
                    StatCards.card("Gestionnaires", String.valueOf(gestionnaires), "#0891b2"),
                    StatCards.card("Formations", String.valueOf(formations), StatCards.ROSE));

        } catch (Exception ex) {

            Alerts.error(
                    "Tableau de bord",
                    "Impossible de charger les statistiques : "
                            + ex.getMessage()
            );
        }

        // ========================================================
        // ACCÈS RAPIDE
        // ========================================================

        Label quickTitle = new Label(
                "Accès rapide"
        );

        quickTitle.setStyle(
                "-fx-font-size:20px;" +
                "-fx-font-weight:bold;" +
                "-fx-text-fill:#211b34;"
        );

        GridPane quick = new GridPane();

        quick.setHgap(15);
        quick.setVgap(15);

        Button[] buttons = {
                quick("☺", "Apprenants", "Gérer les apprenants"),
                quick("✎", "Formateurs", "Gérer les formateurs"),
                quick("∑", "Comptables", "Gérer les comptables"),
                quick("✓", "Présences", "Suivre les présences du personnel"),
                quick("☷", "Gestionnaires", "Gérer les gestionnaires"),
                quick("✚", "Inscriptions à finaliser", "Créer les comptes des candidats")
        };

        // Les accès rapides ouvrent la section du menu correspondante (le menu reste affiché).
        buttons[0].setOnAction(e -> students.fire());
        buttons[1].setOnAction(e -> trainers.fire());
        buttons[2].setOnAction(e -> comptables.fire());
        buttons[3].setOnAction(e -> attendance.fire());
        buttons[4].setOnAction(e -> gestionnaires.fire());
        buttons[5].setOnAction(e -> nouveauxInscrits.fire());

        for (int i = 0; i < buttons.length; i++) {
            quick.add(buttons[i], i % 3, i / 3);  // 3 cartes par ligne
        }

        // ========================================================
        // AJOUT AU CONTENU
        // ========================================================

        content.getChildren().addAll(
                title,
                welcome,
                NotificationInscriptions.banniere(
                        "TRANSMISE",
                        "%d inscription(s) à finaliser : les candidats ont payé, créez leurs comptes et envoyez leurs identifiants.",
                        "Finaliser les inscriptions",
                        () -> nouveauxInscrits.fire(),
                        false,
                        user.id()),
                cards,
                quickTitle,
                quick
        );

        ScrollPane scroll = new ScrollPane(
                content
        );

        scroll.setFitToWidth(true);

        scroll.setStyle(
                "-fx-background-color:transparent;" +
                "-fx-background:transparent;"
        );

        return scroll;
    }

    // ============================================================
    // COMPTER DANS LA BASE DE DONNÉES
    // ============================================================

    private int count(String sql) throws Exception {

        try (
                Connection connection =
                        Database.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql);

                ResultSet result =
                        statement.executeQuery()
        ) {

            if (result.next()) {
                return result.getInt(1);
            }

            return 0;
        }
    }

    // ============================================================
    // BARRE SUPÉRIEURE
    // ============================================================

    private HBox topBar() {

        HBox bar = new HBox(15);

        bar.setAlignment(
                Pos.CENTER_LEFT
        );

        bar.setPadding(
                new Insets(
                        14,
                        25,
                        14,
                        25
                )
        );

        // Nom de l'application

        Label logo = new Label(
                AppBrand.NAME
        );

        logo.setStyle(
                "-fx-font-size:22px;" +
                "-fx-font-weight:bold;" +
                "-fx-text-fill:#5141ad;"
        );

        Region spacer = new Region();

        HBox.setHgrow(
                spacer,
                Priority.ALWAYS
        );

        Label account = new Label(
                user.username() +
                " • " +
                user.role()
        );

        account.setStyle(
                "-fx-font-weight:bold;" +
                "-fx-text-fill:#374151;"
        );

        Button logout = new Button(
                "Déconnexion"
        );

        logout.setStyle(
                "-fx-background-color:#fee2e2;" +
                "-fx-text-fill:#b91c1c;" +
                "-fx-font-weight:bold;" +
                "-fx-background-radius:6px;"
        );

        logout.setOnAction(
                e -> stage.setScene(
                        new Scene(
                                new LoginView(stage).build(),
                                1000,
                                650
                        )
                )
        );

        bar.getChildren().addAll(
                logo,
                spacer,
                account,
                logout
        );

        return bar;
    }

    // ============================================================
    // MENU LATÉRAL (fixe, même style que le comptable)
    // ============================================================

    private VBox sidebar(Button dashboard) {
        VBox side = new VBox(8);
        side.setPadding(new Insets(20, 12, 20, 12));
        Label menu = new Label("MENU PRINCIPAL");

        students = workspace.section("👨‍🎓   Apprenants", () -> new StudentView(stage, user).build());
        trainers = workspace.section("👨‍🏫   Formateurs", () -> new TrainerView(stage, user).build());
        comptables = workspace.section("👤   Comptables", () -> new ComptableView(stage, user).build());
        gestionnaires = workspace.section("🗂   Gestionnaires",
                () -> new GestionnaireView(stage, user).build());
        nouveauxInscrits = workspace.section("🆕   Inscriptions à finaliser",
                () -> new NouveauxInscritsView(stage, user).build());
        attendance = workspace.section("🟢   Présences", () -> new AttendanceView(stage, user).build());
        // Pas d'entrée « Recherche » : chaque page a sa propre barre de recherche.
        Button coordonnees = workspace.section("☎   Coordonnées du centre", () -> new CoordonneesView(stage, user).build());
        Button profile = workspace.section("👤   Mon profil", () -> new ProfilView(stage, user).buildContent());

        Separator separator = new Separator();
        separator.setStyle("-fx-background-color:#ddd7e9;");
        side.getChildren().addAll(menu, dashboard, students, trainers, comptables, gestionnaires,
                nouveauxInscrits, attendance, separator, coordonnees, profile);
        return side;
    }

    // ============================================================
    // BOUTON ACCÈS RAPIDE
    // ============================================================

    private Button quick(
            String icon,
            String title,
            String subtitle
    ) {

        Button button = new Button();

        button.setPrefSize(
                300,
                80
        );

        button.setAlignment(
                Pos.CENTER_LEFT
        );

        button.setPadding(
                new Insets(12)
        );

        // Icône dans une pastille de couleur. La couleur du texte est explicite :
        // sans elle, le thème l'affichait en blanc sur la carte blanche (invisible).
        String accent = switch (title) {
            case "Apprenants" -> StatCards.VERT;
            case "Formateurs" -> StatCards.VIOLET;
            case "Comptables" -> StatCards.BLEU;
            case "Présences" -> StatCards.ORANGE;
            case "Gestionnaires" -> "#0891b2";
            default -> StatCards.ROSE;
        };
        Label iconLabel = StatCards.iconBadge(icon, accent);

        Label titleLabel =
                new Label(title);

        titleLabel.setStyle(
                "-fx-font-size:14px;" +
                "-fx-font-weight:bold;" +
                "-fx-text-fill:#211b34;"
        );

        Label subtitleLabel =
                new Label(subtitle);

        subtitleLabel.setStyle(
                "-fx-font-size:11px;" +
                "-fx-text-fill:#5d566d;"
        );

        VBox texts =
                new VBox(
                        3,
                        titleLabel,
                        subtitleLabel
                );

        HBox graphic =
                new HBox(
                        12,
                        iconLabel,
                        texts
                );

        button.setGraphic(
                graphic
        );

        button.getStyleClass().add("edumanage-card");

        return button;
    }
}
