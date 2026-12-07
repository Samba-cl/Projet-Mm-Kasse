package com.edumanage.ui;

import com.edumanage.model.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/** Page d'accueil secondaire avec les raccourcis vers les modules. */
public class HomeView {
    private final Stage stage;
    private final User user;

    public HomeView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color:#f3f6fb;");
        root.setTop(topBar());
        root.setLeft(sidebar());

        VBox content = new VBox(22);
        content.setPadding(new Insets(26, 30, 30, 30));

        Label title = new Label("Accueil");
        title.setStyle("-fx-font-size:30px;-fx-font-weight:bold;-fx-text-fill:#172033;");

        Label subtitle = new Label("Bienvenue dans " + AppBrand.NAME + ". Accédez rapidement aux modules les plus utilisés.");
        subtitle.setStyle("-fx-font-size:14px;-fx-text-fill:#6b7280;");

        HBox hero = new HBox(18);
        hero.setPadding(new Insets(20, 22, 20, 22));
        hero.setAlignment(Pos.CENTER_LEFT);
        hero.setStyle("-fx-background:linear-gradient(to right, #2563eb, #3b82f6); -fx-background-radius:18px; -fx-padding:22 24 22 24;");

        VBox heroText = new VBox(6);
        Label heroTitle = new Label("Tableau de bord général");
        heroTitle.setStyle("-fx-font-size:24px;-fx-font-weight:bold;-fx-text-fill:white;");

        Label heroDesc = new Label("Suivi des apprenants, des sessions, des présences, des notes et des exports en un seul endroit.");
        heroDesc.setWrapText(true);
        heroDesc.setStyle("-fx-font-size:13px;-fx-text-fill:#dbeafe;");

        Button openDashboard = new Button("Ouvrir le tableau de bord");
        openDashboard.setStyle("-fx-background-color:white;-fx-text-fill:#1d4ed8;-fx-font-weight:bold;-fx-background-radius:10px;");
        openDashboard.setOnAction(e -> {
            if ("APPRENANT".equals(user.role())) {
                stage.getScene().setRoot(new ApprenantDashboardView(stage, user).build());
            } else {
                stage.getScene().setRoot(DashboardNavigation.home(stage, user));
            }
        });

        heroText.getChildren().addAll(heroTitle, heroDesc, openDashboard);
        Label icon = new Label("🏫");
        icon.setStyle("-fx-font-size:56px;");
        hero.getChildren().addAll(heroText, icon);

        GridPane cards = new GridPane();
        cards.setHgap(18);
        cards.setVgap(18);

        String[][] modules = {
                {"👨‍🎓", "Apprenants", "Gestion des profils et suivis"},
                {"👨‍🏫", "Formateurs", "Liste et coordination"},
                {"🎓", "Formations", "Programmes et parcours"},
                {"👥", "Cohortes", "Groupes et promotions"},
                {"📚", "Matières", "Planification pédagogique"},
                {"📅", "Sessions", "Planning et réunions"},
                {"🟢", "Présences", "Suivi quotidien"},
                {"📝", "Notes", "Évaluations et résultats"},
                {"🏆", "Certificats", "Documents officiels"}
        };

        for (int i = 0; i < modules.length; i++) {
            String[] item = modules[i];
            VBox card = new VBox(8);
            card.setPadding(new Insets(18));
            card.setPrefSize(220, 120);
            card.setStyle("-fx-background-color:white;-fx-background-radius:14px;-fx-border-color:#e5e7eb;-fx-border-radius:14px;");

            Label iconLabel = new Label(item[0]);
            iconLabel.setStyle("-fx-font-size:26px;");

            Label name = new Label(item[1]);
            name.setStyle("-fx-font-size:16px;-fx-font-weight:bold;-fx-text-fill:#172033;");

            Label desc = new Label(item[2]);
            desc.setWrapText(true);
            desc.setStyle("-fx-font-size:12px;-fx-text-fill:#6b7280;");

            Button go = new Button("Ouvrir");
            go.setStyle("-fx-background-color:#eff6ff;-fx-text-fill:#1d4ed8;-fx-font-weight:bold;-fx-background-radius:8px;");
            go.setOnAction(e -> openModule(item[1]));

            card.getChildren().addAll(iconLabel, name, desc, go);
            cards.add(card, i % 3, i / 3);
        }

