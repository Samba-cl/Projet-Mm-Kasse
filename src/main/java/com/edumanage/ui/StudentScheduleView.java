package com.edumanage.ui;

import com.edumanage.config.Database;
import com.edumanage.dao.StudentDAO;
import com.edumanage.model.Student;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Affiche l'emploi du temps de la semaine d'un apprenant, jour par jour. */
public class StudentScheduleView {

    // Fenêtre principale et utilisateur connecté
    private final Stage stage;
    private final User user;

    // Sert à retrouver l'apprenant à partir de son email
    private final StudentDAO studentDAO = new StudentDAO();

    // Lundi de la semaine affichée (au départ : le lundi de la semaine en cours)
    private LocalDate weekStart =
            LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

    // Identifiant de la cohorte de l'apprenant (rempli dans build())
    private Integer cohortId;

    private static final int DAYS_PER_WEEK = 6;
    private final GridPane daysGrid = new GridPane();
    private final Label weekLabel = ScheduleStyle.label("", "schedule-week-range");
    private int columns = 3;

    public StudentScheduleView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        BorderPane root = new BorderPane();
        ScheduleStyle.install(root);

        Button back = ScheduleStyle.button("← Retour au tableau de bord",
                () -> DashboardNavigation.showHome(stage, user));
        VBox header = ScheduleStyle.header(back, "Mon emploi du temps",
                "Retrouvez les horaires, les matières et les formateurs de votre cohorte.");

