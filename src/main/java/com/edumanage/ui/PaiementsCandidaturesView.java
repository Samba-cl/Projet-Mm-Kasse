package com.edumanage.ui;

import java.net.URI;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

import com.edumanage.dao.CandidatureDAO;
import com.edumanage.dao.PaiementCandidatureDAO;
import com.edumanage.model.User;
import com.edumanage.service.PayTechCandidatureService;
import com.edumanage.service.PayTechService;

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
import javafx.scene.control.TextInputDialog;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class PaiementsCandidaturesView {

    private final Stage stage;
    private final User user;

    private final CandidatureDAO candidatureDAO = new CandidatureDAO();
    private final PaiementCandidatureDAO paiementDAO =
            new PaiementCandidatureDAO();
    private final PayTechCandidatureService payTech =
            new PayTechCandidatureService();

    /** Barre d'actions, désactivée pendant les appels à PayTech. */
    private HBox pied;

    private final ObservableList<CandidatureDAO.Candidature> candidatures =
            FXCollections.observableArrayList();

    private final TableView<CandidatureDAO.Candidature> table =
            new TableView<>();

    private final TextField recherche = new TextField();

    private final Label totalLabel = new Label("0 FCFA");
    private final Label payeLabel = new Label("0 FCFA");
    private final Label resteLabel = new Label("0 FCFA");
    private final Label nombrePaiementsLabel = new Label("0");

    private final NumberFormat formatMontant =
            NumberFormat.getNumberInstance(Locale.FRANCE);

    /** true : affiché dans un onglet de l'écran Paiements (sans titre ni bouton Retour). */
    private final boolean integre;

    public PaiementsCandidaturesView(Stage stage, User user) {
        this(stage, user, false);
    }

    public PaiementsCandidaturesView(Stage stage, User user, boolean integre) {
        this.stage = stage;
        this.user = user;
        this.integre = integre;
    }

    public Parent build() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color:#f5f7fb;");

        // En-tête
        Label titre = new Label("Gestion des paiements des candidatures");
        titre.setStyle(
                "-fx-font-size:25px;" +
                "-fx-font-weight:bold;" +
                "-fx-text-fill:#172033;"
        );

        Label sousTitre = new Label(
                "Les paiements PayTech sont vérifiés automatiquement."
        );
        sousTitre.setStyle("-fx-text-fill:#64748b;");

        Button retour = new Button("← Retour");
        retour.setOnAction(e -> {
            DashboardNavigation.showHome(stage, user);
        });


        HBox actions = new HBox(10, retour);
        actions.setPadding(new Insets(10, 0, 0, 0));

        VBox entete = integre
                ? new VBox(sousTitre)
                : new VBox(8, titre, sousTitre, actions);
        entete.setPadding(integre ? new Insets(15, 25, 5, 25) : new Insets(22, 25, 15, 25));

        root.setTop(entete);

        // Indicateurs financiers
        // Cartes au style commun (barre de couleur à gauche).
        HBox indicateurs = new HBox(
                14,
                StatCards.card("Montant total", totalLabel, StatCards.VIOLET),
                StatCards.card("Montant encaissé", payeLabel, StatCards.VERT),
                StatCards.card("Reste à payer", resteLabel, StatCards.ORANGE),
                StatCards.card("Nombre de paiements", nombrePaiementsLabel, StatCards.BLEU)
        );

        indicateurs.setPadding(new Insets(10, 25, 20, 25));

        // Recherche
        recherche.setPromptText("Rechercher par nom, prénom ou email...");
        recherche.setPrefWidth(400);

        recherche.textProperty().addListener((obs, ancienne, nouvelle) ->
                chargerCandidatures()
        );

        VBox rechercheBox = new VBox(8,
                new Label("Rechercher un candidat"),
                recherche
        );

        rechercheBox.setPadding(new Insets(0, 25, 15, 25));

        // Tableau
        configurerTable();

        table.setItems(candidatures);
        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );
        table.setPlaceholder(
                new Label("Aucune candidature validée ou payée.")
        );

        // En mode intégré, la barre de recherche est placée par l'écran Paiements dans sa barre d'actions.
        VBox centre = integre
                ? new VBox(15, indicateurs, table)
                : new VBox(15, indicateurs, rechercheBox, table);
        centre.setPadding(new Insets(0, 25, 25, 25));
        VBox.setVgrow(table, Priority.ALWAYS);

        root.setCenter(centre);

        // Actions sur le candidat sélectionné
        Button enregistrer = new Button("＋ Enregistrer un paiement");
        enregistrer.setStyle(
                "-fx-background-color:#16a34a;" +
                "-fx-text-fill:white;" +
                "-fx-font-weight:bold;" +
                "-fx-padding:10 16 10 16;"
        );

        enregistrer.setOnAction(e -> {
            CandidatureDAO.Candidature selection =
                    table.getSelectionModel().getSelectedItem();

            if (selection == null) {
                afficherInformation(
                        "Sélection requise",
                        "Sélectionnez d'abord une candidature."
                );
                return;
            }

            afficherFormulairePaiement(selection);
        });

        Button lienPayTech = new Button("💳 Lien de paiement PayTech");
        lienPayTech.setStyle(
                "-fx-background-color:#1d4ed8;" +
                "-fx-text-fill:white;" +
                "-fx-font-weight:bold;" +
                "-fx-padding:10 16 10 16;"
        );
        lienPayTech.setOnAction(e -> {
            CandidatureDAO.Candidature selection =
                    table.getSelectionModel().getSelectedItem();
            if (selection == null) {
                afficherInformation("Sélection requise",
                        "Sélectionnez d'abord une candidature.");
                return;
            }
            creerLienPayTech(selection);
        });

        Button verifierPayTech = new Button("🔄 Vérifier PayTech");
        verifierPayTech.setOnAction(e -> {
            CandidatureDAO.Candidature selection =
                    table.getSelectionModel().getSelectedItem();
            if (selection == null) {
                afficherInformation("Sélection requise",
                        "Sélectionnez d'abord une candidature.");
                return;
            }
            verifierPayTech(selection);
        });

        // Les boutons d'action sont placés en haut de l'écran.
        // En mode intégré, c'est l'écran Paiements qui les place dans sa barre unique (voir actions()).
        Button transmettre = new Button("✉ Envoyer à l'administrateur");
        transmettre.setStyle(
                "-fx-background-color:#7c3aed;" +
                "-fx-text-fill:white;" +
                "-fx-font-weight:bold;" +
                "-fx-padding:10 16 10 16;"
        );
        transmettre.setOnAction(e -> transmettreAdmin());

        pied = new HBox(12, transmettre);
        if (!integre) {
            pied.setPadding(new Insets(10, 0, 0, 0));
            entete.getChildren().add(pied);
        }

        chargerCandidatures();

        // Vérifie tout de suite auprès de PayTech les paiements en attente :
        // le comptable est ainsi notifié des candidats qui viennent de payer.
        if (PayTechService.estConfigure()) {
            enArrierePlan(
                    () -> payTech.verifierTous(user.id()),
                    resultat -> {
                        chargerCandidatures();
                        if (resultat.payes() > 0 || !resultat.problemes().isEmpty()) {
                            afficherResultat(resultat);
                        }
                    },
                    ex -> afficherErreur("Vérification PayTech", ex.getMessage()));
        }

        return root;
    }

    /** Barre des boutons d'action (à appeler après build()), pour l'intégrer dans un autre écran. */
    public HBox actions() {
        return pied;
    }

    /** Champ de recherche des candidats, pour l'intégrer dans un autre écran (mode intégré). */
    public TextField recherche() {
        return recherche;
    }


    private void configurerTable() {
        TableColumn<CandidatureDAO.Candidature, String> colId =
                new TableColumn<>("ID");

        colId.setCellValueFactory(c ->
                new SimpleStringProperty(String.valueOf(c.getValue().id))
        );

        TableColumn<CandidatureDAO.Candidature, String> colNom =
                new TableColumn<>("Candidat");

        colNom.setCellValueFactory(c ->
                new SimpleStringProperty(
                        c.getValue().prenom + " " + c.getValue().nom
                )
        );

        TableColumn<CandidatureDAO.Candidature, String> colEmail =
                new TableColumn<>("Email");

        colEmail.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().email)
        );

        TableColumn<CandidatureDAO.Candidature, String> colFormation =
                new TableColumn<>("Formation");

        colFormation.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().formation)
        );

        TableColumn<CandidatureDAO.Candidature, String> colMontant =
                new TableColumn<>("Montant dû");

        colMontant.setCellValueFactory(c ->
                new SimpleStringProperty(
                        monnaie(c.getValue().montant)
                )
        );

        TableColumn<CandidatureDAO.Candidature, String> colPaye =
                new TableColumn<>("Déjà payé");

        colPaye.setCellValueFactory(c -> {
            try {
                return new SimpleStringProperty(
                        monnaie(paiementDAO.totalPaye(c.getValue().id))
                );
            } catch (SQLException ex) {
                return new SimpleStringProperty("Erreur");
            }
        });

        TableColumn<CandidatureDAO.Candidature, String> colReste =
                new TableColumn<>("Reste");

        colReste.setCellValueFactory(c -> {
            try {
                return new SimpleStringProperty(
                        monnaie(paiementDAO.resteAPayer(c.getValue().id))
                );
            } catch (SQLException ex) {
                return new SimpleStringProperty("Erreur");
            }
        });

        TableColumn<CandidatureDAO.Candidature, String> colStatut =
                new TableColumn<>("Statut");

        colStatut.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().statut)
        );

        table.getColumns().setAll(
                colId,
                colNom,
                colEmail,
                colFormation,
                colMontant,
                colPaye,
                colReste,
                colStatut
        );
    }

    private void chargerCandidatures() {
        try {
            String filtre = recherche.getText() == null
                    ? ""
                    : recherche.getText().trim().toLowerCase();

            candidatures.clear();

            for (CandidatureDAO.Candidature c :
                    candidatureDAO.rechercher(filtre)) {

                // INSCRITE : dossier finalisé par l'administrateur. On le garde
                // dans l'historique pour ne pas perdre la trace de ses paiements.
                if ("VALIDEE".equals(c.statut)
                        || "PAYEE".equals(c.statut)
                        || "TRANSMISE".equals(c.statut)
                        || "INSCRITE".equals(c.statut)) {
                    candidatures.add(c);
                }
            }

            actualiserIndicateurs();

            table.refresh();

        } catch (SQLException ex) {
            afficherErreur(
                    "Chargement des candidatures",
                    ex.getMessage()
            );
        }
    }

    private void actualiserIndicateurs() {
        double total = 0;
        double paye = 0;
        double reste = 0;
        int nombre = 0;

        try {
            for (CandidatureDAO.Candidature c : candidatures) {
                total += c.montant;
                paye += paiementDAO.totalPaye(c.id);
                reste += paiementDAO.resteAPayer(c.id);
                nombre += paiementDAO.findByCandidature(c.id).size();
            }

            totalLabel.setText(monnaie(total));
            payeLabel.setText(monnaie(paye));
            resteLabel.setText(monnaie(reste));
            nombrePaiementsLabel.setText(String.valueOf(nombre));

        } catch (SQLException ex) {
            afficherErreur(
                    "Calcul des montants",
                    ex.getMessage()
            );
        }
    }

    private void afficherFormulairePaiement(
            CandidatureDAO.Candidature c) {

        if ("INSCRITE".equals(c.statut)) {
            afficherInformation(
                    "Inscription finalisée",
                    "Cet apprenant est déjà inscrit : aucun nouveau paiement "
                            + "ne peut être enregistré sur sa candidature."
            );
            return;
        }

        if (!assurerMontant(c)) {
            return;
        }

        try {
            double dejaPaye = paiementDAO.totalPaye(c.id);
            double reste = paiementDAO.resteAPayer(c.id);

            if (reste <= 0.001 || "PAYEE".equals(c.statut)) {
                afficherInformation(
                        "Candidature payée",
                        "Cette candidature est déjà intégralement payée."
                );
                return;
            }

            Dialog<ButtonType> dialog = InternalFormLayout.dialog(stage);
            dialog.setTitle("Enregistrer un paiement");
            dialog.setHeaderText(
                    "Paiement de " + c.prenom + " " + c.nom
            );

            ButtonType valider = new ButtonType(
                    "Enregistrer",
                    ButtonBar.ButtonData.OK_DONE
            );

            dialog.getDialogPane().getButtonTypes().addAll(
                    valider,
                    ButtonType.CANCEL
            );

            TextField montant = new TextField();
            montant.setPromptText("Exemple : 25000");

            ComboBox<String> mode = new ComboBox<>();
            mode.getItems().addAll(
                    "ESPECES",
                    "WAVE",
                    "ORANGE_MONEY",
                    "VIREMENT",
                    "CARTE"
            );
            mode.setValue("ESPECES");

            TextField reference = new TextField();
            reference.setPromptText("Référence facultative");

            Label montantDu = new Label(monnaie(c.montant));
            Label montantPaye = new Label(monnaie(dejaPaye));
            Label montantReste = new Label(monnaie(reste));

            GridPane grille = InternalFormLayout.grid();
            grille.setHgap(12);
            grille.setVgap(12);
            grille.setPadding(new Insets(15));

            grille.addRow(0, new Label("Montant total :"), montantDu);
            grille.addRow(1, new Label("Déjà payé :"), montantPaye);
            grille.addRow(2, new Label("Reste à payer :"), montantReste);
            grille.addRow(3, new Label("Montant du versement :"), montant);
            grille.addRow(4, new Label("Mode de paiement :"), mode);
            grille.addRow(5, new Label("Référence :"), reference);

            dialog.getDialogPane().setContent(grille);

            dialog.setResultConverter(button ->
                    button == valider ? valider : ButtonType.CANCEL
            );

            dialog.showAndWait().ifPresent(result -> {
                if (result != valider) {
                    return;
                }

                try {
                    String texteMontant = montant.getText()
                            .trim()
                            .replace(" ", "")
                            .replace(",", ".");

                    double valeur = Double.parseDouble(texteMontant);

                    if (!Double.isFinite(valeur) || valeur <= 0) {
                        throw new IllegalArgumentException(
                                "Le montant doit être supérieur à zéro."
                        );
                    }

                    if (valeur > reste + 0.001) {
                        throw new IllegalArgumentException(
                                "Le versement dépasse le solde restant de "
                                        + monnaie(reste) + "."
                        );
                    }

                    paiementDAO.enregistrer(
                            c.id,
                            valeur,
                            mode.getValue(),
                            reference.getText(),
                            user.id()
                    );

                    afficherInformation(
                            "Paiement enregistré",
                            "Le versement de " + monnaie(valeur)
                                    + " a été enregistré avec succès."
                    );

                    chargerCandidatures();

                } catch (NumberFormatException ex) {
                    afficherErreur(
                            "Montant invalide",
                            "Saisissez un montant numérique valide."
                    );
                } catch (SQLException | IllegalArgumentException ex) {
                    afficherErreur(
                            "Enregistrement du paiement",
                            ex.getMessage()
                    );
                }
            });

        } catch (SQLException ex) {
            afficherErreur(
                    "Paiement",
                    ex.getMessage()
            );
        }
    }

    // ============================================================
    // TRANSMISSION À L'ADMINISTRATEUR
    // ============================================================

    /**
     * Transmet à l'administrateur le candidat payé sélectionné ou,
     * si aucun n'est sélectionné, tous les candidats payés.
     */
    private void transmettreAdmin() {
        CandidatureDAO.Candidature selection = table.getSelectionModel().getSelectedItem();

        java.util.List<CandidatureDAO.Candidature> aTransmettre = new java.util.ArrayList<>();
        if (selection != null) {
            if (!"PAYEE".equals(selection.statut)) {
                MaterialDialog.info(stage, "!", "Envoi impossible",
                        "Seuls les candidats ayant entièrement payé peuvent être envoyés à l'administrateur.\n"
                                + "Statut actuel : " + selection.statut);
                return;
            }
            aTransmettre.add(selection);
        } else {
            for (CandidatureDAO.Candidature c : candidatures) {
                if ("PAYEE".equals(c.statut)) aTransmettre.add(c);
            }
            if (aTransmettre.isEmpty()) {
                MaterialDialog.info(stage, "i", "Rien à envoyer",
                        "Aucun candidat payé n'est en attente d'envoi à l'administrateur.");
                return;
            }
        }

        java.util.List<String> noms = new java.util.ArrayList<>();
        for (CandidatureDAO.Candidature c : aTransmettre) {
            noms.add(c.prenom + " " + c.nom + "  —  " + c.formation);
        }

        boolean confirme = MaterialDialog.confirm(stage, "✉",
                "Envoyer à l'administrateur",
                aTransmettre.size() == 1
                        ? "Le candidat suivant a payé son inscription et sera transmis à l'administrateur :"
                        : aTransmettre.size() + " candidats ont payé leur inscription et seront transmis à l'administrateur :",
                noms,
                "L'administrateur créera leurs comptes et leur enverra leurs identifiants.",
                "Envoyer");
        if (!confirme) {
            return;
        }

        int transmis = 0;
        try {
            for (CandidatureDAO.Candidature c : aTransmettre) {
                if (candidatureDAO.transmettre(c.id, user.id())) transmis++;
            }
        } catch (SQLException ex) {
            afficherErreur("Envoi à l'administrateur", ex.getMessage());
        }

        chargerCandidatures();
        MaterialDialog.info(stage, "✓", "Envoi effectué",
                transmis + " candidat(s) envoyé(s) à l'administrateur.");
    }

    // ============================================================
    // MONTANT DE LA CANDIDATURE
    // ============================================================

    /**
     * Si la candidature n'a pas encore de montant à payer, le demande au comptable
     * et l'enregistre. Renvoie false si l'utilisateur annule.
     */
    private boolean assurerMontant(CandidatureDAO.Candidature c) {
        if (c.montant > 0 || !"VALIDEE".equals(c.statut)) {
            return true;
        }

        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Montant de l'inscription");
        dialog.setHeaderText("Aucun montant n'est encore fixé pour "
                + c.prenom + " " + c.nom + " (" + c.formation + ").");
        dialog.setContentText("Montant total à payer (FCFA) :");

        Optional<String> saisie = dialog.showAndWait();
        if (saisie.isEmpty()) {
            return false;
        }

        try {
            double valeur = Double.parseDouble(
                    saisie.get().trim().replace(" ", "").replace(",", "."));
            if (!candidatureDAO.definirMontant(c.id, valeur)) {
                afficherErreur("Montant de l'inscription",
                        "La candidature n'est plus au statut VALIDEE.");
                return false;
            }
            c.montant = valeur;
            table.refresh();
            actualiserIndicateurs();
            return true;
        } catch (NumberFormatException ex) {
            afficherErreur("Montant invalide", "Saisissez un montant numérique valide.");
        } catch (SQLException | IllegalArgumentException ex) {
            afficherErreur("Montant de l'inscription", ex.getMessage());
        }
        return false;
    }

    // ============================================================
    // PAYTECH
    // ============================================================

    private void creerLienPayTech(CandidatureDAO.Candidature c) {
        if (!PayTechService.estConfigure()) {
            afficherErreur("PayTech non configuré",
                    "Renseignez PAYTECH_API_KEY et PAYTECH_API_SECRET dans le fichier "
                            + "paytech.properties (à la racine du projet), puis relancez l'application.");
            return;
        }
        if (!"VALIDEE".equals(c.statut)) {
            afficherInformation("Paiement PayTech",
                    "Seules les candidatures validées et non soldées peuvent être payées.");
            return;
        }
        if (!assurerMontant(c)) {
            return;
        }

        double reste;
        try {
            reste = paiementDAO.resteAPayer(c.id);
        } catch (SQLException ex) {
            afficherErreur("Paiement PayTech", ex.getMessage());
            return;
        }
        if (reste <= 0.001) {
            afficherInformation("Candidature payée",
                    "Cette candidature est déjà intégralement payée.");
            return;
        }

        TextInputDialog dialog = new TextInputDialog(String.valueOf(Math.round(reste)));
        dialog.setTitle("Lien de paiement PayTech");
        dialog.setHeaderText("Paiement en ligne de " + c.prenom + " " + c.nom
                + "\nReste à payer : " + monnaie(reste)
                + ("test".equals(PayTechService.environnement())
                        ? "\n\nMode TEST : PayTech ne débitera que 100 à 150 FCFA."
                        : ""));
        dialog.setContentText("Montant à payer (FCFA) :");

        Optional<String> saisie = dialog.showAndWait();
        if (saisie.isEmpty()) {
            return;
        }

        double montant;
        try {
            montant = Double.parseDouble(
                    saisie.get().trim().replace(" ", "").replace(",", "."));
        } catch (NumberFormatException ex) {
            afficherErreur("Montant invalide", "Saisissez un montant numérique valide.");
            return;
        }

        enArrierePlan(
                () -> payTech.creerLien(c, montant),
                demande -> afficherLien(c, demande),
                ex -> {
                    if (ex instanceof IllegalStateException
                            && ex.getMessage() != null
                            && ex.getMessage().contains("déjà en attente")) {
                        proposerAnnulation(c);
                    } else {
                        afficherErreur("Paiement PayTech", ex.getMessage());
                    }
                });
    }

    private void proposerAnnulation(CandidatureDAO.Candidature c) {
        boolean confirme = MaterialDialog.builder(MaterialDialog.Kind.WARNING, "Paiement PayTech en attente")
                .message("Un lien PayTech a déjà été créé pour " + c.prenom + " " + c.nom
                        + " et n'est pas encore payé.\nVoulez-vous annuler l'ancien lien ?")
                .note("PayTech sera d'abord interrogé : si le paiement a été fait, "
                        + "il sera enregistré au lieu d'être annulé.")
                .ok("Annuler l'ancien lien")
                .cancel("Garder")
                .show();
        if (!confirme) {
            return;
        }

        enArrierePlan(
                () -> payTech.annulerEnAttente(c.id, user.id()),
                resultat -> {
                    chargerCandidatures();
                    afficherResultat(resultat);
                },
                ex -> afficherErreur("Paiement PayTech", ex.getMessage()));
    }

    private void afficherLien(CandidatureDAO.Candidature c, PayTechService.DemandePaiement demande) {
        TextField lien = new TextField(demande.lienPaiement());
        lien.setEditable(false);
        lien.setPrefWidth(480);

        // Les boutons « Ouvrir » et « Copier » ne ferment pas la fenêtre.
        HBox liensActions = new HBox(8,
                MaterialDialog.textButton("Ouvrir dans le navigateur",
                        () -> ouvrirNavigateur(demande.lienPaiement())),
                MaterialDialog.textButton("Copier le lien", () -> {
                    ClipboardContent contenu = new ClipboardContent();
                    contenu.putString(demande.lienPaiement());
                    Clipboard.getSystemClipboard().setContent(contenu);
                }));

        MaterialDialog.builder(MaterialDialog.Kind.INFO, "Lien créé pour " + c.prenom + " " + c.nom)
                .message("Ouvrez ce lien ou envoyez-le au candidat pour qu'il paie "
                        + "(Wave, Orange Money, carte…).")
                .content(new VBox(8, lien, liensActions))
                .note("Une fois le paiement fait, il est vérifié automatiquement à l'ouverture de l'écran Paiements.")
                .ok("Fermer")
                .show();
    }

    private void ouvrirNavigateur(String url) {
        Thread thread = new Thread(() -> {
            try {
                java.awt.Desktop.getDesktop().browse(URI.create(url));
            } catch (Exception ex) {
                Platform.runLater(() -> afficherErreur("Navigateur",
                        "Impossible d'ouvrir le navigateur. Copiez le lien à la place.\n" + ex.getMessage()));
            }
        }, "paytech-navigateur");
        thread.setDaemon(true);
        thread.start();
    }

    private void verifierPayTech(CandidatureDAO.Candidature c) {
        if (!PayTechService.estConfigure()) {
            afficherErreur("PayTech non configuré",
                    "Renseignez PAYTECH_API_KEY et PAYTECH_API_SECRET dans le fichier paytech.properties.");
            return;
        }

        enArrierePlan(
                () -> payTech.verifier(c.id, user.id()),
                resultat -> {
                    chargerCandidatures();
                    afficherResultat(resultat);
                },
                ex -> afficherErreur("Vérification PayTech", ex.getMessage()));
    }

    private void afficherResultat(PayTechCandidatureService.ResultatVerification r) {
        if (r.payes() == 0 && r.annules() == 0 && r.enAttente() == 0 && r.problemes().isEmpty()) {
            afficherInformation("Vérification PayTech",
                    "Aucun paiement PayTech en attente pour ce candidat.");
            return;
        }

        StringBuilder texte = new StringBuilder();
        if (r.payes() > 0) texte.append("Paiement(s) reçu(s) et enregistré(s) : ").append(r.payes()).append("\n");
        if (r.annules() > 0) texte.append("Paiement(s) annulé(s) : ").append(r.annules()).append("\n");
        if (r.enAttente() > 0) texte.append("Paiement(s) toujours en attente : ").append(r.enAttente()).append("\n");
        for (String probleme : r.problemes()) {
            texte.append("\n").append(probleme).append("\n");
        }

        if (r.problemes().isEmpty()) {
            afficherInformation("Vérification PayTech", texte.toString().trim());
        } else {
            afficherErreur("Vérification PayTech", texte.toString().trim());
        }
    }

    /** Exécute un appel réseau hors du fil JavaFX, puis revient sur l'interface. */
    private <T> void enArrierePlan(Callable<T> travail, Consumer<T> succes, Consumer<Exception> echec) {
        pied.setDisable(true);
        if (stage.getScene() != null) stage.getScene().setCursor(javafx.scene.Cursor.WAIT);

        Thread thread = new Thread(() -> {
            try {
                T resultat = travail.call();
                Platform.runLater(() -> {
                    terminerAttente();
                    succes.accept(resultat);
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    terminerAttente();
                    echec.accept(ex);
                });
            }
        }, "paytech");
        thread.setDaemon(true);
        thread.start();
    }

    private void terminerAttente() {
        pied.setDisable(false);
        if (stage.getScene() != null) stage.getScene().setCursor(javafx.scene.Cursor.DEFAULT);
    }

    private String monnaie(double montant) {
        return formatMontant.format(montant) + " FCFA";
    }

    private void afficherInformation(String titre, String message) {
        MaterialDialog.info(titre, message);
    }

    private void afficherErreur(String titre, String message) {
        MaterialDialog.error(titre, message);
    }
}
