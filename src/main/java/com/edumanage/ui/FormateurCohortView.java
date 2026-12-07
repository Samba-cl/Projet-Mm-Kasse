package com.edumanage.ui;

import com.edumanage.config.Database;
import com.edumanage.dao.CohortDAO;
import com.edumanage.dao.TrainerDAO;
import com.edumanage.model.Cohort;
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
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FormateurCohortView {
    private final Stage stage;
    private final User user;
    private final TextField searchField = new TextField();
    private final VBox cards = new VBox(10);
    private final Label count = new Label();
    private final Map<Integer, String> formationNames = new HashMap<>();
    private Trainer trainer;

    public FormateurCohortView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        try {
            trainer = new TrainerDAO().findByEmail(user.username());
            if (trainer != null) loadFormationNames();
        } catch (Exception ex) {
            Alerts.error("Mes cohortes", ex.getMessage());
        }

        searchField.setPromptText("Rechercher une cohorte");
        searchField.textProperty().addListener((obs, previous, current) -> loadCohorts());
        VBox page = FormateurLayout.listPage("Mes cohortes", "Consultez vos groupes et leurs périodes de formation.",
                searchField, count, cards, this::loadCohorts);
        loadCohorts();
        return FormateurLayout.view(stage, user, page);
    }

    private void loadCohorts() {
        if (trainer == null) {
            searchField.setDisable(true);
            cards.getChildren().setAll(FormateurLayout.empty("Aucune fiche formateur associée à ce compte."));
            return;
        }
        try {
            List<Cohort> list = new CohortDAO().findByTrainer(trainer.id(), searchField.getText());
            count.setText(list.size() + (list.size() == 1 ? " cohorte" : " cohortes"));
            cards.getChildren().clear();
            for (Cohort cohort : list) {
                String formation = formationNames.getOrDefault(cohort.formationId(), "Formation non renseignée");
                String period = formatDate(cohort.dateDebut()) + " – " + formatDate(cohort.dateFin());
                cards.getChildren().add(FormateurLayout.listCard("☷", cohort.nom(), formation, period));
            }
            if (list.isEmpty()) {
                String message = searchField.getText().isBlank()
                        ? "Aucune cohorte ne vous est attribuée."
                        : "Aucune cohorte ne correspond à votre recherche.";
                cards.getChildren().add(FormateurLayout.empty(message));
            }
        } catch (Exception ex) {
            Alerts.error("Mes cohortes", ex.getMessage());
        }
    }

    private String formatDate(String value) {
        if (value == null || value.isBlank()) return "—";
        try {
            return LocalDate.parse(value).format(FormateurLayout.DATE);
        } catch (DateTimeParseException ex) {
            return value;
        }
    }

    private void loadFormationNames() throws SQLException {
        try (Connection c = Database.getConnection();
             Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT id, nom FROM formations")) {
            while (r.next()) {
                formationNames.put(r.getInt("id"), r.getString("nom"));
            }
        }
    }
}