        Button previous = ScheduleStyle.button("← Semaine précédente", () -> showWeek(weekStart.minusWeeks(1)));
        Button today = ScheduleStyle.button("Aujourd’hui", () -> showWeek(
                LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))));
        today.getStyleClass().add("schedule-primary");
        Button next = ScheduleStyle.button("Semaine suivante →", () -> showWeek(weekStart.plusWeeks(1)));

        FlowPane navigation = ScheduleStyle.toolbar();
        navigation.getChildren().addAll(previous, today, next);
        VBox controls = new VBox(10, weekLabel, navigation);
        controls.getStyleClass().add("schedule-controls");

        daysGrid.setHgap(12);
        daysGrid.setVgap(12);
        VBox content = new VBox(14, header, controls, daysGrid);
        content.getStyleClass().add("schedule-content");
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("schedule-scroll");
        scroll.viewportBoundsProperty().addListener((obs, oldBounds, bounds) -> {
            double width = bounds.getWidth();
            if (width <= 0) return;
            int visibleColumns = width >= 1230 ? 6 : width >= 660 ? 3 : width >= 430 ? 2 : 1;
            if (visibleColumns != columns) {
                columns = visibleColumns;
                layoutDays();
            }
        });
        root.setCenter(scroll);

        try {
            Student student = studentDAO.findByEmail(user.username());
            if (student == null) {
                throw new IllegalStateException("Votre profil apprenant est introuvable.");
            }
            cohortId = student.cohortId();
        } catch (Exception e) {
            Alerts.error("Emploi du temps", e.getMessage());
        }

        refresh();
        return root;
    }

    private void showWeek(LocalDate monday) {
        weekStart = monday;
        refresh();
    }

    private void refresh() {
        weekLabel.setText(ScheduleStyle.weekRange(weekStart));
        daysGrid.getChildren().clear();

        if (cohortId == null) {
            Label empty = ScheduleStyle.label("Aucun emploi du temps disponible pour votre profil.",
                    "schedule-empty-day");
            empty.setWrapText(true);
            daysGrid.add(empty, 0, 0, GridPane.REMAINING, 1);
            return;
        }

        Map<LocalDate, List<Row>> byDay = loadWeek();
        for (int day = 0; day < DAYS_PER_WEEK; day++) {
            LocalDate date = weekStart.plusDays(day);
            daysGrid.getChildren().add(dayColumn(date, byDay.getOrDefault(date, List.of())));
        }
        layoutDays();
    }

    private void layoutDays() {
        if (cohortId == null) return;

        daysGrid.getColumnConstraints().clear();
        for (int column = 0; column < columns; column++) {
            ColumnConstraints constraint = new ColumnConstraints();
            constraint.setPercentWidth(100.0 / columns);
            daysGrid.getColumnConstraints().add(constraint);
        }
        for (int day = 0; day < daysGrid.getChildren().size(); day++) {
            GridPane.setConstraints(daysGrid.getChildren().get(day), day % columns, day / columns);
        }
    }

    // Lit en base les sessions de la semaine pour la cohorte de l'apprenant
    private Map<LocalDate, List<Row>> loadWeek() {

        // Résultat : pour chaque date, la liste de ses cours
        Map<LocalDate, List<Row>> result = new HashMap<>();

        // Requête : sessions entre lundi et samedi, avec matière et formateur
        String sql =
                "SELECT s.date_session, s.heure_debut, s.heure_fin, s.sujet, s.description, " +
                "m.nom AS matiere, " +
                "CONCAT(COALESCE(t.prenom,''),' ',COALESCE(t.nom,'')) AS formateur " +
                "FROM seances s " +
                "LEFT JOIN matieres m ON m.id = s.matiere_id " +
                "LEFT JOIN formateurs t ON t.id = s.formateur_id " +
                "WHERE s.cohort_id = ? AND s.date_session BETWEEN ? AND ? " +
                "ORDER BY s.date_session, s.heure_debut";

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setInt(1, cohortId);                              // la cohorte
            p.setDate(2, Date.valueOf(weekStart));              // début : lundi
            p.setDate(3, Date.valueOf(weekStart.plusDays(DAYS_PER_WEEK - 1)));  // fin : samedi

            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {

                    // Matière : celle de la table matieres, sinon le "sujet" saisi
                    String subject = r.getString("matiere");
                    if (subject == null || subject.isBlank()) {
                        subject = r.getString("sujet");
                    }
                    if (subject == null || subject.isBlank()) {
                        subject = "Cours";
                    }

                    // Formateur (trim enlève les espaces en trop)
                    String teacher = r.getString("formateur").trim();

                    // Date de la session
                    LocalDate date = r.getDate("date_session").toLocalDate();

                    // Ajoute le cours dans la liste de son jour
                    result.computeIfAbsent(date, d -> new ArrayList<>()).add(new Row(
                            r.getTime("heure_debut").toLocalTime(),
                            r.getTime("heure_fin").toLocalTime(),
                            subject,
                            teacher,
                            r.getString("description")));
                }
            }
        } catch (Exception e) {
            Alerts.error("Emploi du temps", e.getMessage());
        }
        return result;
    }

    private VBox dayColumn(LocalDate date, List<Row> rows) {
        String dayName = date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.FRENCH);
        dayName = Character.toUpperCase(dayName.charAt(0)) + dayName.substring(1);
        VBox column = new VBox(8, ScheduleStyle.dayHeader(dayName, date));
        column.getStyleClass().add("schedule-day-card");
        column.setMinWidth(0);

        if (rows.isEmpty()) {
            Label empty = ScheduleStyle.label("Aucun cours", "schedule-empty-day");
            empty.setMaxWidth(Double.MAX_VALUE);
            column.getChildren().add(empty);
        }
        for (Row row : rows) {
            column.getChildren().add(sessionCard(row));
        }
        return column;
    }

    private VBox sessionCard(Row row) {
        Label time = ScheduleStyle.label(formatHeure(row.start()) + " – " + formatHeure(row.end()), "schedule-time");
        Label subject = ScheduleStyle.label(row.subject(), "schedule-subject");
        subject.setWrapText(true);
        VBox card = new VBox(6, time, subject);
        card.getStyleClass().addAll("schedule-event", "schedule-student-event");
        if (!row.teacher().isEmpty()) {
            Label teacher = ScheduleStyle.label("Formateur · " + row.teacher(), "schedule-muted");
            teacher.setWrapText(true);
            card.getChildren().add(teacher);
        }
        if (row.description() != null && !row.description().isBlank()) {
            Label description = ScheduleStyle.label(row.description(), "schedule-description");
            description.setWrapText(true);
            card.getChildren().add(description);
        }
        return card;
    }

    // Transforme une heure en texte court : 08:00 -> "08h", 10:30 -> "10h30"
    private String formatHeure(LocalTime t) {
        if (t.getMinute() == 0) {
            return String.format("%02dh", t.getHour());
        }
        return String.format("%02dh%02d", t.getHour(), t.getMinute());
    }

    // Un cours : heure de début, heure de fin, matière, formateur, description
    private record Row(LocalTime start, LocalTime end, String subject, String teacher, String description) {}
}
