package com.edumanage.ui;

import com.edumanage.config.Database;
import com.edumanage.dao.AttendanceDAO;
import com.edumanage.dao.GradeDAO;
import com.edumanage.dao.TrainerDAO;
import com.edumanage.model.Attendance;
import com.edumanage.model.Grade;
import com.edumanage.model.Trainer;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Rubriques « Notes » et « Présences » de l'espace formateur.
 *  - Notes : le formateur saisit, modifie et supprime les notes de SES matières.
 *  - Présences : le formateur fait l'appel des apprenants à SES séances,
 *    et consulte ses propres présences enregistrées par l'administration.
 */
public class FormateurSuiviView {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH);

    private final Stage stage;
    private final User user;
    private final GradeDAO gradeDAO = new GradeDAO();
    private final AttendanceDAO attendanceDAO = new AttendanceDAO();

    public FormateurSuiviView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    // ------------------------------------------------------------ modèles internes
    private record Matiere(int id, String nom, int cohortId, String cohorte, double coefficient) {
        @Override public String toString() { return nom + " — " + cohorte; }
    }
    private record Cohorte(int id, String nom) {
        @Override public String toString() { return nom; }
    }
    private record Apprenant(int id, String matricule, String nom) {
        @Override public String toString() { return (matricule == null ? "" : matricule + " - ") + nom; }
    }
    private record NoteRow(int id, int studentId, int cohortId, String cohorte, String matiere,
                           String apprenant, String matricule, double note, double coefficient) {}
    private record Seance(int id, int cohortId, String cohorte, String matiere, LocalDate date,
                          String debut, String fin) {
        @Override public String toString() {
            return date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + " · " + debut + "–" + fin
                    + " · " + matiere + " (" + cohorte + ")";
        }
    }

    // =================================================================
    // NOTES
    // =================================================================

    public Parent notes() {
        VBox page = FormateurLayout.page("Notes", "Saisissez les notes des apprenants dans les matières que vous enseignez.");
        Trainer trainer = trainer(page);
        if (trainer == null) return FormateurLayout.view(stage, user, page);

        TableView<NoteRow> table = new TableView<>();
        table.getColumns().add(col("Cohorte", NoteRow::cohorte));
        table.getColumns().add(col("Matière", NoteRow::matiere));
        table.getColumns().add(col("Apprenant", NoteRow::apprenant));
        table.getColumns().add(col("Matricule", r -> texte(r.matricule())));
        table.getColumns().add(col("Note", r -> String.format(Locale.FRANCE, "%.2f / 20", r.note())));
        table.getColumns().add(col("Coefficient", r -> String.format(Locale.FRANCE, "%.2f", r.coefficient())));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(new Label("Aucune note n'est encore enregistrée."));
        table.setPrefHeight(460);

        Label compteur = FormateurLayout.label("", "trainer-caption");
        Runnable charger = () -> {
            try {
                List<NoteRow> rows = chargerNotes(trainer.id());
                table.setItems(FXCollections.observableArrayList(rows));
                compteur.setText(rows.isEmpty() ? "Aucune note n'est encore enregistrée."
                        : rows.size() + (rows.size() > 1 ? " notes enregistrées" : " note enregistrée"));
            } catch (Exception ex) {
                Alerts.error("Notes", ex.getMessage());
            }
        };

        Button add = ActionButtons.primary(new Button("+  Ajouter une note"));
        Button edit = ActionButtons.edit(new Button("✎  Modifier"));
        Button delete = ActionButtons.danger(new Button("✕  Supprimer"));
        add.setOnAction(e -> { if (formulaireNote(trainer, null)) charger.run(); });
        edit.setOnAction(e -> {
            NoteRow selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) { Alerts.info("Notes", "Sélectionnez une note à modifier."); return; }
            if (formulaireNote(trainer, selected)) charger.run();
        });
        table.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2 && table.getSelectionModel().getSelectedItem() != null) edit.fire();
        });
        delete.setOnAction(e -> {
            NoteRow selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) { Alerts.info("Notes", "Sélectionnez une note à supprimer."); return; }
            if (!MaterialDialog.confirmDanger("Supprimer la note",
                    "Supprimer la note de " + selected.apprenant() + " en " + selected.matiere() + " ?", "Supprimer")) return;
            try {
                gradeDAO.delete(selected.id());
                charger.run();
            } catch (Exception ex) {
                Alerts.error("Notes", ex.getMessage());
            }
        });

        HBox actions = new HBox(10, add, edit, delete);
        actions.setAlignment(Pos.CENTER_LEFT);
        page.getChildren().add(FormateurLayout.panel(actions, compteur, table));
        charger.run();
        return FormateurLayout.view(stage, user, page);
    }

    private List<NoteRow> chargerNotes(int trainerId) throws Exception {
        String sql = """
            SELECT n.id, n.student_id, a.cohort_id, c.nom AS cohorte, n.matiere,
                   TRIM(CONCAT(COALESCE(a.prenom, ''), ' ', COALESCE(a.nom, ''))) AS apprenant,
                   a.matricule, n.note, n.coefficient
            FROM notes n
            JOIN apprenants a ON a.id = n.student_id
            JOIN cohortes c ON c.id = a.cohort_id
            JOIN matieres m ON m.cohort_id = a.cohort_id
                                   AND LOWER(TRIM(m.nom)) = LOWER(TRIM(n.matiere))
            WHERE m.trainer_id = ?
            ORDER BY c.nom, n.matiere, apprenant
            """;
        List<NoteRow> rows = new ArrayList<>();
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, trainerId);
            try (ResultSet r = ps.executeQuery()) {
                while (r.next()) {
                    rows.add(new NoteRow(r.getInt("id"), r.getInt("student_id"), r.getInt("cohort_id"),
                            r.getString("cohorte"), r.getString("matiere"), r.getString("apprenant"),
                            r.getString("matricule"), r.getDouble("note"), r.getDouble("coefficient")));
                }
            }
        }
        return rows;
    }

    /** Formulaire d'ajout / de modification d'une note. Renvoie true si une note a été enregistrée. */
    private boolean formulaireNote(Trainer trainer, NoteRow existing) {
        List<Matiere> matieres;
        try {
            matieres = matieresDuFormateur(trainer.id());
        } catch (Exception ex) {
            Alerts.error("Notes", ex.getMessage());
            return false;
        }
        if (matieres.isEmpty()) {
            MaterialDialog.info("Aucune matière",
                    "Aucune matière ne vous est encore attribuée. Le gestionnaire doit vous affecter "
                            + "à une matière de cohorte avant que vous puissiez saisir des notes.");
            return false;
        }

        Dialog<ButtonType> dialog = InternalFormLayout.dialog(stage);
        dialog.setTitle(existing == null ? "Ajouter une note" : "Modifier une note");
        ButtonType save = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);

        // Cohortes dans lesquelles le formateur enseigne au moins une matière.
        Map<Integer, Cohorte> cohortesParId = new java.util.LinkedHashMap<>();
        for (Matiere m : matieres) cohortesParId.putIfAbsent(m.cohortId(), new Cohorte(m.cohortId(), m.cohorte()));

        ComboBox<Cohorte> cohorteBox = new ComboBox<>(FXCollections.observableArrayList(cohortesParId.values()));
        cohorteBox.setPromptText("Choisir une cohorte");
        cohorteBox.setPrefWidth(320);
        ComboBox<Matiere> matiereBox = new ComboBox<>();
        matiereBox.setPromptText("Choisir d'abord une cohorte");
        matiereBox.setPrefWidth(320);
        // Dans le formulaire, la cohorte est déjà choisie : la matière s'affiche seule.
        matiereBox.setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
            @Override protected void updateItem(Matiere m, boolean empty) {
                super.updateItem(m, empty);
                setText(empty || m == null ? null : m.nom());
            }
        });
        matiereBox.setButtonCell(matiereBox.getCellFactory().call(null));
        ComboBox<Apprenant> apprenantBox = new ComboBox<>();
        apprenantBox.setPromptText("Choisir d'abord une cohorte");
        apprenantBox.setPrefWidth(320);
        TextField note = new TextField();
        note.setPromptText("Entre 0 et 20");
        TextField coefficient = new TextField();
        coefficient.setPromptText("Ex : 1");

        // Choisir une cohorte charge ses matières (celles du formateur) et ses apprenants.
        cohorteBox.valueProperty().addListener((obs, old, co) -> {
            matiereBox.getItems().clear();
            apprenantBox.getItems().clear();
            if (co == null) return;
            matieres.stream().filter(m -> m.cohortId() == co.id()).forEach(matiereBox.getItems()::add);
            matiereBox.setPromptText("Choisir une matière");
            apprenantBox.setPromptText("Choisir un apprenant");
            try {
                apprenantBox.getItems().setAll(apprenantsDeLaCohorte(co.id()));
            } catch (Exception ex) {
                Alerts.error("Notes", ex.getMessage());
            }
            if (apprenantBox.getItems().isEmpty()) apprenantBox.setPromptText("Aucun apprenant dans cette cohorte");
            if (matiereBox.getItems().size() == 1) matiereBox.getSelectionModel().selectFirst();
        });

        // Choisir une matière propose son coefficient.
        matiereBox.valueProperty().addListener((obs, old, m) -> {
            if (m != null && existing == null) coefficient.setText(nombre(m.coefficient()));
        });

        if (existing != null) {
            cohorteBox.setValue(cohortesParId.get(existing.cohortId()));
            matiereBox.getItems().stream()
                    .filter(m -> m.nom().trim().equalsIgnoreCase(existing.matiere().trim()))
                    .findFirst().ifPresent(matiereBox::setValue);
            apprenantBox.getItems().stream().filter(a -> a.id() == existing.studentId())
                    .findFirst().ifPresent(apprenantBox::setValue);
            note.setText(nombre(existing.note()));
            coefficient.setText(nombre(existing.coefficient()));
            // Une note modifiée garde sa cohorte, son apprenant et sa matière.
            cohorteBox.setDisable(true);
            matiereBox.setDisable(true);
            apprenantBox.setDisable(true);
        } else if (cohortesParId.size() == 1) {
            cohorteBox.getSelectionModel().selectFirst();
        }

        GridPane grid = InternalFormLayout.grid();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(15));
        grid.addRow(0, new Label("Cohorte *"), cohorteBox);
        grid.addRow(1, new Label("Matière *"), matiereBox);
        grid.addRow(2, new Label("Apprenant *"), apprenantBox);
        grid.addRow(3, new Label("Note /20 *"), note);
        grid.addRow(4, new Label("Coefficient *"), coefficient);
        dialog.getDialogPane().setContent(grid);

        // La fenêtre reste ouverte tant que la saisie n'est pas valide.
        dialog.getDialogPane().lookupButton(save).addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
            try {
                if (cohorteBox.getValue() == null || matiereBox.getValue() == null || apprenantBox.getValue() == null) {
                    throw new IllegalArgumentException("Choisissez une cohorte, une matière et un apprenant.");
                }
                double n = lireNombre(note.getText(), "la note");
                double coef = lireNombre(coefficient.getText(), "le coefficient");
                if (n < 0 || n > 20) throw new IllegalArgumentException("La note doit être comprise entre 0 et 20.");
                if (coef <= 0) throw new IllegalArgumentException("Le coefficient doit être supérieur à 0.");
                gradeDAO.save(new Grade(existing == null ? 0 : existing.id(),
                        apprenantBox.getValue().id(), matiereBox.getValue().nom(), n, coef));
            } catch (Exception ex) {
                Alerts.error("Validation", ex.getMessage());
                ev.consume();
            }
        });

        return dialog.showAndWait().orElse(ButtonType.CANCEL) == save;
    }

    private List<Matiere> matieresDuFormateur(int trainerId) throws Exception {
        String sql = """
            SELECT m.id, m.nom, m.cohort_id, c.nom AS cohorte, m.coefficient
            FROM matieres m
            JOIN cohortes c ON c.id = m.cohort_id
            WHERE m.trainer_id = ?
            ORDER BY c.nom, m.nom
            """;
        List<Matiere> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, trainerId);
            try (ResultSet r = ps.executeQuery()) {
                while (r.next()) {
                    list.add(new Matiere(r.getInt("id"), r.getString("nom"), r.getInt("cohort_id"),
                            r.getString("cohorte"), r.getDouble("coefficient")));
                }
            }
        }
        return list;
    }

    private List<Apprenant> apprenantsDeLaCohorte(int cohortId) throws Exception {
        String sql = """
            SELECT id, matricule, TRIM(CONCAT(COALESCE(prenom, ''), ' ', COALESCE(nom, ''))) AS nom
            FROM apprenants
            WHERE cohort_id = ?
            ORDER BY nom, prenom
            """;
        List<Apprenant> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, cohortId);
            try (ResultSet r = ps.executeQuery()) {
                while (r.next()) list.add(new Apprenant(r.getInt("id"), r.getString("matricule"), r.getString("nom")));
            }
        }
        return list;
    }

    // =================================================================
    // PRÉSENCES
    // =================================================================

    public Parent presences() {
        VBox page = FormateurLayout.page("Présences",
                "Faites l'appel des apprenants à vos séances et consultez vos propres présences.");
        Trainer trainer = trainer(page);
        if (trainer == null) return FormateurLayout.view(stage, user, page);

        page.getChildren().add(appel(trainer));
        page.getChildren().add(justificatifs(trainer));
        page.getChildren().add(mesPresences(trainer));
        return FormateurLayout.view(stage, user, page);
    }

    /**
     * Appel des apprenants : le formateur choisit une de ses cohortes, puis la séance
     * (choisie automatiquement quand c'est possible), et marque chaque apprenant
     * « Présent » ou « Absent ».
     */
    private VBox appel(Trainer trainer) {
        Label titre = FormateurLayout.label("Faire l'appel", "trainer-section-title");
        List<Seance> seances;
        try {
            seances = seancesDuFormateur(trainer.id());
        } catch (Exception ex) {
            return FormateurLayout.panel(titre, FormateurLayout.empty("Impossible de charger vos séances : " + ex.getMessage()));
        }
        if (seances.isEmpty()) {
            return FormateurLayout.panel(titre, FormateurLayout.empty("Aucune séance ne vous est encore attribuée."));
        }

        // 1. Cohortes du formateur (celles où il a des séances).
        Map<Integer, Cohorte> cohortes = new java.util.LinkedHashMap<>();
        for (Seance s : seances) cohortes.putIfAbsent(s.cohortId(), new Cohorte(s.cohortId(), s.cohorte()));

        ComboBox<Cohorte> cohorteBox = new ComboBox<>(FXCollections.observableArrayList(cohortes.values()));
        cohorteBox.setPromptText("Choisir une cohorte");
        cohorteBox.setMaxWidth(Double.MAX_VALUE);

        // 2. Séance de cette cohorte (date et horaire du cours).
        ComboBox<Seance> seanceBox = new ComboBox<>();
        seanceBox.setPromptText("Choisir d'abord une cohorte");
        seanceBox.setMaxWidth(Double.MAX_VALUE);

        GridPane choix = new GridPane();
        choix.setHgap(12);
        choix.setVgap(10);
        choix.addRow(0, FormateurLayout.label("Cohorte", "internal-form-label"), cohorteBox);
        choix.addRow(1, FormateurLayout.label("Séance", "internal-form-label"), seanceBox);
        javafx.scene.layout.ColumnConstraints c1 = new javafx.scene.layout.ColumnConstraints(90);
        javafx.scene.layout.ColumnConstraints c2 = new javafx.scene.layout.ColumnConstraints();
        c2.setHgrow(Priority.ALWAYS);
        choix.getColumnConstraints().addAll(c1, c2);

        // 3. Liste des apprenants avec Présent / Absent.
        VBox liste = new VBox(8);
        List<javafx.scene.control.ToggleGroup> statuts = new ArrayList<>();
        List<Apprenant> apprenants = new ArrayList<>();
        Label info = FormateurLayout.label("Choisissez une cohorte pour afficher la liste de ses apprenants.", "trainer-caption");

        Button toutPresent = ActionButtons.neutral(new Button("Tous présents"));
        Button enregistrer = ActionButtons.primary(new Button("Enregistrer l'appel"));
        toutPresent.setDisable(true);
        enregistrer.setDisable(true);

        cohorteBox.valueProperty().addListener((obs, old, co) -> {
            seanceBox.getItems().clear();
            if (co == null) return;
            seances.stream().filter(s -> s.cohortId() == co.id()).forEach(seanceBox.getItems()::add);
            seanceBox.setPromptText("Choisir une séance");
            // Séance du jour si elle existe, sinon la plus récente déjà passée, sinon la première.
            LocalDate today = LocalDate.now();
            Seance auto = seanceBox.getItems().stream().filter(s -> s.date().equals(today)).findFirst()
                    .orElse(seanceBox.getItems().stream().filter(s -> !s.date().isAfter(today)).findFirst()
                            .orElse(seanceBox.getItems().isEmpty() ? null : seanceBox.getItems().get(0)));
            seanceBox.setValue(auto);
        });

        seanceBox.valueProperty().addListener((obs, old, s) -> {
            liste.getChildren().clear();
            statuts.clear();
            apprenants.clear();
            toutPresent.setDisable(true);
            enregistrer.setDisable(true);
            if (s == null) {
                info.setText(cohorteBox.getValue() == null
                        ? "Choisissez une cohorte pour afficher la liste de ses apprenants."
                        : "Choisissez la séance pour laquelle vous faites l'appel.");
                return;
            }
            try {
                // Le formateur doit d'abord être lui-même enregistré présent ce jour-là par l'administration.
                String blocage = presenceFormateurManquante(trainer, s);
                if (blocage != null) {
                    info.setText(blocage);
                    info.setStyle("-fx-font-size:13px;-fx-font-weight:bold;-fx-text-fill:#c62828;");
                    return;
                }
                info.setStyle("");
                apprenants.addAll(apprenantsDeLaCohorte(s.cohortId()));
                Map<Integer, Boolean> deja = attendanceDAO.findBySession(s.id());
                if (apprenants.isEmpty()) {
                    info.setText("Aucun apprenant dans cette cohorte.");
                    return;
                }
                info.setText(deja.isEmpty()
                        ? apprenants.size() + " apprenant(s) : marquez chacun présent ou absent, puis enregistrez."
                        : "Appel déjà enregistré pour cette séance : vous pouvez le corriger.");
                for (Apprenant a : apprenants) {
                    javafx.scene.control.ToggleGroup groupe = new javafx.scene.control.ToggleGroup();
                    javafx.scene.control.ToggleButton present = pastille("Présent", "#1e7e34", "#e3f4e8", groupe);
                    javafx.scene.control.ToggleButton absent = pastille("Absent", "#c62828", "#fde8e8", groupe);
                    // Reprend l'appel déjà fait ; sinon, présent par défaut.
                    (deja.getOrDefault(a.id(), true) ? present : absent).setSelected(true);
                    // Un statut doit toujours rester choisi.
                    groupe.selectedToggleProperty().addListener((o, avant, apres) -> {
                        if (apres == null) avant.setSelected(true);
                    });

                    Label nom = new Label(a.toString());
                    nom.setStyle("-fx-font-size:14px;-fx-text-fill:#211b34;");
                    javafx.scene.layout.Region espace = new javafx.scene.layout.Region();
                    HBox.setHgrow(espace, Priority.ALWAYS);
                    HBox ligne = new HBox(10, nom, espace, present, absent);
                    ligne.setAlignment(Pos.CENTER_LEFT);
                    ligne.setPadding(new Insets(8, 12, 8, 12));
                    ligne.setStyle("-fx-background-color:#faf8ff;-fx-background-radius:12;"
                            + "-fx-border-color:#ece6f8;-fx-border-radius:12;");
                    statuts.add(groupe);
                    liste.getChildren().add(ligne);
                }
                toutPresent.setDisable(false);
                enregistrer.setDisable(false);
            } catch (Exception ex) {
                Alerts.error("Présences", ex.getMessage());
            }
        });

        toutPresent.setOnAction(e -> statuts.forEach(g -> g.getToggles().get(0).setSelected(true)));

        enregistrer.setOnAction(e -> {
            Seance s = seanceBox.getValue();
            if (s == null) return;
            // Nouvelle vérification au moment d'enregistrer (la présence a pu être modifiée entre-temps).
            try {
                String blocage = presenceFormateurManquante(trainer, s);
                if (blocage != null) {
                    MaterialDialog.warning("Appel impossible", blocage);
                    return;
                }
            } catch (Exception ex) {
                Alerts.error("Présences", ex.getMessage());
                return;
            }
            List<Attendance> rows = new ArrayList<>();
            int presents = 0;
            for (int i = 0; i < apprenants.size(); i++) {
                boolean present = statuts.get(i).getToggles().get(0).isSelected();
                if (present) presents++;
                rows.add(new Attendance(apprenants.get(i).id(), s.id(), present));
            }
            try {
                attendanceDAO.saveAll(s.id(), rows);
                info.setText("Appel déjà enregistré pour cette séance : vous pouvez le corriger.");
                MaterialDialog.success("Appel enregistré",
                        presents + " présent(s) et " + (rows.size() - presents) + " absent(s) — "
                                + cohorteBox.getValue() + ", séance du "
                                + s.date().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + ".");
            } catch (Exception ex) {
                Alerts.error("Présences", ex.getMessage());
            }
        });

        if (cohortes.size() == 1) cohorteBox.getSelectionModel().selectFirst();

        HBox actions = new HBox(10, toutPresent, enregistrer);
        actions.setAlignment(Pos.CENTER_LEFT);
        return FormateurLayout.panel(titre, choix, info, liste, actions);
    }

    /**
     * Le formateur ne peut faire l'appel d'une séance que s'il a lui-même été enregistré
     * PRÉSENT ce jour-là par l'administration. Renvoie le motif du blocage, ou null si l'appel est permis.
     */
    private String presenceFormateurManquante(Trainer trainer, Seance s) throws Exception {
        String jour = s.date().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        Boolean present = new com.edumanage.dao.TrainerAttendanceDAO().presenceDuJour(trainer.id(), s.date());
        if (present == null) {
            return "Votre présence du " + jour + " n'a pas encore été enregistrée par l'administration : "
                    + "vous pourrez faire l'appel de cette séance une fois marqué présent.";
        }
        if (!present) {
            return "Vous êtes enregistré absent le " + jour + " : vous ne pouvez pas faire l'appel de cette séance.";
        }
        return null;
    }

    /** Bouton « pilule » Présent / Absent : coloré quand il est choisi. */
    private static javafx.scene.control.ToggleButton pastille(String texte, String couleur, String fond,
                                                              javafx.scene.control.ToggleGroup groupe) {
        javafx.scene.control.ToggleButton bouton = new javafx.scene.control.ToggleButton(texte);
        bouton.setToggleGroup(groupe);
        String base = "-fx-font-size:12px;-fx-font-weight:bold;-fx-padding:6 16;"
                + "-fx-background-radius:16;-fx-border-radius:16;-fx-cursor:hand;";
        Runnable style = () -> bouton.setStyle(bouton.isSelected()
                ? base + "-fx-background-color:" + fond + ";-fx-text-fill:" + couleur + ";-fx-border-color:" + couleur + ";"
                : base + "-fx-background-color:white;-fx-text-fill:#8a8399;-fx-border-color:#ddd7e9;");
        bouton.selectedProperty().addListener((o, a, b) -> style.run());
        style.run();
        return bouton;
    }

    private List<Seance> seancesDuFormateur(int trainerId) throws Exception {
        String sql = """
            SELECT s.id, s.cohort_id, c.nom AS cohorte, s.date_session,
                   s.heure_debut, s.heure_fin,
                   COALESCE(NULLIF(m.nom, ''), NULLIF(s.sujet, ''), 'Cours') AS matiere
            FROM seances s
            JOIN cohortes c ON c.id = s.cohort_id
            LEFT JOIN matieres m ON m.id = s.matiere_id
            WHERE s.formateur_id = ?
            ORDER BY s.date_session DESC, s.heure_debut
            """;
        List<Seance> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, trainerId);
            try (ResultSet r = ps.executeQuery()) {
                while (r.next()) {
                    list.add(new Seance(r.getInt("id"), r.getInt("cohort_id"), r.getString("cohorte"),
                            r.getString("matiere"), r.getDate("date_session").toLocalDate(),
                            heure(r.getTime("heure_debut")), heure(r.getTime("heure_fin"))));
                }
            }
        }
        return list;
    }

    /** Justifications envoyées par les apprenants absents à ses séances : accepter ou refuser. */
    private VBox justificatifs(Trainer trainer) {
        Label titre = FormateurLayout.label("Justificatifs d'absence", "trainer-section-title");
        com.edumanage.dao.JustificatifDAO justificatifDAO = new com.edumanage.dao.JustificatifDAO();
        javafx.scene.control.ListView<com.edumanage.dao.JustificatifDAO.Absence> liste =
                new javafx.scene.control.ListView<>();
        liste.setPlaceholder(new Label("Aucune justification d'absence n'a été envoyée."));
        liste.setPrefHeight(260);
        Label compteur = FormateurLayout.label("", "trainer-caption");

        Runnable charger = () -> {
            try {
                var items = justificatifDAO.justifieesForTrainer(trainer.id());
                liste.setItems(FXCollections.observableArrayList(items));
                long enAttente = items.stream().filter(a -> "EN_ATTENTE".equals(a.statut())).count();
                compteur.setText(enAttente == 0 ? "Aucune justification à traiter."
                        : enAttente + " justification(s) en attente de votre décision.");
            } catch (Exception ex) {
                Alerts.error("Justificatifs", ex.getMessage());
            }
        };

        DateTimeFormatter jour = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        liste.setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
            @Override protected void updateItem(com.edumanage.dao.JustificatifDAO.Absence a, boolean empty) {
                super.updateItem(a, empty);
                if (empty || a == null) { setGraphic(null); return; }
                Label qui = new Label(a.apprenant() + (a.matricule() == null ? "" : " (" + a.matricule() + ")"));
                qui.setStyle("-fx-font-size:14px;-fx-font-weight:bold;-fx-text-fill:#211b34;");
                Label cours = new Label(a.matiere() + " • " + a.cohorte() + " • " + a.date().format(jour)
                        + ", " + a.debut() + " – " + a.fin());
                cours.setStyle("-fx-font-size:12px;-fx-text-fill:#5d566d;");
                Label motif = new Label("Motif : " + a.motif());
                motif.setWrapText(true);
                motif.setStyle("-fx-font-size:12px;-fx-text-fill:#211b34;");
                VBox texts = new VBox(3, qui, cours, motif);
                texts.setMinWidth(0);
                HBox.setHgrow(texts, Priority.ALWAYS);

                HBox actions = new HBox(8, StudentAbsencesView.badge(a));
                actions.setAlignment(Pos.CENTER_RIGHT);
                if (a.chemin() != null) {
                    Button piece = ActionButtons.neutral(new Button("Pièce jointe"));
                    piece.setOnAction(e -> ouvrirPieceJointe(a));
                    actions.getChildren().add(piece);
                }
                if (!"ACCEPTEE".equals(a.statut())) {
                    Button accepter = ActionButtons.primary(new Button("Accepter"));
                    accepter.setOnAction(e -> decider(justificatifDAO, trainer, a, true, charger));
                    actions.getChildren().add(accepter);
                }
                if (!"REFUSEE".equals(a.statut())) {
                    Button refuser = ActionButtons.danger(new Button("Refuser"));
                    refuser.setOnAction(e -> decider(justificatifDAO, trainer, a, false, charger));
                    actions.getChildren().add(refuser);
                }
                HBox row = new HBox(12, texts, actions);
                row.setAlignment(Pos.CENTER_LEFT);
                row.setPadding(new Insets(6, 2, 6, 2));
                setGraphic(row);
            }
        });

        charger.run();
        return FormateurLayout.panel(titre, compteur, liste);
    }

    private void decider(com.edumanage.dao.JustificatifDAO dao, Trainer trainer,
                         com.edumanage.dao.JustificatifDAO.Absence a, boolean accepter, Runnable apres) {
        boolean ok = accepter
                ? MaterialDialog.builder(MaterialDialog.Kind.CONFIRM, "Accepter la justification")
                        .message("Accepter la justification de " + a.apprenant() + " pour le cours du "
                                + a.date().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + " ?")
                        .ok("Accepter").cancel("Annuler").show()
                : MaterialDialog.confirmDanger("Refuser la justification",
                        "Refuser la justification de " + a.apprenant() + " ? L'apprenant pourra en envoyer une nouvelle.",
                        "Refuser");
        if (!ok) return;
        try {
            dao.decider(a.presenceId(), trainer.id(), user.id(), accepter);
            apres.run();
        } catch (Exception ex) {
            Alerts.error("Justificatifs", ex.getMessage());
        }
    }

    /** Enregistre une copie de la pièce jointe d'une justification. */
    private void ouvrirPieceJointe(com.edumanage.dao.JustificatifDAO.Absence a) {
        try {
            java.nio.file.Path source = com.edumanage.dao.JustificatifDAO.dossier().resolve(a.chemin());
            if (!java.nio.file.Files.exists(source)) {
                MaterialDialog.error("Pièce jointe introuvable", "Le fichier envoyé par l'apprenant n'est plus disponible.");
                return;
            }
            javafx.stage.FileChooser chooser = new javafx.stage.FileChooser();
            chooser.setTitle("Enregistrer la pièce jointe");
            chooser.setInitialFileName(a.nomFichier());
            java.io.File file = chooser.showSaveDialog(stage);
            if (file == null) return;
            java.nio.file.Files.copy(source, file.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            MaterialDialog.success("Pièce jointe enregistrée", file.getAbsolutePath());
        } catch (Exception ex) {
            Alerts.error("Pièce jointe", ex.getMessage());
        }
    }

    /** Présences du formateur enregistrées par l'administration (consultation). */
    private VBox mesPresences(Trainer trainer) {
        Label titre = FormateurLayout.label("Mes présences", "trainer-section-title");
        List<String[]> rows = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT date_presence, present FROM presences WHERE trainer_id = ? ORDER BY date_presence DESC")) {
            ps.setInt(1, trainer.id());
            try (ResultSet r = ps.executeQuery()) {
                while (r.next()) {
                    java.sql.Date date = r.getDate("date_presence");
                    rows.add(new String[]{date == null ? "-" : date.toLocalDate().format(DATE),
                            r.getBoolean("present") ? "Présent" : "Absent"});
                }
            }
        } catch (Exception ex) {
            return FormateurLayout.panel(titre, FormateurLayout.empty("Impossible de charger les présences : " + ex.getMessage()));
        }
        if (rows.isEmpty()) {
            return FormateurLayout.panel(titre, FormateurLayout.empty("Aucune présence n'est encore enregistrée."));
        }
        TableView<String[]> table = new TableView<>(FXCollections.observableArrayList(rows));
        String[] headers = {"Date", "Statut"};
        for (int i = 0; i < headers.length; i++) {
            final int col = i;
            TableColumn<String[], String> column = new TableColumn<>(headers[i]);
            column.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue()[col]));
            table.getColumns().add(column);
        }
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPrefHeight(Math.min(320, 48 + rows.size() * 38));
        VBox.setVgrow(table, Priority.ALWAYS);
        return FormateurLayout.panel(titre, table);
    }

    // =================================================================
    // OUTILS
    // =================================================================

    private Trainer trainer(VBox page) {
        try {
            Trainer trainer = new TrainerDAO().findByEmail(user.username());
            if (trainer == null) {
                page.getChildren().add(FormateurLayout.empty("Aucune fiche formateur associée à ce compte."));
            }
            return trainer;
        } catch (Exception ex) {
            page.getChildren().add(FormateurLayout.empty("Profil formateur indisponible : " + ex.getMessage()));
            return null;
        }
    }

    private static <T> TableColumn<T, String> col(String title, java.util.function.Function<T, String> getter) {
        TableColumn<T, String> c = new TableColumn<>(title);
        c.setCellValueFactory(x -> new SimpleStringProperty(getter.apply(x.getValue())));
        return c;
    }

    private static double lireNombre(String value, String champ) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Veuillez renseigner " + champ + ".");
        try {
            return Double.parseDouble(value.trim().replace(",", "."));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Valeur invalide pour " + champ + ".");
        }
    }

    private static String nombre(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value).replace(".", ",");
    }

    private static String heure(java.sql.Time time) {
        return time == null ? "--:--" : time.toLocalTime().toString().substring(0, 5);
    }

    private static String texte(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
