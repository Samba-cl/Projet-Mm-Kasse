package com.edumanage.ui;

import com.edumanage.dao.SupportCoursDAO;
import com.edumanage.dao.SupportCoursDAO.SupportCours;
import com.edumanage.dao.TrainerDAO;
import com.edumanage.model.Trainer;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Espace formateur : dépôt d'un support de cours pour chacune de ses séances. */
public class FormateurCoursView {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Stage stage;
    private final User user;
    private final SupportCoursDAO dao = new SupportCoursDAO();

    private record Cohorte(int id, String nom) {
        @Override public String toString() { return nom; }
    }

    public FormateurCoursView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        VBox page = FormateurLayout.page("Dépôt de cours",
                "Joignez un support (PDF, présentation, document…) à chacune de vos séances : "
                        + "les apprenants de la cohorte pourront le télécharger.");
        Trainer trainer;
        try {
            trainer = new TrainerDAO().findByEmail(user.username());
        } catch (Exception ex) {
            page.getChildren().add(FormateurLayout.empty("Profil formateur indisponible : " + ex.getMessage()));
            return FormateurLayout.view(stage, user, page);
        }
        if (trainer == null) {
            page.getChildren().add(FormateurLayout.empty("Aucune fiche formateur associée à ce compte."));
            return FormateurLayout.view(stage, user, page);
        }

        // Supports déjà déposés
        TableView<SupportCours> table = new TableView<>();
        table.getColumns().add(col("Titre", SupportCours::titre));
        table.getColumns().add(col("Séance", SupportCours::seance));
        table.getColumns().add(col("Cohorte", SupportCours::cohorte));
        table.getColumns().add(col("Fichier", SupportCours::nomFichier));
        table.getColumns().add(col("Taille", s -> taille(s.taille())));
        table.getColumns().add(col("Déposé le", s -> s.dateDepot() == null ? "-" : s.dateDepot().format(DATE)));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(new Label("Aucun support de cours n'est encore déposé."));
        table.setPrefHeight(300);

        // Le formulaire a besoin de pouvoir recharger la liste des séances après un dépôt.
        VBox formulaire = new VBox();
        Runnable[] charger = new Runnable[1];
        charger[0] = () -> {
            try {
                table.setItems(FXCollections.observableArrayList(dao.forTrainer(trainer.id())));
                formulaire.getChildren().setAll(formulaire(trainer, charger[0]));
            } catch (Exception ex) {
                Alerts.error("Dépôt de cours", ex.getMessage());
            }
        };

