package com.edumanage.ui;

import com.edumanage.config.Database;
import com.edumanage.dao.SessionDAO;
import com.edumanage.dao.TrainerDAO;
import com.edumanage.model.Session;
import com.edumanage.model.Trainer;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FormateurSessionView {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private final Stage stage;
    private final User user;
    private final TextField searchField = new TextField();
    private final VBox cards = new VBox(10);
    private final Label count = new Label();
    private final Map<Integer, String> cohortNames = new HashMap<>();
    private Trainer trainer;

    public FormateurSessionView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        try {
            trainer = new TrainerDAO().findByEmail(user.username());
            if (trainer != null) loadCohortNames();
        } catch (Exception ex) {
            Alerts.error("Mes sessions", ex.getMessage());
        }

        searchField.setPromptText("Rechercher par sujet");
        searchField.textProperty().addListener((obs, previous, current) -> loadSessions());
        VBox page = FormateurLayout.listPage("Mes sessions", "Retrouvez les dates, les horaires et les groupes de vos cours.",
                searchField, count, cards, this::loadSessions);
        loadSessions();
        return FormateurLayout.view(stage, user, page);
    }

    private void loadSessions() {
        if (trainer == null) {
            searchField.setDisable(true);
            cards.getChildren().setAll(FormateurLayout.empty("Aucune fiche formateur associée à ce compte."));
            return;
        }
        try {
            List<Session> list = new SessionDAO().findByTrainer(trainer.id(), searchField.getText());
            count.setText(list.size() + (list.size() == 1 ? " session" : " sessions"));
            cards.getChildren().clear();
            for (Session session : list) {
                String title = session.sujet() == null || session.sujet().isBlank() ? "Session sans sujet" : session.sujet();
                String cohort = cohortNames.getOrDefault(session.cohortId(), "Cohorte non renseignée");
                String period = session.dateSession().format(FormateurLayout.DATE) + " · "
                        + session.heureDebut().format(TIME) + " – " + session.heureFin().format(TIME);
                cards.getChildren().add(FormateurLayout.listCard("◷", title, cohort, period));
            }
            if (list.isEmpty()) {
                String message = searchField.getText().isBlank()
                        ? "Aucune session ne vous est attribuée."
                        : "Aucune session ne correspond à votre recherche.";
                cards.getChildren().add(FormateurLayout.empty(message));
            }
        } catch (Exception ex) {
            Alerts.error("Mes sessions", ex.getMessage());
        }
    }

    private void loadCohortNames() throws SQLException {
        try (Connection c = Database.getConnection();
             Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT id, nom FROM cohortes")) {
            while (r.next()) {
                cohortNames.put(r.getInt("id"), r.getString("nom"));
            }
        }
    }
}
