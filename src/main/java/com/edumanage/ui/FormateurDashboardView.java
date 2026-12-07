package com.edumanage.ui;

import com.edumanage.dao.TrainerDAO;
import com.edumanage.model.Trainer;
import com.edumanage.model.User;
import com.edumanage.service.FormateurDashboardService;
import com.edumanage.util.Alerts;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.time.LocalDate;

public class FormateurDashboardView {
    private final Stage stage;
    private final User user;
    private final FixedDashboard workspace = new FixedDashboard();

    public FormateurDashboardView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        Button cohorts = workspace.section("👥   Mes cohortes", () -> new FormateurCohortView(stage, user).build());
        Button sessions = workspace.section("📅   Mes sessions", () -> new FormateurSessionView(stage, user).build());
        Button profile = workspace.section("👤   Mon profil", () -> new FormateurProfileView(stage, user).build());
        Button home = workspace.section("📊   Tableau de bord", () -> content(cohorts, sessions, profile));

        Button attendance = workspace.section("✓   Présences", () -> new FormateurSuiviView(stage, user).presences());
        Button grades = workspace.section("📝   Notes", () -> new FormateurSuiviView(stage, user).notes());
        Button depot = workspace.section("📂   Dépôt de cours", () -> new FormateurCoursView(stage, user).build());

        // Trait de séparation entre les rubriques de travail et « Mon profil ».
        Separator separator = new Separator();
        separator.setStyle("-fx-background-color:#ddd7e9;");

        VBox side = new VBox(8, new Label("ESPACE FORMATEUR"), home, cohorts, sessions, attendance, grades, depot,
                separator, profile);
        side.setPadding(new Insets(20, 12, 20, 12));
        return workspace.build(topBar(), side, home);
    }

    private Parent content(Button cohorts, Button sessions, Button profile) {
        Trainer trainer = null;
        try {
            trainer = new TrainerDAO().findByEmail(user.username());
        } catch (Exception ex) {
            Alerts.error("Formateur", ex.getMessage());
        }

        String date = LocalDate.now().format(FormateurLayout.DATE);
        String subtitle = trainer == null ? date : "Bienvenue, " + trainer.prenom() + " " + trainer.nom() + " · " + date;
        VBox page = FormateurLayout.page("Tableau de bord", subtitle);

        if (trainer == null) {
            page.getChildren().add(FormateurLayout.empty("Aucune fiche formateur associée à ce compte."));
        } else {
            Label title = FormateurLayout.label("Votre activité", "trainer-section-title");
            title.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(title, Priority.ALWAYS);
            HBox heading = new HBox(12, title);
            heading.setAlignment(Pos.CENTER_LEFT);
            page.getChildren().addAll(heading, activity(trainer));
        }

        VBox links = FormateurLayout.panel(
                FormateurLayout.label("Accès rapides", "trainer-section-title"),
                quickLink("Mes cohortes", "Consulter vos groupes et leurs périodes de formation.", cohorts),
                quickLink("Mes sessions", "Retrouver les dates et horaires de vos cours.", sessions),
                quickLink("Mon profil", "Mettre à jour vos coordonnées et votre mot de passe.", profile));
        page.getChildren().add(links);
        return FormateurLayout.scroll(page);
    }

    private Region activity(Trainer trainer) {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        try {
            var stats = new FormateurDashboardService().stats(trainer.id());
            int column = 0;
            for (var stat : stats.entrySet()) {
                ColumnConstraints width = new ColumnConstraints();
                width.setPercentWidth(100.0 / stats.size());
                grid.getColumnConstraints().add(width);

                // Carte au style commun (barre de couleur à gauche).
                VBox card = StatCards.card(stat.getKey(), stat.getValue().toString(), StatCards.accent(column));
                card.setMaxWidth(Double.MAX_VALUE);
                grid.add(card, column++, 0);
            }
        } catch (Exception ex) {
            return FormateurLayout.empty("Les indicateurs d’activité sont indisponibles.");
        }
        return grid;
    }

    private HBox quickLink(String title, String description, Button destination) {
        VBox text = new VBox(3, FormateurLayout.label(title, "trainer-section-title"),
                FormateurLayout.label(description, "trainer-caption"));
        text.setMinWidth(0);
        HBox.setHgrow(text, Priority.ALWAYS);
        Button open = FormateurLayout.button("Ouvrir →", destination::fire);
        open.setAccessibleText("Ouvrir " + title);
        HBox row = new HBox(12, text, open);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private HBox topBar() {
        Label logo = FormateurLayout.label(AppBrand.NAME, "trainer-brand");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label account = new Label(user.username() + " · Formateur");
        Button logout = new Button("Déconnexion");
        logout.setOnAction(e -> stage.setScene(new Scene(new LoginView(stage).build(), 1000, 650)));

        HBox bar = new HBox(15, logo, spacer, account, logout);
        bar.getStylesheets().add(FormateurLayout.STYLESHEET);
        bar.setPadding(new Insets(12, 20, 12, 20));
        bar.setAlignment(Pos.CENTER_LEFT);
        return bar;
    }
}
