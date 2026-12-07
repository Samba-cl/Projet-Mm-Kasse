package com.edumanage.ui;

import com.edumanage.model.Cohort;
import com.edumanage.model.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.EnumMap;
import java.util.Map;

/**
 * Espace des inscriptions et de la pédagogie.
 * Même cadre que l'espace comptable : barre supérieure avec bouton ☰,
 * menu latéral fixe et repliable, zone de contenu qui change selon la rubrique.
 */
public class GestionnaireInscriptionsDashboardView {
    private enum Rubrique {
        TABLEAU("▦", "Tableau de bord", ""),
        CANDIDATURES("☷", "Candidatures", "Consulter et traiter les dossiers d’inscription"),
        DEPOT("✎", "Dépôt d’inscription", "Ouvrir le formulaire de candidature"),
        FORMATIONS("▤", "Formations", "Créer et gérer les formations"),
        COHORTES("♧", "Cohortes", "Créer et gérer les cohortes"),
        MATIERES("▣", "Matières", "Gérer les matières et leur affectation"),
        EMPLOIS("◷", "Emplois du temps", "Consulter et organiser la semaine des cohortes"),
        SEANCES("▥", "Séances", "Consulter et gérer les séances de cours"),
        NOTES("≡", "Notes et relevés", "Saisir les notes et générer les relevés"),
        CERTIFICATS("◇", "Certificats", "Générer les certificats des apprenants"),
        PROFIL("◉", "Mon profil", "Gérer vos coordonnées et votre mot de passe");

        private final String icon;
        private final String title;
        private final String description;

        Rubrique(String icon, String title, String description) {
            this.icon = icon;
            this.title = title;
            this.description = description;
        }
    }

    private final Stage stage;
    private final User user;
    private final FixedDashboard workspace = new FixedDashboard();
    private final Map<Rubrique, Button> navigation = new EnumMap<>(Rubrique.class);
    private Parent built;

