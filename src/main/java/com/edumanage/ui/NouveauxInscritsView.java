package com.edumanage.ui;

import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.edumanage.dao.CandidatureDAO;
import com.edumanage.dao.CohortDAO;
import com.edumanage.model.Cohort;
import com.edumanage.model.User;
import com.edumanage.service.EmailService;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Espace administrateur : candidats payés et transmis par le comptable (statut TRANSMISE).
 * L'administrateur leur attribue une cohorte et un matricule, crée leur compte APPRENANT
 * et leur envoie leurs identifiants par e-mail.
 */
public class NouveauxInscritsView {

    private final Stage stage;
    private final User user;

    private final CandidatureDAO candidatureDAO = new CandidatureDAO();
    private final CohortDAO cohortDAO = new CohortDAO();

    private final ObservableList<CandidatureDAO.Candidature> inscrits =
            FXCollections.observableArrayList();
    private final TableView<CandidatureDAO.Candidature> table = new TableView<>();
    private final Label compteur = new Label();

    private final NumberFormat formatMontant = NumberFormat.getIntegerInstance(Locale.FRANCE);

    public NouveauxInscritsView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color:#f5f7fb;");

        Label titre = new Label("Inscriptions à finaliser");
        titre.setStyle("-fx-font-size:25px;-fx-font-weight:bold;-fx-text-fill:#172033;");

        Label sousTitre = new Label(
                "Candidats ayant payé leur inscription, transmis par le comptable. "
                        + "Créez leur compte : ils recevront leurs identifiants par e-mail.");
        sousTitre.setWrapText(true);
        sousTitre.setStyle("-fx-text-fill:#64748b;");

        Button retour = new Button("← Retour au tableau de bord");
        retour.setOnAction(e -> DashboardNavigation.showHome(stage, user));


        compteur.setStyle("-fx-text-fill:#475569;");

        HBox actions = new HBox(10, retour, compteur);
        actions.setPadding(new Insets(10, 0, 0, 0));

        VBox entete = new VBox(8, titre, sousTitre, actions);
        entete.setPadding(new Insets(22, 25, 15, 25));
        root.setTop(entete);

