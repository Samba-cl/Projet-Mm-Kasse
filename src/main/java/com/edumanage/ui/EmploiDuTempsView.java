package com.edumanage.ui;

import java.sql.Connection;

import java.sql.Date;

import java.sql.PreparedStatement;

import java.sql.ResultSet;

import java.sql.Time;

import java.time.DayOfWeek;

import java.time.LocalDate;

import java.time.LocalTime;

import java.time.format.DateTimeFormatter;

import java.time.temporal.TemporalAdjusters;

import com.edumanage.config.Database;

import com.edumanage.model.User;

import com.edumanage.util.Alerts;

import javafx.application.Platform;

import javafx.beans.binding.Bindings;

import javafx.geometry.Insets;

import javafx.scene.Node;

import javafx.scene.Parent;

import javafx.scene.control.Button;

import javafx.scene.control.ButtonBar;

import javafx.scene.control.ButtonType;

import javafx.scene.control.ComboBox;

import javafx.scene.control.DatePicker;

import javafx.scene.control.Dialog;

import javafx.scene.control.Label;

import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;

import javafx.scene.layout.BorderPane;

import javafx.scene.layout.ColumnConstraints;

import javafx.scene.layout.GridPane;
import javafx.scene.layout.FlowPane;

import javafx.scene.layout.Priority;

import javafx.scene.layout.VBox;

import javafx.stage.Stage;

/**

 * Emploi du temps par cohorte.

 *

 * Affichage :

 * - Lundi à Samedi

 * - créneaux de 08:00 à 20:00

 * - une seule cohorte affichée à la fois

 * - + pour ajouter une session

 * - un clic sur une session pour la modifier

 *

 * Une session contient :

 * - une matière

 * - un formateur

 * - une date

 * - une heure de début

 * - une heure de fin

 */

public class EmploiDuTempsView {

    private static final DateTimeFormatter TIME_FORMAT =

            DateTimeFormatter.ofPattern("HH:mm");

    private static final String[] JOURS = {

            "Lundi",

            "Mardi",

            "Mercredi",

            "Jeudi",

            "Vendredi",

            "Samedi"

    };

    private static final TimeSlot[] CRENEAUX = {

            new TimeSlot("08:00", "10:00"),

            new TimeSlot("10:00", "12:00"),

            new TimeSlot("12:00", "14:00"),

            new TimeSlot("14:00", "16:00"),

            new TimeSlot("16:00", "18:00"),

            new TimeSlot("18:00", "20:00")

    };

    private final Stage stage;

    private final User user;

    private BorderPane root;

    private GridPane timetable;

    private Label weekLabel;

    private Label selectedCohortLabel;

    private ComboBox<CohorteChoice> cohortSelector;

    private LocalDate weekStart;

    private CohorteChoice selectedCohorte;

    public EmploiDuTempsView(Stage stage, User user) {

        this.stage = stage;

        this.user = user;

        this.weekStart = LocalDate.now()

                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

    }

    // ============================================================

    // CONSTRUCTION DE LA PAGE

    // ============================================================

    public Parent build() {

        root = new BorderPane();

        ScheduleStyle.install(root);
        root.setCenter(content());

        if (!DashboardNavigation.hasWorkspace(stage)) {
            Platform.runLater(() -> {
                if (selectedCohorte == null) {
                    chooseCohorteDialog();
                }
            });
        }

        return root;

    }

    // ============================================================

    // CONTENU PRINCIPAL

    // ============================================================