        content.getChildren().addAll(title, subtitle, hero, cards);

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color:transparent;-fx-background:transparent;");
        root.setCenter(scroll);
        return root;
    }

    private HBox topBar() {
        HBox bar = new HBox(15);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(14, 25, 14, 25));
        bar.setStyle("-fx-background-color:white;-fx-border-color:#e5e7eb;-fx-border-width:0 0 1 0;");

        Label logo = new Label(AppBrand.NAME);
        logo.setStyle("-fx-font-size:22px;-fx-font-weight:bold;-fx-text-fill:#2563eb;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label account = new Label(user.username() + " • " + user.role());
        account.setStyle("-fx-font-weight:bold;-fx-text-fill:#374151;");

        Button logout = new Button("Déconnexion");
        logout.setStyle("-fx-background-color:#fee2e2;-fx-text-fill:#b91c1c;-fx-font-weight:bold;");
        logout.setOnAction(e -> stage.setScene(new Scene(new LoginView(stage).build(), 1000, 650)));

        bar.getChildren().addAll(logo, spacer, account, logout);
        return bar;
    }

    private VBox sidebar() {
        VBox side = new VBox(8);
        side.setPadding(new Insets(20, 12, 20, 12));
        side.setPrefWidth(215);
        side.setStyle("-fx-background-color:#172033;");

        Label menu = new Label("MENU");
        menu.setStyle("-fx-text-fill:#9ca3af;-fx-font-size:11px;-fx-font-weight:bold;");

        Button accueil = sideButton("🏠", "Accueil", true);
        Button dashboard = sideButton("📊", "Tableau de bord", false);
        Button students = sideButton("👨‍🎓", "Apprenants", false);
        Button trainers = sideButton("👨‍🏫", "Formateurs", false);
        Button formations = sideButton("🎓", "Formations", false);
        Button sessions = sideButton("📅", "Sessions", false);

        accueil.setOnAction(e -> stage.getScene().setRoot(new HomeView(stage, user).build()));
        dashboard.setOnAction(e -> stage.getScene().setRoot(DashboardNavigation.home(stage, user)));
        students.setOnAction(e -> stage.getScene().setRoot(new StudentView(stage, user).build()));
        trainers.setOnAction(e -> stage.getScene().setRoot(new TrainerView(stage, user).build()));
        formations.setOnAction(e -> stage.getScene().setRoot(new FormationView(stage, user).build()));
        sessions.setOnAction(e -> stage.getScene().setRoot(new SessionView(stage, user).build()));

        side.getChildren().addAll(menu, accueil, dashboard, students, trainers, formations, sessions, new Separator());
        return side;
    }

    private Button sideButton(String icon, String text, boolean selected) {
        Button b = new Button(icon + "   " + text);
        b.setAlignment(Pos.CENTER_LEFT);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setPrefHeight(40);
        b.setStyle(selected
                ? "-fx-background-color:#2563eb;-fx-text-fill:white;-fx-font-weight:bold;-fx-background-radius:7px;"
                : "-fx-background-color:transparent;-fx-text-fill:#d1d5db;-fx-font-size:13px;");
        return b;
    }

    private void openModule(String moduleName) {
        switch (moduleName) {
            case "Apprenants" -> stage.getScene().setRoot(new StudentView(stage, user).build());
            case "Formateurs" -> stage.getScene().setRoot(new TrainerView(stage, user).build());
            case "Formations" -> stage.getScene().setRoot(new FormationView(stage, user).build());
            case "Cohortes" -> stage.getScene().setRoot(new CohortView(stage, user).build());
            case "Matières" -> stage.getScene().setRoot(new SubjectView(stage, user).build());
            case "Sessions" -> stage.getScene().setRoot(new SessionView(stage, user).build());
            case "Présences" -> stage.getScene().setRoot(new AttendanceView(stage, user).build());
            case "Notes" -> stage.getScene().setRoot(new GradeView(stage, user).build());
            case "Certificats" -> stage.getScene().setRoot(new CertificateView(stage, user).build());
            default -> stage.getScene().setRoot(DashboardNavigation.home(stage, user));
        }
    }
}
