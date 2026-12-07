package com.edumanage.ui;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.edumanage.config.Database;
import com.edumanage.dao.AttendanceDAO;
import com.edumanage.dao.SessionDAO;
import com.edumanage.dao.TrainerAttendanceDAO;
import com.edumanage.model.Attendance;
import com.edumanage.model.Session;
import com.edumanage.model.TrainerAttendance;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class AttendanceView {

    private final Stage stage;
    private final User user;

    // ============================================================
    // DAO
    // ============================================================

    private final SessionDAO sessionDAO = new SessionDAO();
    private final AttendanceDAO studentDAO = new AttendanceDAO();
    private final TrainerAttendanceDAO trainerDAO = new TrainerAttendanceDAO();

    // ============================================================
    // PRESENCES APPRENANTS
    // ============================================================

    private final ComboBox<SessionItem> sessions = new ComboBox<>();
    private final TableView<StudentRow> studentTable = new TableView<>();
    private final Label studentRate =
            new Label("Taux de présence : 0 %");

    // ============================================================
    // PRESENCES FORMATEURS
    // ============================================================

    private final DatePicker trainerDate =
            new DatePicker(LocalDate.now());

    private final TableView<TrainerRow> trainerTable =
            new TableView<>();

    private final Label trainerRate =
            new Label("Taux de présence : 0 %");

    // ============================================================
    // PRESENCES COMPTABLES
    // ============================================================

    private final DatePicker accountantDate =
            new DatePicker(LocalDate.now());

    private final TableView<AccountantRow> accountantTable =
            new TableView<>();

    private final Label accountantRate =
            new Label("Taux de présence : 0 %");

    // ============================================================
    // CONSTRUCTEUR
    // ============================================================

    public AttendanceView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    // ============================================================
    // BUILD PRINCIPAL
    // ============================================================

    public Parent build() {

        BorderPane root = new BorderPane();

        root.setStyle(
                "-fx-background-color:#f5f7fb;"
        );

        // --------------------------------------------------------
        // HEADER
        // --------------------------------------------------------

        HBox top = new HBox(12);
        top.setPadding(new Insets(15));

        Button back =
                new Button("← Retour au tableau de bord");

        back.setOnAction(e -> dashboard());

        Label title =
                new Label("Gestion des présences");

        title.setStyle(
                "-fx-font-size:22px;" +
                "-fx-font-weight:bold;"
        );

        Region spacer = new Region();

        HBox.setHgrow(
                spacer,
                Priority.ALWAYS
        );

        top.getChildren().addAll(
                back,
                title,
                spacer
        );

        root.setTop(top);

        // --------------------------------------------------------
        // ON DETERMINE LE ROLE
        // --------------------------------------------------------

        String role =
                user == null || user.role() == null
                        ? ""
                        : user.role().trim().toUpperCase();

        TabPane tabs = new TabPane();

        // ========================================================
        // ADMINISTRATEUR
        // ========================================================

        if ("ADMINISTRATEUR".equals(role)) {

            // ----------------------------------------------------
            // PRESENCES FORMATEURS
            // ----------------------------------------------------

            Tab trainersTab =
                    new Tab(
                            "Présences des formateurs",
                            buildTrainersPane()
                    );

            trainersTab.setClosable(false);

            // ----------------------------------------------------
            // PRESENCES COMPTABLES
            // ----------------------------------------------------

            Tab accountantsTab =
                    new Tab(
                            "Présences des comptables",
                            buildAccountantsPane()
                    );

            accountantsTab.setClosable(false);

            tabs.getTabs().addAll(
                    trainersTab,
                    accountantsTab
            );

            // Chargement
            loadTrainers();
            loadAccountants();
        }

        // ========================================================
        // FORMATEUR
        // ========================================================

        else if ("FORMATEUR".equals(role)) {

            Tab studentsTab =
                    new Tab(
                            "Présences des apprenants",
                            buildStudentsPane()
                    );

            studentsTab.setClosable(false);

            tabs.getTabs().add(studentsTab);

            // Chargement
            loadSessions();
        }

        // ========================================================
        // AUTRE ROLE
        // ========================================================

        else {

            Label message =
                    new Label(
                            "Aucune gestion des présences " +
                            "n'est disponible pour votre rôle."
                    );

            message.setStyle(
                    "-fx-font-size:16px;" +
                    "-fx-text-fill:#6b7280;"
            );

            StackPane emptyPane =
                    new StackPane(message);

            emptyPane.setPadding(
                    new Insets(30)
            );

            root.setCenter(emptyPane);

            return root;
        }

        root.setCenter(tabs);

        return root;
    }

    // ============================================================
    // PRESENCES DES APPRENANTS
    // ============================================================

    private Parent buildStudentsPane() {

        BorderPane pane =
                new BorderPane();

        VBox content =
                new VBox(12);

        content.setPadding(
                new Insets(15)
        );

        // --------------------------------------------------------
        // SELECTEUR SESSION
        // --------------------------------------------------------

        HBox selector =
                new HBox(10);

        sessions.setPromptText(
                "Sélectionner une session"
        );

        sessions.setPrefWidth(520);

        sessions.setOnAction(
                e -> loadStudents()
        );



        Button save =
                new Button(
                        "💾 Enregistrer les présences"
                );

        save.setStyle(
                "-fx-background-color:#16a34a;" +
                "-fx-text-fill:white;" +
                "-fx-font-weight:bold;"
        );

        save.setOnAction(
                e -> saveStudents()
        );

        studentRate.setStyle(
                "-fx-font-weight:bold;" +
                "-fx-font-size:14px;"
        );

        selector.getChildren().addAll(
                new Label("Session :"),
                sessions,
                studentRate,
                save
        );

        // --------------------------------------------------------
        // TABLE
        // --------------------------------------------------------

        studentTable.getColumns().clear();

        studentTable.getColumns().addAll(

                studentCol(
                        "Matricule",
                        StudentRow::matricule
                ),

                studentCol(
                        "Nom",
                        StudentRow::nom
                ),

                studentCol(
                        "Prénom",
                        StudentRow::prenom
                )
        );

        TableColumn<StudentRow, String> status =
                new TableColumn<>("Présence");

        status.setCellValueFactory(
                x -> new SimpleStringProperty(
                        x.getValue().present()
                                ? "Présent"
                                : "Absent"
                )
        );

        status.setCellFactory(
                c -> new TableCell<>() {

                    private final ComboBox<String> box =
                            new ComboBox<>(
                                    FXCollections.observableArrayList(
                                            "Présent",
                                            "Absent"
                                    )
                            );

                    {
                        box.setMaxWidth(
                                Double.MAX_VALUE
                        );

                        box.valueProperty().addListener(
                                (o, a, v) -> {

                                    if (!isEmpty()
                                            && v != null) {

                                        getTableView()
                                                .getItems()
                                                .get(getIndex())
                                                .setPresent(
                                                        "Présent".equals(v)
                                                );

                                        updateStudentRate();
                                    }
                                }
                        );
                    }

                    @Override
                    protected void updateItem(
                            String item,
                            boolean empty
                    ) {

                        super.updateItem(
                                item,
                                empty
                        );

                        if (empty) {

                            setGraphic(null);

                        } else {

                            StudentRow row =
                                    getTableView()
                                            .getItems()
                                            .get(getIndex());

                            box.setValue(
                                    row.present()
                                            ? "Présent"
                                            : "Absent"
                            );

                            setGraphic(box);
                        }
                    }
                }
        );

        studentTable.getColumns().add(status);

        studentTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS
        );

        studentTable.setPlaceholder(
                new Label(
                        "Sélectionnez une session pour afficher les apprenants."
                )
        );

        VBox.setVgrow(
                studentTable,
                Priority.ALWAYS
        );

        content.getChildren().addAll(
                selector,
                studentTable
        );

        pane.setCenter(content);

        return pane;
    }

    // ============================================================
    // PRESENCES DES FORMATEURS
    // ============================================================

    private Parent buildTrainersPane() {

        BorderPane pane =
                new BorderPane();

        VBox content =
                new VBox(12);

        content.setPadding(
                new Insets(15)
        );

        // --------------------------------------------------------
        // SELECTEUR DATE
        // --------------------------------------------------------

        HBox selector =
                new HBox(10);

        trainerDate.setOnAction(
                e -> loadTrainers()
        );

        trainerRate.setStyle(
                "-fx-font-weight:bold;" +
                "-fx-font-size:14px;"
        );



        Button save =
                new Button(
                        "💾 Enregistrer les présences"
                );

        save.setStyle(
                "-fx-background-color:#16a34a;" +
                "-fx-text-fill:white;" +
                "-fx-font-weight:bold;"
        );

        save.setOnAction(
                e -> saveTrainers()
        );

        selector.getChildren().addAll(
                new Label("Date :"),
                trainerDate,
                trainerRate,
                save
        );

        // --------------------------------------------------------
        // TABLE
        // --------------------------------------------------------

        trainerTable.getColumns().clear();

        trainerTable.getColumns().addAll(

                trainerCol(
                        "Nom",
                        TrainerRow::nom
                ),

                trainerCol(
                        "Prénom",
                        TrainerRow::prenom
                ),

                trainerCol(
                        "Email",
                        TrainerRow::email
                ),

                trainerCol(
                        "Téléphone",
                        TrainerRow::telephone
                )
        );

        TableColumn<TrainerRow, String> status =
                new TableColumn<>("Présence");

        status.setCellValueFactory(
                x -> new SimpleStringProperty(
                        x.getValue().present()
                                ? "Présent"
                                : "Absent"
                )
        );

        status.setCellFactory(
                c -> new TableCell<>() {

                    private final ComboBox<String> box =
                            new ComboBox<>(
                                    FXCollections.observableArrayList(
                                            "Présent",
                                            "Absent"
                                    )
                            );

                    {
                        box.setMaxWidth(
                                Double.MAX_VALUE
                        );

                        box.valueProperty().addListener(
                                (o, a, v) -> {

                                    if (!isEmpty()
                                            && v != null) {

                                        getTableView()
                                                .getItems()
                                                .get(getIndex())
                                                .setPresent(
                                                        "Présent".equals(v)
                                                );

                                        updateTrainerRate();
                                    }
                                }
                        );
                    }

                    @Override
                    protected void updateItem(
                            String item,
                            boolean empty
                    ) {

                        super.updateItem(
                                item,
                                empty
                        );

                        if (empty) {

                            setGraphic(null);

                        } else {

                            TrainerRow row =
                                    getTableView()
                                            .getItems()
                                            .get(getIndex());

                            box.setValue(
                                    row.present()
                                            ? "Présent"
                                            : "Absent"
                            );

                            setGraphic(box);
                        }
                    }
                }
        );

        trainerTable.getColumns().add(status);

        trainerTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS
        );

        trainerTable.setPlaceholder(
                new Label(
                        "Aucun formateur enregistré."
                )
        );

        VBox.setVgrow(
                trainerTable,
                Priority.ALWAYS
        );

        content.getChildren().addAll(
                selector,
                trainerTable
        );

        pane.setCenter(content);

        return pane;
    }

    // ============================================================
    // PRESENCES DES COMPTABLES
    // ============================================================

    private Parent buildAccountantsPane() {

        BorderPane pane =
                new BorderPane();

        VBox content =
                new VBox(12);

        content.setPadding(
                new Insets(15)
        );

        // --------------------------------------------------------
        // SELECTEUR DATE
        // --------------------------------------------------------

        HBox selector =
                new HBox(10);

        accountantDate.setOnAction(
                e -> loadAccountants()
        );

        accountantRate.setStyle(
                "-fx-font-weight:bold;" +
                "-fx-font-size:14px;"
        );



        Button save =
                new Button(
                        "💾 Enregistrer les présences"
                );

        save.setStyle(
                "-fx-background-color:#16a34a;" +
                "-fx-text-fill:white;" +
                "-fx-font-weight:bold;"
        );

        save.setOnAction(
                e -> saveAccountants()
        );

        selector.getChildren().addAll(
                new Label("Date :"),
                accountantDate,
                accountantRate,
                save
        );

        // --------------------------------------------------------
        // TABLE
        // --------------------------------------------------------

        accountantTable.getColumns().clear();

        accountantTable.getColumns().addAll(

                accountantCol(
                        "Nom",
                        AccountantRow::nom
                ),

                accountantCol(
                        "Prénom",
                        AccountantRow::prenom
                ),

                accountantCol(
                        "Nom d'utilisateur",
                        AccountantRow::username
                )
        );

        TableColumn<AccountantRow, String> status =
                new TableColumn<>("Présence");

        status.setCellValueFactory(
                x -> new SimpleStringProperty(
                        x.getValue().present()
                                ? "Présent"
                                : "Absent"
                )
        );

        status.setCellFactory(
                c -> new TableCell<>() {

                    private final ComboBox<String> box =
                            new ComboBox<>(
                                    FXCollections.observableArrayList(
                                            "Présent",
                                            "Absent"
                                    )
                            );

                    {
                        box.setMaxWidth(
                                Double.MAX_VALUE
                        );

                        box.valueProperty().addListener(
                                (o, a, v) -> {

                                    if (!isEmpty()
                                            && v != null) {

                                        getTableView()
                                                .getItems()
                                                .get(getIndex())
                                                .setPresent(
                                                        "Présent".equals(v)
                                                );

                                        updateAccountantRate();
                                    }
                                }
                        );
                    }

                    @Override
                    protected void updateItem(
                            String item,
                            boolean empty
                    ) {

                        super.updateItem(
                                item,
                                empty
                        );

                        if (empty) {

                            setGraphic(null);

                        } else {

                            AccountantRow row =
                                    getTableView()
                                            .getItems()
                                            .get(getIndex());

                            box.setValue(
                                    row.present()
                                            ? "Présent"
                                            : "Absent"
                            );

                            setGraphic(box);
                        }
                    }
                }
        );

        accountantTable.getColumns().add(status);

        accountantTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS
        );

        accountantTable.setPlaceholder(
                new Label(
                        "Aucun comptable enregistré."
                )
        );

        VBox.setVgrow(
                accountantTable,
                Priority.ALWAYS
        );

        content.getChildren().addAll(
                selector,
                accountantTable
        );

        pane.setCenter(content);

        return pane;
    }

    // ============================================================
    // COLONNES APPRENANTS
    // ============================================================

    private TableColumn<StudentRow, String> studentCol(
            String title,
            java.util.function.Function<StudentRow, String> f
    ) {

        TableColumn<StudentRow, String> c =
                new TableColumn<>(title);

        c.setCellValueFactory(
                x -> new SimpleStringProperty(
                        f.apply(x.getValue())
                )
        );

        return c;
    }

    // ============================================================
    // COLONNES FORMATEURS
    // ============================================================

    private TableColumn<TrainerRow, String> trainerCol(
            String title,
            java.util.function.Function<TrainerRow, String> f
    ) {

        TableColumn<TrainerRow, String> c =
                new TableColumn<>(title);

        c.setCellValueFactory(
                x -> new SimpleStringProperty(
                        f.apply(x.getValue())
                )
        );

        return c;
    }

    // ============================================================
    // COLONNES COMPTABLES
    // ============================================================

    private TableColumn<AccountantRow, String> accountantCol(
            String title,
            java.util.function.Function<AccountantRow, String> f
    ) {

        TableColumn<AccountantRow, String> c =
                new TableColumn<>(title);

        c.setCellValueFactory(
                x -> new SimpleStringProperty(
                        f.apply(x.getValue())
                )
        );

        return c;
    }

    // ============================================================
    // CHARGER LES SESSIONS
    // ============================================================

    private void loadSessions() {

        try {

            sessions.setItems(
                    FXCollections.observableArrayList()
            );

            for (Session s :
                    sessionDAO.search("")) {

                sessions.getItems().add(
                        new SessionItem(s)
                );
            }

            if (!sessions.getItems().isEmpty()) {

                sessions.getSelectionModel()
                        .selectFirst();

            } else {

                studentTable.getItems().clear();
            }

        } catch (Exception e) {

            Alerts.error(
                    "Présences apprenants",
                    e.getMessage()
            );
        }
    }

    // ============================================================
    // CHARGER LES APPRENANTS
    // ============================================================

    private void loadStudents() {

        SessionItem item =
                sessions.getValue();

        if (item == null) {

            studentTable.getItems().clear();
            return;
        }

        try {

            Map<Integer, Boolean> old =
                    studentDAO.findBySession(
                            item.s.id()
                    );

            var rows =
                    FXCollections
                            .<StudentRow>observableArrayList();

            String sql =
                    "SELECT id,matricule,nom,prenom " +
                    "FROM apprenants " +
                    "WHERE cohort_id=? " +
                    "ORDER BY nom,prenom";

            try (
                    Connection c =
                            Database.getConnection();

                    PreparedStatement p =
                            c.prepareStatement(sql)
            ) {

                p.setInt(
                        1,
                        item.s.cohortId()
                );

                try (
                        ResultSet r =
                                p.executeQuery()
                ) {

                    while (r.next()) {

                        int id =
                                r.getInt(1);

                        rows.add(
                                new StudentRow(
                                        id,
                                        r.getString(2),
                                        r.getString(3),
                                        r.getString(4),
                                        old.getOrDefault(
                                                id,
                                                false
                                        )
                                )
                        );
                    }
                }
            }

            studentTable.setItems(rows);

            updateStudentRate();

        } catch (Exception e) {

            Alerts.error(
                    "Présences apprenants",
                    e.getMessage()
            );
        }
    }

    // ============================================================
    // ENREGISTRER LES APPRENANTS
    // ============================================================

    private void saveStudents() {

        SessionItem item =
                sessions.getValue();

        if (item == null) {

            Alerts.info(
                    "Présences apprenants",
                    "Sélectionnez une session."
            );

            return;
        }

        try {

            List<Attendance> rows =
                    new ArrayList<>();

            for (StudentRow r :
                    studentTable.getItems()) {

                rows.add(
                        new Attendance(
                                r.id(),
                                item.s.id(),
                                r.present()
                        )
                );
            }

            studentDAO.saveAll(
                    item.s.id(),
                    rows
            );

            updateStudentRate();

            Alerts.info(
                    "Présences apprenants",
                    "Les présences ont été enregistrées."
            );

        } catch (Exception e) {

            Alerts.error(
                    "Présences apprenants",
                    e.getMessage()
            );
        }
    }

    // ============================================================
    // CHARGER LES FORMATEURS
    // ============================================================

    private void loadTrainers() {

        try {

            Map<Integer, Boolean> old =
                    trainerDAO.findByDate(
                            trainerDate.getValue()
                    );

            var rows =
                    FXCollections
                            .<TrainerRow>observableArrayList();

            String sql =
                    "SELECT id,nom,prenom,email,telephone " +
                    "FROM formateurs " +
                    "ORDER BY nom,prenom";

            try (
                    Connection c =
                            Database.getConnection();

                    PreparedStatement p =
                            c.prepareStatement(sql);

                    ResultSet r =
                            p.executeQuery()
            ) {

                while (r.next()) {

                    int id =
                            r.getInt("id");

                    rows.add(
                            new TrainerRow(
                                    id,
                                    r.getString("nom"),
                                    r.getString("prenom"),
                                    r.getString("email"),
                                    r.getString("telephone"),
                                    old.getOrDefault(
                                            id,
                                            false
                                    )
                            )
                    );
                }
            }

            trainerTable.setItems(rows);

            updateTrainerRate();

        } catch (Exception e) {

            Alerts.error(
                    "Présences formateurs",
                    e.getMessage()
            );
        }
    }

    // ============================================================
    // ENREGISTRER LES FORMATEURS
    // ============================================================

    private void saveTrainers() {

        try {

            LocalDate date =
                    trainerDate.getValue();

            List<TrainerAttendance> rows =
                    new ArrayList<>();

            for (TrainerRow r :
                    trainerTable.getItems()) {

                rows.add(
                        new TrainerAttendance(
                                r.id(),
                                date,
                                r.present()
                        )
                );
            }

            trainerDAO.saveAll(
                    date,
                    rows
            );

            updateTrainerRate();

            Alerts.info(
                    "Présences formateurs",
                    "Les présences des formateurs ont été enregistrées."
            );

        } catch (Exception e) {

            Alerts.error(
                    "Présences formateurs",
                    e.getMessage()
            );
        }
    }

    // ============================================================
    // CHARGER LES COMPTABLES
    // ============================================================

    private void loadAccountants() {

        try {

            Map<Integer, Boolean> old =
                    findAccountantAttendance(
                            accountantDate.getValue()
                    );

            var rows =
                    FXCollections
                            .<AccountantRow>observableArrayList();

            String sql =
                    "SELECT id,nom,prenom,username " +
                    "FROM utilisateurs " +
                    "WHERE role='COMPTABLE' " +
                    "AND actif=1 " +
                    "ORDER BY nom,prenom,username";

            try (
                    Connection c =
                            Database.getConnection();

                    PreparedStatement p =
                            c.prepareStatement(sql);

                    ResultSet r =
                            p.executeQuery()
            ) {

                while (r.next()) {

                    int id =
                            r.getInt("id");

                    rows.add(
                            new AccountantRow(
                                    id,
                                    r.getString("nom"),
                                    r.getString("prenom"),
                                    r.getString("username"),
                                    old.getOrDefault(
                                            id,
                                            false
                                    )
                            )
                    );
                }
            }

            accountantTable.setItems(rows);

            updateAccountantRate();

        } catch (Exception e) {

            Alerts.error(
                    "Présences comptables",
                    e.getMessage()
            );
        }
    }

    // ============================================================
    // RECHERCHER PRESENCES COMPTABLES
    // ============================================================

    private Map<Integer, Boolean> findAccountantAttendance(
            LocalDate date
    ) throws SQLException {

        Map<Integer, Boolean> result =
                new HashMap<>();

        String sql =
                "SELECT user_id,present " +
                "FROM presences " +
                "WHERE user_id IS NOT NULL AND date_presence=?";

        try (
                Connection c =
                        Database.getConnection();

                PreparedStatement p =
                        c.prepareStatement(sql)
        ) {

            p.setDate(
                    1,
                    Date.valueOf(date)
            );

            try (
                    ResultSet r =
                            p.executeQuery()
            ) {

                while (r.next()) {

                    result.put(
                            r.getInt("user_id"),
                            r.getBoolean("present")
                    );
                }
            }
        }

        return result;
    }

    // ============================================================
    // ENREGISTRER PRESENCES COMPTABLES
    // ============================================================

    private void saveAccountants() {

        try {

            LocalDate date =
                    accountantDate.getValue();

            String sql =
                    "INSERT INTO presences " +
                    "(user_id,date_presence,present) " +
                    "VALUES (?,?,?) " +
                    "ON DUPLICATE KEY UPDATE " +
                    "present=VALUES(present)";

            try (
                    Connection c =
                            Database.getConnection();

                    PreparedStatement p =
                            c.prepareStatement(sql)
            ) {

                for (
                        AccountantRow r :
                        accountantTable.getItems()
                ) {

                    p.setInt(
                            1,
                            r.id()
                    );

                    p.setDate(
                            2,
                            Date.valueOf(date)
                    );

                    p.setBoolean(
                            3,
                            r.present()
                    );

                    p.addBatch();
                }

                p.executeBatch();
            }

            updateAccountantRate();

            Alerts.info(
                    "Présences comptables",
                    "Les présences des comptables ont été enregistrées."
            );

        } catch (Exception e) {

            Alerts.error(
                    "Présences comptables",
                    e.getMessage()
            );
        }
    }

    // ============================================================
    // TAUX APPRENANTS
    // ============================================================

    private void updateStudentRate() {

        if (studentTable.getItems().isEmpty()) {

            studentRate.setText(
                    "Taux de présence : 0 %"
            );

            return;
        }

        long n =
                studentTable.getItems()
                        .stream()
                        .filter(StudentRow::present)
                        .count();

        studentRate.setText(
                String.format(
                        "Taux de présence : %.1f %%",
                        n * 100.0 /
                                studentTable.getItems().size()
                )
        );
    }

    // ============================================================
    // TAUX FORMATEURS
    // ============================================================

    private void updateTrainerRate() {

        if (trainerTable.getItems().isEmpty()) {

            trainerRate.setText(
                    "Taux de présence : 0 %"
            );

            return;
        }

        long n =
                trainerTable.getItems()
                        .stream()
                        .filter(TrainerRow::present)
                        .count();

        trainerRate.setText(
                String.format(
                        "Taux de présence : %.1f %%",
                        n * 100.0 /
                                trainerTable.getItems().size()
                )
        );
    }

    // ============================================================
    // TAUX COMPTABLES
    // ============================================================

    private void updateAccountantRate() {

        if (accountantTable.getItems().isEmpty()) {

            accountantRate.setText(
                    "Taux de présence : 0 %"
            );

            return;
        }

        long n =
                accountantTable.getItems()
                        .stream()
                        .filter(AccountantRow::present)
                        .count();

        accountantRate.setText(
                String.format(
                        "Taux de présence : %.1f %%",
                        n * 100.0 /
                                accountantTable.getItems().size()
                )
        );
    }

    // ============================================================
    // RETOUR TABLEAU DE BORD
    // ============================================================

    private void dashboard() {

        DashboardNavigation.showHome(stage, user);
    }

    // ============================================================
    // SESSION ITEM
    // ============================================================

    private static class SessionItem {

        final Session s;

        SessionItem(Session s) {
            this.s = s;
        }

        @Override
        public String toString() {

            return s.dateSession()
                    + " • "
                    + s.sujet()
                    + " • cohorte #"
                    + s.cohortId();
        }
    }

    // ============================================================
    // STUDENT ROW
    // ============================================================

    public static class StudentRow {

        final int id;

        final String matricule;
        final String nom;
        final String prenom;

        boolean present;

        StudentRow(
                int id,
                String matricule,
                String nom,
                String prenom,
                boolean present
        ) {

            this.id = id;
            this.matricule = matricule;
            this.nom = nom;
            this.prenom = prenom;
            this.present = present;
        }

        int id() {
            return id;
        }

        String matricule() {
            return matricule;
        }

        String nom() {
            return nom;
        }

        String prenom() {
            return prenom;
        }

        boolean present() {
            return present;
        }

        void setPresent(boolean value) {
            present = value;
        }
    }

    // ============================================================
    // TRAINER ROW
    // ============================================================

    public static class TrainerRow {

        final int id;

        final String nom;
        final String prenom;
        final String email;
        final String telephone;

        boolean present;

        TrainerRow(
                int id,
                String nom,
                String prenom,
                String email,
                String telephone,
                boolean present
        ) {

            this.id = id;
            this.nom = nom;
            this.prenom = prenom;
            this.email = email;
            this.telephone = telephone;
            this.present = present;
        }

        int id() {
            return id;
        }

        String nom() {
            return nom;
        }

        String prenom() {
            return prenom;
        }

        String email() {
            return email;
        }

        String telephone() {
            return telephone;
        }

        boolean present() {
            return present;
        }

        void setPresent(boolean value) {
            present = value;
        }
    }

    // ============================================================
    // ACCOUNTANT ROW
    // ============================================================

    public static class AccountantRow {

        final int id;

        final String nom;
        final String prenom;
        final String username;

        boolean present;

        AccountantRow(
                int id,
                String nom,
                String prenom,
                String username,
                boolean present
        ) {

            this.id = id;
            this.nom = nom;
            this.prenom = prenom;
            this.username = username;
            this.present = present;
        }

        int id() {
            return id;
        }

        String nom() {
            return nom == null
                    ? ""
                    : nom;
        }

        String prenom() {
            return prenom == null
                    ? ""
                    : prenom;
        }

        String username() {
            return username == null
                    ? ""
                    : username;
        }

        boolean present() {
            return present;
        }

        void setPresent(boolean value) {
            present = value;
        }
    }
}