    private VBox content() {
        Button back = ScheduleStyle.button("← Retour au tableau de bord",
                () -> DashboardNavigation.showHome(stage, user));
        VBox header = ScheduleStyle.header(back, "Emploi du temps",
                "Choisissez une cohorte. Utilisez + pour ajouter une séance ou ouvrez une séance pour la modifier.");

        Label cohortText = ScheduleStyle.label("Cohorte", "schedule-filter-label");
        cohortSelector = new ComboBox<>();
        cohortSelector.getStyleClass().add("schedule-cohort");
        cohortSelector.setPrefWidth(230);
        cohortSelector.setPromptText("Choisir une cohorte");
        cohortText.setLabelFor(cohortSelector);
        loadCohortes(cohortSelector);
        cohortSelector.setOnAction(e -> {
            selectedCohorte = cohortSelector.getValue();
            updateHeader();
            rebuildTimetable();
        });
        Button change = ScheduleStyle.button("Changer de cohorte", this::chooseCohorteDialog);

        FlowPane filters = ScheduleStyle.toolbar();
        filters.getChildren().addAll(cohortText, cohortSelector, change);

        weekLabel = ScheduleStyle.label("", "schedule-week-range");
        selectedCohortLabel = ScheduleStyle.label("", "schedule-badge");
        Button previous = ScheduleStyle.button("← Semaine précédente", () -> showWeek(weekStart.minusWeeks(1)));
        Button today = ScheduleStyle.button("Aujourd’hui", () -> showWeek(
                LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))));
        today.getStyleClass().add("schedule-primary");
        Button next = ScheduleStyle.button("Semaine suivante →", () -> showWeek(weekStart.plusWeeks(1)));

        FlowPane weekInfo = ScheduleStyle.toolbar();
        weekInfo.getChildren().addAll(weekLabel, selectedCohortLabel, previous, today, next);
        VBox controls = new VBox(10, filters, weekInfo);
        controls.getStyleClass().add("schedule-controls");

        timetable = new GridPane();
        timetable.setHgap(5);
        timetable.setVgap(5);
        timetable.getStyleClass().add("schedule-grid");
        ScrollPane scroll = new ScrollPane(timetable);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("schedule-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        updateHeader();
        rebuildTimetable();
        VBox content = new VBox(14, header, controls, scroll);
        content.getStyleClass().add("schedule-content");
        return content;
    }

    private void showWeek(LocalDate monday) {
        weekStart = monday;
        updateHeader();
        rebuildTimetable();
    }

    private void updateHeader() {

        if (weekLabel == null) {

            return;

        }

        weekLabel.setText(ScheduleStyle.weekRange(weekStart));
        selectedCohortLabel.setText(

                selectedCohorte == null

                        ? "Aucune cohorte sélectionnée"

                        : "Cohorte : "

                        + selectedCohorte.name

        );

    }

    // ============================================================

    // CHOIX DE LA COHORTE

    // ============================================================

    private void chooseCohorteDialog() {

        if (cohortSelector == null) {

            return;

        }

        Dialog<ButtonType> dialog =

                InternalFormLayout.dialog(stage);

        dialog.setTitle(

                "Choisir une cohorte"

        );

        dialog.setHeaderText(

                "Sélectionnez la cohorte dont vous voulez afficher l'emploi du temps."

        );

        ButtonType continueButton =

                new ButtonType(

                        "Afficher",

                        ButtonBar.ButtonData.OK_DONE

                );

        dialog.getDialogPane()

                .getButtonTypes()

                .addAll(

                        continueButton,

                        ButtonType.CANCEL

                );

        ComboBox<CohorteChoice> combo =

                new ComboBox<>();

        combo.setPrefWidth(320);

        combo.getItems().setAll(

                cohortSelector.getItems()

        );

        combo.setPromptText(

                "Choisir une cohorte"

        );

        if (selectedCohorte != null) {

            combo.setValue(

                    selectedCohorte

            );

        }

        VBox box =

                new VBox(

                        10,

                        new Label("Cohorte :"),

                        combo,

                        new Label(

                                "Un seul emploi du temps est affiché à la fois."

                        )

                );

        box.setPadding(

                new Insets(18)

        );

        box.setPrefWidth(380);

        dialog.getDialogPane()

                .setContent(box);

        Node button =

                dialog.getDialogPane()

                        .lookupButton(

                                continueButton

                        );

        button.disableProperty()

                .bind(

                        combo.valueProperty()

                                .isNull()

                );

        dialog.showAndWait()

                .ifPresent(result -> {

                    if (result == continueButton

                            && combo.getValue() != null) {

                        selectedCohorte =

                                combo.getValue();

                        cohortSelector.setValue(

                                selectedCohorte

                        );

                        updateHeader();

                        rebuildTimetable();

                    }

                });

    }

    // ============================================================

    // CONSTRUCTION DE LA GRILLE

    // ============================================================

    private void rebuildTimetable() {
        if (timetable == null) {
            return;
        }

        timetable.getChildren().clear();
        timetable.getColumnConstraints().clear();

        Label hours = ScheduleStyle.label("Horaires", "schedule-hours-heading");
        hours.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        timetable.add(hours, 0, 0);
        timetable.getColumnConstraints().add(new ColumnConstraints(72, 82, 100));

        for (int day = 0; day < JOURS.length; day++) {
            ColumnConstraints column = new ColumnConstraints(105, 145, Double.MAX_VALUE);
            column.setHgrow(Priority.ALWAYS);
            timetable.getColumnConstraints().add(column);
            LocalDate date = weekStart.plusDays(day);
            timetable.add(ScheduleStyle.dayHeader(JOURS[day], date), day + 1, 0);
        }

        for (int row = 0; row < CRENEAUX.length; row++) {
            TimeSlot slot = CRENEAUX[row];
            Label time = ScheduleStyle.label(slot.start + "\n" + slot.end, "schedule-hour");
            time.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
            timetable.add(time, 0, row + 1);

            for (int day = 0; day < JOURS.length; day++) {
                LocalDate date = weekStart.plusDays(day);
                SessionData session = selectedCohorte == null ? null : findSession(date, slot);
                Node cell = session == null ? emptyCell(date, slot) : sessionCell(session);
                timetable.add(cell, day + 1, row + 1);
            }
        }
    }

    private Button emptyCell(LocalDate date, TimeSlot slot) {
        Button button = new Button("+");
        button.getStyleClass().add("schedule-empty-slot");
        button.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        String action = "Ajouter une séance le " + date.toString() + " à " + slot.start;
        button.setAccessibleText(action);
        button.setTooltip(new Tooltip(action));
        button.setDisable(selectedCohorte == null);
        button.setOnAction(e -> showSessionForm(null, date, slot));
        return button;
    }

    private Button sessionCell(SessionData session) {
        String hours = session.start.format(TIME_FORMAT) + " – " + session.end.format(TIME_FORMAT);
        Label time = ScheduleStyle.label(hours, "schedule-time");
        Label subject = ScheduleStyle.label(session.subject, "schedule-subject");
        Label trainer = ScheduleStyle.label(session.formateur, "schedule-muted");

        Button button = new Button();
        VBox details = new VBox(4, time, subject, trainer);
        button.setGraphic(details);
        details.setMinWidth(0);
        details.maxWidthProperty().bind(Bindings.max(0, button.widthProperty().subtract(20)));
        button.getStyleClass().addAll("schedule-event", "schedule-grid-event");
        button.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        button.setAccessibleText("Ouvrir la séance " + session.subject + ", " + hours);
        button.setTooltip(new Tooltip(session.subject + "\n" + hours + " · " + session.formateur));
        button.setOnAction(e -> showSessionForm(session, session.date,
                new TimeSlot(session.start.format(TIME_FORMAT), session.end.format(TIME_FORMAT))));
        return button;
    }

    private SessionData findSession(

            LocalDate date,

            TimeSlot slot

    ) {

        String sql =

                "SELECT " +

                "s.id, " +

                "s.date_session, " +

                "s.heure_debut, " +

                "s.heure_fin, " +

                "s.sujet, " +

                "s.formateur_id, " +

                "COALESCE(" +

                "CONCAT(" +

                "COALESCE(t.prenom,''), ' ', " +

                "COALESCE(t.nom,'')" +

                "), '-') AS formateur " +

                "FROM seances s " +

                "LEFT JOIN formateurs t " +

                "ON t.id = s.formateur_id " +

                "WHERE s.cohort_id=? " +

                "AND s.date_session=? " +

                "AND s.heure_debut < ? " +

                "AND s.heure_fin > ? " +

                "ORDER BY s.heure_debut " +

                "LIMIT 1";

        try (

                Connection cn =

                        Database.getConnection();

                PreparedStatement ps =

                        cn.prepareStatement(sql)

        ) {

            ps.setInt(

                    1,

                    selectedCohorte.id

            );

            ps.setDate(

                    2,

                    Date.valueOf(date)

            );

            ps.setTime(

                    3,

                    Time.valueOf(

                            LocalTime.parse(

                                    slot.end

                            )

                    )

            );

            ps.setTime(

                    4,

                    Time.valueOf(

                            LocalTime.parse(

                                    slot.start

                            )

                    )

            );

            try (

                    ResultSet rs =

                            ps.executeQuery()

            ) {

                if (rs.next()) {

                    String subject =

                            rs.getString(

                                    "sujet"

                            );

                    if (subject == null

                            || subject.isBlank()) {

                        subject = "-";

                    }

                    String formateur =

                            rs.getString(

                                    "formateur"

                            );

                    if (formateur == null

                            || formateur.isBlank()) {

                        formateur = "Formateur non défini";

                    }

                    return new SessionData(

                            rs.getInt("id"),

                            date,

                            rs.getTime(

                                    "heure_debut"

                            ).toLocalTime(),

                            rs.getTime(

                                    "heure_fin"

                            ).toLocalTime(),

                            subject,

                            rs.getInt(

                                    "formateur_id"

                            ),

                            formateur

                    );

                }

            }

        } catch (Exception ex) {

            Alerts.error(

                    "Emploi du temps",

                    "Impossible de charger la session : "

                            + ex.getMessage()

            );

        }

        return null;

    }

    // ============================================================

    // FORMULAIRE AJOUT / MODIFICATION

    // ============================================================

    private void showSessionForm(

            SessionData existing,

            LocalDate defaultDate,

            TimeSlot defaultSlot

    ) {

        if (selectedCohorte == null) {

            Alerts.error(

                    "Emploi du temps",

                    "Sélectionnez d'abord une cohorte."

            );

            return;

        }

        Dialog<ButtonType> dialog =

                InternalFormLayout.dialog(stage);

        dialog.setTitle(

                existing == null

                        ? "Ajouter une session"

                        : "Modifier la session"

        );

        dialog.setHeaderText(

                "Cohorte : "

                        + selectedCohorte.name

        );

        ButtonType save =

                new ButtonType(

                        "Enregistrer",

                        ButtonBar.ButtonData.OK_DONE

                );

        dialog.getDialogPane()

                .getButtonTypes()

                .addAll(

                        save,

                        ButtonType.CANCEL

                );

        // --------------------------------------------------------

        // DATE

        // --------------------------------------------------------

        DatePicker datePicker =

                new DatePicker(

                        existing == null

                                ? defaultDate

                                : existing.date

                );

        datePicker.setPrefWidth(300);

        // --------------------------------------------------------

        // HEURE DEBUT

        // --------------------------------------------------------

        ComboBox<String> startBox =

                new ComboBox<>();

        // --------------------------------------------------------

        // HEURE FIN

        // --------------------------------------------------------

        ComboBox<String> endBox =

                new ComboBox<>();

        for (TimeSlot slot : CRENEAUX) {

            startBox.getItems()

                    .add(slot.start);

            endBox.getItems()

                    .add(slot.end);

        }

        startBox.setPrefWidth(140);

        endBox.setPrefWidth(140);

        startBox.setValue(

                existing == null

                        ? defaultSlot.start

                        : existing.start.format(

                                TIME_FORMAT

                        )

        );

        endBox.setValue(

                existing == null

                        ? defaultSlot.end

                        : existing.end.format(

                                TIME_FORMAT

                        )

        );

        // --------------------------------------------------------

        // MATIERE

        // --------------------------------------------------------

        ComboBox<SubjectChoice> subjectBox =

                new ComboBox<>();

        subjectBox.setPrefWidth(300);

        subjectBox.setPromptText(

                "Sélectionner une matière"

        );

        loadSubjectsForCohorte(

                subjectBox

        );

        if (existing != null) {

            selectSubject(

                    subjectBox,

                    existing.subject

            );

        }

        // --------------------------------------------------------

        // FORMATEUR

        // --------------------------------------------------------

        // Le formateur est lié à la matière sélectionnée.

        ComboBox<FormateurChoice> formateurBox =

                new ComboBox<>();

        formateurBox.setPrefWidth(300);

        formateurBox.setPromptText("Formateur de la matière");

        formateurBox.setDisable(true);

        subjectBox.valueProperty().addListener((obs, oldSubject, newSubject) -> {

            formateurBox.getItems().clear();

            formateurBox.setValue(null);

            if (newSubject == null || newSubject.trainerId <= 0) {

                return;

            }

            FormateurChoice trainer = findFormateur(newSubject.trainerId);

            if (trainer != null) {

                formateurBox.getItems().add(trainer);

                formateurBox.setValue(trainer);

            }

        });

        if (existing != null) {

            selectSubject(subjectBox, existing.subject);

        }

        // --------------------------------------------------------

        // FORMULAIRE

        // --------------------------------------------------------

        GridPane form =

                InternalFormLayout.grid();

        form.setHgap(12);

        form.setVgap(12);

        form.setPadding(

                new Insets(18)

        );

        form.add(

                new Label("Cohorte :"),

                0,

                0

        );

        Label cohortLabel =

                new Label(

                        selectedCohorte.name

                );

        cohortLabel.setStyle(

                "-fx-font-weight:bold;"

        );

        form.add(

                cohortLabel,

                1,

                0

        );

        form.add(

                new Label("Date :"),

                0,

                1

        );

        form.add(

                datePicker,

                1,

                1

        );

        form.add(

                new Label("Heure début :"),

                0,

                2

        );

        form.add(

                startBox,

                1,

                2

        );

        form.add(

                new Label("Heure fin :"),

                0,

                3

        );

        form.add(

                endBox,

                1,

                3

        );

        form.add(

                new Label("Matière :"),

                0,

                4

        );

        form.add(

                subjectBox,

                1,

                4

        );

        // Le formateur n'est plus affiché : il est repris automatiquement
        // de la matière choisie (formateurBox reste utilisé à l'enregistrement).

        Label info =

                new Label(

                        "Seules les matières de la formation de cette cohorte sont affichées."

                );

        info.setStyle(

                "-fx-font-size:11px;" +

                "-fx-text-fill:#5d566d;"

        );

        form.add(

                info,

                1,

                5

        );

        dialog.getDialogPane()

                .setContent(form);

        // --------------------------------------------------------

        // VALIDATION

        // --------------------------------------------------------

        Node saveButton =

                dialog.getDialogPane()

                        .lookupButton(save);

        saveButton.addEventFilter(

                javafx.event.ActionEvent.ACTION,

                event -> {

                    if (datePicker.getValue() == null

                            || startBox.getValue() == null

                            || endBox.getValue() == null

                            || subjectBox.getValue() == null

                            || formateurBox.getValue() == null) {

                        Alerts.error(

                                "Emploi du temps",

                                "Sélectionnez une matière possédant un formateur associé."

                        );

                        event.consume();

                        return;

                    }

                    LocalTime start =

                            LocalTime.parse(

                                    startBox.getValue()

                            );

                    LocalTime end =

                            LocalTime.parse(

                                    endBox.getValue()

                            );

                    if (!end.isAfter(start)) {

                        Alerts.error(

                                "Emploi du temps",

                                "L'heure de fin doit être après l'heure de début."

                        );

                        event.consume();

                        return;

                    }

                    if (hasConflict(

                            existing == null

                                    ? null

                                    : existing.id,

                            datePicker.getValue(),

                            start,

                            end

                    )) {

                        Alerts.error(

                                "Conflit",

                                "Cette cohorte possède déjà une session sur ce créneau."

                        );

                        event.consume();

                    }

                }

        );

        // --------------------------------------------------------

        // ENREGISTREMENT

        // --------------------------------------------------------

        dialog.showAndWait()

                .ifPresent(result -> {

                    if (result == save) {

                        saveSession(

                                existing == null

                                        ? null

                                        : existing.id,

                                datePicker.getValue(),

                                LocalTime.parse(

                                        startBox.getValue()

                                ),

                                LocalTime.parse(

                                        endBox.getValue()

                                ),

                                subjectBox.getValue().name,

                                formateurBox.getValue().id

                        );

                        rebuildTimetable();

                    }

                });

    }

    // ============================================================

    // CHARGER LES COHORTES

    // ============================================================

    private void loadCohortes(

            ComboBox<CohorteChoice> combo

    ) {

        combo.getItems().clear();

        String sql =

                "SELECT id, nom, formation_id " +

                "FROM cohortes " +

                "ORDER BY nom";

        try (

                Connection cn =

                        Database.getConnection();

                PreparedStatement ps =

                        cn.prepareStatement(sql);

                ResultSet rs =

                        ps.executeQuery()

        ) {

            while (rs.next()) {

                combo.getItems()

                        .add(

                                new CohorteChoice(

                                        rs.getInt("id"),

                                        rs.getString("nom"),

                                        rs.getInt(

                                                "formation_id"

                                        )

                                )

                        );

            }

        } catch (Exception ex) {

            Alerts.error(

                    "Cohortes",

                    "Impossible de charger les cohortes : "

                            + ex.getMessage()

            );

        }

    }

    // ============================================================

    // CHARGER LES MATIERES

    // ============================================================

    private void loadSubjectsForCohorte(

            ComboBox<SubjectChoice> combo

    ) {

        combo.getItems().clear();

               // Requête : on récupère les matières rattachées directement à la cohorte choisie

        String sql =

                "SELECT s.id, s.nom, s.trainer_id " +
                "FROM matieres s " +
                "WHERE s.cohort_id = ? " +
                "ORDER BY s.nom";

        try (

                Connection cn =

                        Database.getConnection();

                PreparedStatement ps =

                        cn.prepareStatement(sql)

        ) {

            ps.setInt(

                    1,

                    selectedCohorte.id

            );

            try (

                    ResultSet rs =

                            ps.executeQuery()

            ) {

                while (rs.next()) {

                    combo.getItems()

                            .add(

                                    new SubjectChoice(

                                            rs.getInt("id"),

                                            rs.getString("nom"),

                                            rs.getInt("trainer_id")

                                    )

                            );

                }

            }

        } catch (Exception ex) {

            Alerts.error(

                    "Matières",

                    "Impossible de charger les matières : "

                            + ex.getMessage()

            );

        }

    }

    // ============================================================

    // CHARGER UN FORMATEUR PAR SON ID

    // ============================================================

    private FormateurChoice findFormateur(int trainerId) {

        String sql =

                "SELECT id, nom, prenom " +

                "FROM formateurs " +

                "WHERE id=?";

        try (

                Connection cn = Database.getConnection();

                PreparedStatement ps = cn.prepareStatement(sql)

        ) {

            ps.setInt(1, trainerId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    return new FormateurChoice(

                            rs.getInt("id"),

                            rs.getString("nom"),

                            rs.getString("prenom")

                    );

                }

            }

        } catch (Exception ex) {

            Alerts.error(

                    "Formateur",

                    "Impossible de charger le formateur : " + ex.getMessage()

            );

        }

        return null;

    }

    // ============================================================

    // SELECTIONNER UNE MATIERE

    // ============================================================

    private void selectSubject(

            ComboBox<SubjectChoice> combo,

            String name

    ) {

        for (SubjectChoice subject :

                combo.getItems()) {

            if (subject.name.equalsIgnoreCase(name)) {

                combo.setValue(subject);

                return;

            }

        }

    }

    // ============================================================

    // VERIFIER LES CONFLITS

    // ============================================================

    private boolean hasConflict(

            Integer sessionId,

            LocalDate date,

            LocalTime start,

            LocalTime end

    ) {

        String sql =

                "SELECT COUNT(*) " +

                "FROM seances " +

                "WHERE cohort_id=? " +

                "AND date_session=? " +

                "AND heure_debut < ? " +

                "AND heure_fin > ? " +

                (

                        sessionId == null

                                ? ""

                                : "AND id <> ?"

                );

        try (

                Connection cn =

                        Database.getConnection();

                PreparedStatement ps =

                        cn.prepareStatement(sql)

        ) {

            ps.setInt(

                    1,

                    selectedCohorte.id

            );

            ps.setDate(

                    2,

                    Date.valueOf(date)

            );

            ps.setTime(

                    3,

                    Time.valueOf(end)

            );

            ps.setTime(

                    4,

                    Time.valueOf(start)

            );

            if (sessionId != null) {

                ps.setInt(

                        5,

                        sessionId

                );

            }

            try (

                    ResultSet rs =

                            ps.executeQuery()

            ) {

                return rs.next()

                        && rs.getInt(1) > 0;

            }

        } catch (Exception ex) {

            Alerts.error(

                    "Emploi du temps",

                    "Impossible de vérifier le conflit : "

                            + ex.getMessage()

            );

            return true;

        }

    }

    // ============================================================

    // ENREGISTRER LA SESSION

    // ============================================================

    private void saveSession(

            Integer id,

            LocalDate date,

            LocalTime start,

            LocalTime end,

            String subject,

            int formateurId

    ) {

        String sql;

        if (id == null) {

            sql =

                    "INSERT INTO seances " +

                    "(cohort_id, date_session, heure_debut, heure_fin, sujet, formateur_id) " +

                    "VALUES (?, ?, ?, ?, ?, ?)";

        } else {

            sql =

                    "UPDATE seances SET " +

                    "date_session=?, " +

                    "heure_debut=?, " +

                    "heure_fin=?, " +

                    "sujet=?, " +

                    "formateur_id=? " +

                    "WHERE id=? AND cohort_id=?";

        }

        try (

                Connection cn =

                        Database.getConnection();

                PreparedStatement ps =

                        cn.prepareStatement(sql)

        ) {

            if (id == null) {

                ps.setInt(

                        1,

                        selectedCohorte.id

                );

                ps.setDate(

                        2,

                        Date.valueOf(date)

                );

                ps.setTime(

                        3,

                        Time.valueOf(start)

                );

                ps.setTime(

                        4,

                        Time.valueOf(end)

                );

                ps.setString(

                        5,

                        subject

                );

                ps.setInt(

                        6,

                        formateurId

                );

            } else {

                ps.setDate(

                        1,

                        Date.valueOf(date)

                );

                ps.setTime(

                        2,

                        Time.valueOf(start)

                );

                ps.setTime(

                        3,

                        Time.valueOf(end)

                );

                ps.setString(

                        4,

                        subject

                );

                ps.setInt(

                        5,

                        formateurId

                );

                ps.setInt(

                        6,

                        id

                );

                ps.setInt(

                        7,

                        selectedCohorte.id

                );

            }

            ps.executeUpdate();

        } catch (Exception ex) {

            Alerts.error(

                    "Emploi du temps",

                    "Erreur lors de l'enregistrement : "

                            + ex.getMessage()

            );

        }

    }

    // ============================================================

    // CLASSE COHORTE

    // ============================================================

    public static class CohorteChoice {

        final int id;

        final String name;

        final int formationId;

        CohorteChoice(

                int id,

                String name,

                int formationId

        ) {

            this.id = id;

            this.name = name;

            this.formationId = formationId;

        }

        @Override

        public String toString() {

            return name;

        }

    }

    // ============================================================

    // CLASSE MATIERE

    // ============================================================

    public static class SubjectChoice {

        final int id;

        final String name;

        final int trainerId;

        SubjectChoice(

                int id,

                String name,

                int trainerId

        ) {

            this.id = id;

            this.name = name;

            this.trainerId = trainerId;

        }

        @Override

        public String toString() {

            return name;

        }

    }

    // ============================================================

    // CLASSE FORMATEUR

    // ============================================================

    public static class FormateurChoice {

        final int id;

        final String nom;

        final String prenom;

        FormateurChoice(

                int id,

                String nom,

                String prenom

        ) {

            this.id = id;

            this.nom = nom;

            this.prenom = prenom;

        }

        @Override

        public String toString() {

            String p =

                    prenom == null

                            ? ""

                            : prenom.trim();

            String n =

                    nom == null

                            ? ""

                            : nom.trim();

            return (

                    p + " " + n

            ).trim();

        }

    }

    // ============================================================

    // CRENEAU

    // ============================================================

    private static class TimeSlot {

        final String start;

        final String end;

        TimeSlot(

                String start,

                String end

        ) {

            this.start = start;

            this.end = end;

        }

    }

    // ============================================================

    // DONNEES SESSION

    // ============================================================

    private static class SessionData {

        final int id;

        final LocalDate date;

        final LocalTime start;

        final LocalTime end;

        final String subject;

        final int formateurId;

        final String formateur;

        SessionData(

                int id,

                LocalDate date,

                LocalTime start,

                LocalTime end,

                String subject,

                int formateurId,

                String formateur

        ) {

            this.id = id;

            this.date = date;

            this.start = start;

            this.end = end;

            this.subject = subject;

            this.formateurId = formateurId;

            this.formateur = formateur;

        }

    }

}