    public GestionnaireInscriptionsDashboardView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        if (built != null) return built;
        VBox menu = sidebar();
        built = workspace.build(topBar(), menu, navigation.get(Rubrique.TABLEAU),
                this::showCohorts, this::showCohortDetails);
        // Styles propres aux pages de l'espace (boutons, cartes, champs).
        workspace.root().getStyleClass().add("inscriptions-workspace");
        workspace.root().getStylesheets().add(getClass().getResource("/styles/inscriptions.css").toExternalForm());
        return built;
    }

    private void showCohorts() {
        navigation.get(Rubrique.COHORTES).fire();
    }

    private void showCohortDetails(Cohort cohort) {
        Parent details = new CohortDetailsView(stage, user, cohort).build();
        details.getStyleClass().addAll("inscriptions-module", "inscriptions-cohort-details");
        workspace.display(navigation.get(Rubrique.COHORTES), details);
    }

    /** Construit la page d'une rubrique. */
    private Parent view(Rubrique rubrique) {
        Parent view = switch (rubrique) {
            case TABLEAU -> dashboard();
            case CANDIDATURES -> new GestionCandidaturesView(stage, user).build();
            case DEPOT -> new CandidaturePublicView(stage).buildEmbedded();
            case FORMATIONS -> new FormationView(stage, user).build();
            case COHORTES -> new CohortView(stage, user).build();
            case MATIERES -> new SubjectView(stage, user).build();
            case EMPLOIS -> new EmploiDuTempsView(stage, user).build();
            case SEANCES -> new SessionView(stage, user).build();
            case NOTES -> new GradeView(stage, user).build();
            case CERTIFICATS -> new CertificateView(stage, user).build();
            case PROFIL -> new ProfilView(stage, user).buildContent();
        };
        if (rubrique != Rubrique.DEPOT && rubrique != Rubrique.PROFIL
                && !view.getStyleClass().contains("catalog-page")) {
            view.getStyleClass().add("inscriptions-module");
        }
        return view;
    }

    // =========================================================
    // BARRE DU HAUT (identique à celle du comptable)
    // =========================================================

    private HBox topBar() {
        HBox bar = new HBox(15);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(14, 25, 14, 25));

        Label logo = new Label(AppBrand.NAME);
        logo.setStyle("-fx-font-size:22px;-fx-font-weight:bold;-fx-text-fill:#5141ad;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        String name = ((user.prenom() == null ? "" : user.prenom()) + " "
                + (user.nom() == null ? "" : user.nom())).trim();
        Label account = new Label((name.isBlank() ? user.username() : name) + " • Inscriptions et pédagogie");
        account.setStyle("-fx-font-weight:bold;-fx-text-fill:#374151;");

        Button logout = new Button("Déconnexion");
        logout.setStyle("-fx-background-color:#fee2e2;-fx-text-fill:#b91c1c;-fx-font-weight:bold;"
                + "-fx-background-radius:6px;");
        logout.setOnAction(e -> stage.setScene(new Scene(new LoginView(stage).build(), 1000, 650)));

        bar.getChildren().addAll(logo, spacer, account, logout);
        return bar;
    }

    // =========================================================
    // MENU LATÉRAL
    // =========================================================

    private VBox sidebar() {
        VBox side = new VBox(8);
        side.setPadding(new Insets(20, 12, 20, 12));
        side.getChildren().add(new Label("INSCRIPTIONS ET PÉDAGOGIE"));
        for (Rubrique rubrique : Rubrique.values()) {
            Button button = workspace.section(rubrique.icon + "   " + rubrique.title, () -> view(rubrique));
            navigation.put(rubrique, button);
            if (rubrique == Rubrique.PROFIL) {
                // Barre de séparation entre les rubriques de travail et « Mon profil ».
                Separator separator = new Separator();
                separator.setStyle("-fx-background-color:#ddd7e9;");
                side.getChildren().add(separator);
            }
            side.getChildren().add(button);
        }
        return side;
    }

    // =========================================================
    // TABLEAU DE BORD
    // =========================================================

    private Parent dashboard() {
        // En-tête : titre, bienvenue et date du jour
        Label title = new Label("Inscriptions et pédagogie");
        title.getStyleClass().add("inscriptions-title");
        String nom = ((user.prenom() == null ? "" : user.prenom()) + " "
                + (user.nom() == null ? "" : user.nom())).trim();
        String date = java.time.LocalDate.now().format(
                java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", java.util.Locale.FRENCH));
        Label subtitle = new Label("Bienvenue " + (nom.isBlank() ? user.username() : nom) + " • "
                + Character.toUpperCase(date.charAt(0)) + date.substring(1));
        subtitle.getStyleClass().add("inscriptions-muted");

        // Chiffres clés (cartes à barre de couleur, comme les autres tableaux de bord)
        HBox stats = new HBox(14);
        try {
            stats.getChildren().addAll(
                    StatCards.card("Candidatures en attente", String.valueOf(compter(
                            "SELECT COUNT(*) FROM apprenants WHERE statut_inscription = 'EN_ATTENTE'")), StatCards.ORANGE),
                    StatCards.card("Validées (paiement attendu)", String.valueOf(compter(
                            "SELECT COUNT(*) FROM apprenants WHERE statut_inscription = 'VALIDEE'")), StatCards.VERT),
                    StatCards.card("Apprenants inscrits", String.valueOf(compter(
                            "SELECT COUNT(*) FROM apprenants WHERE cohort_id IS NOT NULL")), StatCards.VIOLET),
                    StatCards.card("Cohortes", String.valueOf(compter("SELECT COUNT(*) FROM cohortes")), StatCards.BLEU),
                    StatCards.card("Formations", String.valueOf(compter("SELECT COUNT(*) FROM formations")), StatCards.ROSE));
        } catch (Exception ex) {
            stats.getChildren().add(new Label("Indicateurs indisponibles : " + ex.getMessage()));
        }

        Label acces = new Label("Accès rapide");
        acces.setStyle("-fx-font-size:20px;-fx-font-weight:bold;-fx-text-fill:#211b34;");

        // Accès rapide : 3 cartes par ligne, icône en pastille de couleur
        GridPane cards = new GridPane();
        cards.setHgap(14);
        cards.setVgap(14);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints colonne = new ColumnConstraints();
            colonne.setPercentWidth(100.0 / 3);
            cards.getColumnConstraints().add(colonne);
        }
        int index = 0;
        for (Rubrique rubrique : Rubrique.values()) {
            if (rubrique == Rubrique.TABLEAU || rubrique == Rubrique.PROFIL) continue;
            String accent = StatCards.accent(index);

            Label heading = new Label(rubrique.title);
            heading.setStyle("-fx-font-size:15px;-fx-font-weight:bold;-fx-text-fill:#211b34;");
            Label detail = new Label(rubrique.description);
            detail.setWrapText(true);
            detail.setStyle("-fx-font-size:12px;-fx-text-fill:#5d566d;");
            VBox texts = new VBox(4, heading, detail);
            texts.setMinWidth(0);
            HBox.setHgrow(texts, Priority.ALWAYS);

            Label fleche = new Label("→");
            fleche.setStyle("-fx-font-size:18px;-fx-font-weight:bold;-fx-text-fill:" + accent + ";");

            HBox contenu = new HBox(14, StatCards.iconBadge(rubrique.icon, accent), texts, fleche);
            contenu.setAlignment(Pos.CENTER_LEFT);

            Button card = new Button();
            card.setGraphic(contenu);
            card.setAccessibleText(rubrique.title);
            card.setAlignment(Pos.CENTER_LEFT);
            card.setMaxWidth(Double.MAX_VALUE);
            card.setPrefHeight(92);
            card.getStyleClass().addAll("edumanage-card", "inscriptions-shortcut");
            card.setOnAction(event -> navigation.get(rubrique).fire());
            // Le contenu prend toute la largeur de la carte (flèche calée à droite).
            contenu.prefWidthProperty().bind(card.widthProperty().subtract(40));
            cards.add(card, index % 3, index / 3);
            index++;
        }

        VBox content = new VBox(18, new VBox(6, title, subtitle), stats, acces, cards);
        content.setPadding(new Insets(28));
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("inscriptions-overview");
        return scroll;
    }

    private int compter(String sql) throws Exception {
        try (var c = com.edumanage.config.Database.getConnection();
             var ps = c.prepareStatement(sql);
             var r = ps.executeQuery()) {
            return r.next() ? r.getInt(1) : 0;
        }
    }
}