        Button supprimer = ActionButtons.danger(new Button("✕  Supprimer"));
        supprimer.setOnAction(e -> {
            SupportCours selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) { Alerts.info("Dépôt de cours", "Sélectionnez un support à supprimer."); return; }
            if (!MaterialDialog.confirmDanger("Supprimer le support",
                    "Supprimer « " + selected.titre() + " » ? Les apprenants ne pourront plus le télécharger.",
                    "Supprimer")) return;
            try {
                dao.supprimer(selected, trainer.id());
                charger[0].run();
            } catch (Exception ex) {
                Alerts.error("Dépôt de cours", ex.getMessage());
            }
        });

        page.getChildren().add(formulaire);
        page.getChildren().add(FormateurLayout.panel(
                FormateurLayout.label("Mes supports déposés", "trainer-section-title"), supprimer, table));
        charger[0].run();
        return FormateurLayout.view(stage, user, page);
    }

    /** Formulaire de dépôt : cohorte, séance, titre, description et fichier. */
    private VBox formulaire(Trainer trainer, Runnable apresDepot) {
        Label titreSection = FormateurLayout.label("Déposer un support", "trainer-section-title");
        List<SupportCours> seances;
        try {
            seances = dao.seancesForTrainer(trainer.id());
        } catch (Exception ex) {
            return FormateurLayout.panel(titreSection, FormateurLayout.empty("Impossible de charger vos séances : " + ex.getMessage()));
        }
        if (seances.isEmpty()) {
            return FormateurLayout.panel(titreSection,
                    FormateurLayout.empty("Aucune séance ne vous est encore attribuée : vous ne pouvez pas encore déposer de cours."));
        }

        Map<Integer, Cohorte> cohortes = new LinkedHashMap<>();
        for (SupportCours s : seances) cohortes.putIfAbsent(s.cohortId(), new Cohorte(s.cohortId(), s.cohorte()));

        ComboBox<Cohorte> cohorteBox = new ComboBox<>(FXCollections.observableArrayList(cohortes.values()));
        cohorteBox.setPromptText("Choisir une cohorte");
        cohorteBox.setMaxWidth(Double.MAX_VALUE);
        ComboBox<SupportCours> seanceBox = new ComboBox<>();
        seanceBox.setPromptText("Choisir d'abord une cohorte");
        seanceBox.setMaxWidth(Double.MAX_VALUE);
        // Affiche la séance, et signale celles qui ont déjà un support.
        seanceBox.setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
            @Override protected void updateItem(SupportCours s, boolean empty) {
                super.updateItem(s, empty);
                setText(empty || s == null ? null : s.seance() + (s.depose() ? "  (support déjà déposé)" : ""));
            }
        });
        seanceBox.setButtonCell(seanceBox.getCellFactory().call(null));
        cohorteBox.valueProperty().addListener((obs, old, co) -> {
            seanceBox.getItems().clear();
            if (co == null) return;
            seances.stream().filter(s -> s.cohortId() == co.id()).forEach(seanceBox.getItems()::add);
            seanceBox.setPromptText("Choisir une séance");
            if (seanceBox.getItems().size() == 1) seanceBox.getSelectionModel().selectFirst();
        });

        TextField titre = new TextField();
        titre.setPromptText("Ex : Chapitre 1 – Introduction au SQL");
        TextArea description = new TextArea();
        description.setPromptText("Description (facultatif)");
        description.setPrefRowCount(2);
        description.setWrapText(true);

        File[] fichier = {null};
        Label nomFichier = FormateurLayout.label("Aucun fichier choisi", "trainer-caption");
        Button choisir = ActionButtons.neutral(new Button("Choisir un fichier…"));
        choisir.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Choisir le support de cours");
            chooser.getExtensionFilters().addAll(
                    new FileChooser.ExtensionFilter("Documents de cours",
                            "*.pdf", "*.doc", "*.docx", "*.ppt", "*.pptx", "*.xls", "*.xlsx", "*.txt", "*.zip",
                            "*.png", "*.jpg", "*.jpeg", "*.mp4"),
                    new FileChooser.ExtensionFilter("Tous les fichiers", "*.*"));
            File f = chooser.showOpenDialog(stage);
            if (f == null) return;
            if (f.length() > SupportCoursDAO.TAILLE_MAX) {
                MaterialDialog.warning("Fichier trop volumineux", "La taille maximale d'un support est de 50 Mo.");
                return;
            }
            fichier[0] = f;
            nomFichier.setText(f.getName() + " (" + taille(f.length()) + ")");
            if (titre.getText().isBlank()) titre.setText(f.getName().replaceFirst("\\.[^.]+$", ""));
        });
        HBox ligneFichier = new HBox(10, choisir, nomFichier);
        ligneFichier.setAlignment(Pos.CENTER_LEFT);

        Button deposer = ActionButtons.primary(new Button("Déposer le cours"));
        deposer.setOnAction(e -> {
            SupportCours seance = seanceBox.getValue();
            if (cohorteBox.getValue() == null || seance == null) {
                Alerts.error("Validation", "Choisissez la cohorte et la séance.");
                return;
            }
            if (titre.getText().isBlank()) { Alerts.error("Validation", "Donnez un titre au support."); return; }
            if (fichier[0] == null) { Alerts.error("Validation", "Choisissez le fichier à déposer."); return; }
            if (seance.depose() && !MaterialDialog.builder(MaterialDialog.Kind.WARNING, "Remplacer le support ?")
                    .message("La séance du " + seance.seance() + " a déjà le support « " + seance.titre()
                            + " ». Le nouveau fichier le remplacera.")
                    .ok("Remplacer").cancel("Annuler").show()) {
                return;
            }
            try {
                dao.deposer(seance.id(), trainer.id(), titre.getText().trim(), description.getText(), fichier[0].toPath());
                MaterialDialog.success("Cours déposé",
                        "« " + titre.getText().trim() + " » est maintenant disponible pour les apprenants de "
                                + cohorteBox.getValue() + ".");
                apresDepot.run();
            } catch (Exception ex) {
                Alerts.error("Dépôt de cours", ex.getMessage());
            }
        });

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        ColumnConstraints c1 = new ColumnConstraints(110);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c1, c2);
        grid.addRow(0, FormateurLayout.label("Cohorte *", "internal-form-label"), cohorteBox);
        grid.addRow(1, FormateurLayout.label("Séance *", "internal-form-label"), seanceBox);
        grid.addRow(2, FormateurLayout.label("Titre *", "internal-form-label"), titre);
        grid.addRow(3, FormateurLayout.label("Description", "internal-form-label"), description);
        grid.addRow(4, FormateurLayout.label("Fichier *", "internal-form-label"), ligneFichier);

        if (cohortes.size() == 1) cohorteBox.getSelectionModel().selectFirst();
        return FormateurLayout.panel(titreSection, grid, deposer);
    }

    static String taille(long octets) {
        if (octets < 1024) return octets + " o";
        if (octets < 1024 * 1024) return String.format("%.0f Ko", octets / 1024.0);
        return String.format("%.1f Mo", octets / (1024.0 * 1024));
    }

    private static <T> TableColumn<T, String> col(String title, java.util.function.Function<T, String> getter) {
        TableColumn<T, String> c = new TableColumn<>(title);
        c.setCellValueFactory(x -> new SimpleStringProperty(getter.apply(x.getValue())));
        return c;
    }
}