        configurerTable();
        table.setItems(inscrits);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("Aucune inscription à finaliser."));

        VBox centre = new VBox(table);
        centre.setPadding(new Insets(0, 25, 10, 25));
        VBox.setVgrow(table, Priority.ALWAYS);
        root.setCenter(centre);

        Button creer = new Button("👤 Créer le compte et envoyer les identifiants");
        creer.setStyle("-fx-background-color:#16a34a;-fx-text-fill:white;"
                + "-fx-font-weight:bold;-fx-padding:10 16 10 16;");
        creer.setOnAction(e -> {
            CandidatureDAO.Candidature selection = table.getSelectionModel().getSelectedItem();
            if (selection == null) {
                info("Sélection requise", "Sélectionnez d'abord un candidat dans la liste.");
                return;
            }
            creerCompte(selection);
        });

        HBox pied = new HBox(12, creer);
        pied.setPadding(new Insets(15, 25, 20, 25));
        root.setBottom(pied);

        charger();
        return root;
    }

    private void configurerTable() {
        TableColumn<CandidatureDAO.Candidature, String> colNom = new TableColumn<>("Candidat");
        colNom.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().prenom + " " + c.getValue().nom));

        TableColumn<CandidatureDAO.Candidature, String> colEmail = new TableColumn<>("E-mail");
        colEmail.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().email));

        TableColumn<CandidatureDAO.Candidature, String> colTel = new TableColumn<>("Téléphone");
        colTel.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().telephone));

        TableColumn<CandidatureDAO.Candidature, String> colFormation = new TableColumn<>("Formation");
        colFormation.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().formation));

        TableColumn<CandidatureDAO.Candidature, String> colMontant = new TableColumn<>("Montant payé");
        colMontant.setCellValueFactory(c ->
                new SimpleStringProperty(formatMontant.format(Math.round(c.getValue().montant)) + " FCFA"));

        table.getColumns().setAll(colNom, colEmail, colTel, colFormation, colMontant);
    }

    private void charger() {
        try {
            inscrits.clear();
            for (CandidatureDAO.Candidature c : candidatureDAO.rechercher("")) {
                if ("TRANSMISE".equals(c.statut)) inscrits.add(c);
            }
            compteur.setText(inscrits.size() + " inscription(s) à finaliser");
        } catch (SQLException ex) {
            erreur("Chargement", ex.getMessage());
        }
    }

    private void creerCompte(CandidatureDAO.Candidature c) {
        List<Cohort> cohortes = new ArrayList<>();
        String matriculePropose;
        try {
            for (Cohort co : cohortDAO.search("")) {
                if (co.formationId() == c.formationId) cohortes.add(co);
            }
            matriculePropose = candidatureDAO.proposerMatricule();
        } catch (SQLException ex) {
            erreur("Création du compte", ex.getMessage());
            return;
        }

        if (cohortes.isEmpty()) {
            erreur("Aucune cohorte",
                    "Aucune cohorte n'existe pour la formation « " + c.formation + " ».\n"
                            + "Créez d'abord une cohorte pour cette formation, puis revenez ici.");
            return;
        }

        Dialog<ButtonType> dialog = InternalFormLayout.dialog(stage);
        dialog.setTitle("Créer le compte");
        dialog.setHeaderText("Inscription de " + c.prenom + " " + c.nom + " — " + c.formation);

        ButtonType valider = new ButtonType("Créer et envoyer", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(valider, ButtonType.CANCEL);

        ComboBox<Cohort> cohorte = new ComboBox<>(FXCollections.observableArrayList(cohortes));
        cohorte.setValue(cohortes.get(0));
        cohorte.setPrefWidth(280);

        TextField matricule = new TextField(matriculePropose);

        GridPane grille = InternalFormLayout.grid();
        grille.setHgap(12);
        grille.setVgap(12);
        grille.setPadding(new Insets(15));
        grille.addRow(0, new Label("Identifiant (e-mail) :"), new Label(c.email));
        grille.addRow(1, new Label("Cohorte :"), cohorte);
        grille.addRow(2, new Label("Matricule :"), matricule);
        grille.add(new Label("Mot de passe par défaut : apprenant2026 (envoyé par e-mail avec l'identifiant)."), 0, 3, 2, 1);
        dialog.getDialogPane().setContent(grille);

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) != valider) {
            return;
        }

        if (cohorte.getValue() == null || matricule.getText().isBlank()) {
            erreur("Création du compte", "Choisissez une cohorte et saisissez un matricule.");
            return;
        }

        String motDePasse;
        String mat = matricule.getText().trim();
        try {
            motDePasse = candidatureDAO.creerCompte(c.id, mat, cohorte.getValue().id());
        } catch (SQLException | IllegalArgumentException ex) {
            erreur("Création du compte", ex.getMessage());
            return;
        }

        charger();
        envoyerIdentifiants(c, mat, motDePasse);
    }

    /** Envoi de l'e-mail d'identifiants en arrière-plan. */
    private void envoyerIdentifiants(CandidatureDAO.Candidature c, String matricule, String motDePasse) {
        Thread thread = new Thread(() -> {
            try {
                EmailService.envoyerIdentifiants(
                        c.email, c.prenom, c.nom, c.formation, c.email, motDePasse, matricule);
                Platform.runLater(() -> info("Compte créé",
                        "Le compte de " + c.prenom + " " + c.nom + " a été créé.\n"
                                + "Ses identifiants ont été envoyés à " + c.email + "."));
            } catch (Exception ex) {
                Platform.runLater(() -> afficherIdentifiantsManuels(c, matricule, motDePasse, ex));
            }
        }, "email-identifiants");
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Le compte est créé mais l'e-mail n'est pas parti : on montre le mot de passe à l'administrateur
     * (une seule fois, il n'est stocké que chiffré) pour qu'il le transmette lui-même.
     */
    private void afficherIdentifiantsManuels(CandidatureDAO.Candidature c, String matricule,
                                             String motDePasse, Exception ex) {
        String identifiants = "Identifiant : " + c.email
                + "\nMot de passe provisoire : " + motDePasse
                + "\nMatricule : " + matricule;

        EnvoiIdentifiants.afficherIdentifiants(
                "E-mail non envoyé — compte créé pour " + c.prenom + " " + c.nom,
                "Le compte a bien été créé, mais l'e-mail n'a pas pu être envoyé :\n" + ex.getMessage()
                        + "\n\nNotez ces identifiants maintenant et transmettez-les au candidat.",
                identifiants);
    }

    private void info(String titre, String message) {
        MaterialDialog.info(titre, message);
    }

    private void erreur(String titre, String message) {
        MaterialDialog.error(titre, message);
    }
}
