package com.edumanage.ui;

import com.edumanage.dao.UserDAO;
import com.edumanage.model.User;
import com.edumanage.service.DashboardService;
import com.edumanage.util.Alerts;

import javafx.geometry.Insets;
import javafx.geometry.Pos;

import javafx.scene.Parent;
import javafx.scene.Scene;

import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Separator;

import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import javafx.stage.Stage;

import java.util.Map;


public class ComptableDashboardView {

    private final Stage stage;

    private final User user;
    private final FixedDashboard workspace = new FixedDashboard();
    private Button payments;
    private Button search;


    public ComptableDashboardView(
            Stage stage,
            User user
    ) {

        this.stage = stage;

        this.user = user;
    }


    // =========================================================
    // CONSTRUCTION DU DASHBOARD
    // =========================================================

    public Parent build() {
        Button home = workspace.section("📊   Tableau de bord", this::content);
        return workspace.build(topBar(), sidebar(home), home);
    }


    // =========================================================
    // BARRE DU HAUT
    // =========================================================

    private HBox topBar() {

        HBox bar =
                new HBox(15);

        bar.setAlignment(
                Pos.CENTER_LEFT
        );

        bar.setPadding(
                new Insets(
                        14,
                        25,
                        14,
                        25
                )
        );



        // =====================================================
        // LOGO
        // =====================================================

        Label logo =
                new Label(
                        AppBrand.NAME
                );

        logo.setStyle(
                "-fx-font-size:22px;" +
                "-fx-font-weight:bold;" +
                "-fx-text-fill:#5141ad;"
        );


        // =====================================================
        // ESPACE
        // =====================================================

        Region spacer =
                new Region();

        HBox.setHgrow(
                spacer,
                Priority.ALWAYS
        );


        // =====================================================
        // COMPTE CONNECTÉ
        // =====================================================

        String nomAffiche =
                user.prenom() != null
                        && !user.prenom().isBlank()

                        ? user.prenom()
                        + " "
                        + user.nom()

                        : user.username();


        Label account =
                new Label(
                        nomAffiche
                        + " • "
                        + user.role()
                );

        account.setStyle(
                "-fx-font-weight:bold;" +
                "-fx-text-fill:#374151;"
        );


        // =====================================================
        // DÉCONNEXION
        // =====================================================

        Button logout =
                new Button(
                        "Déconnexion"
                );

        logout.setStyle(
                "-fx-background-color:#fee2e2;" +
                "-fx-text-fill:#b91c1c;" +
                "-fx-font-weight:bold;" +
                "-fx-background-radius:6px;"
        );

        logout.setOnAction(e -> {

            stage.setScene(
                    new Scene(
                            new LoginView(
                                    stage
                            ).build(),

                            1000,
                            650
                    )
            );

        });


        bar.getChildren().addAll(
                logo,
                spacer,
                account,
                logout
        );

        return bar;
    }


    // =========================================================
    // MENU COMPTABLE
    // =========================================================

    private VBox sidebar(Button dashboard) {
        VBox side = new VBox(8);
        side.setPadding(new Insets(20, 12, 20, 12));
        Label menu = new Label("MENU COMPTABLE");

        payments = workspace.section("💰   Paiements", () -> new PaymentView(stage, user).build());
        search = workspace.section("🔎   Recherche", () -> new SearchView(stage, user).build());
        Button profile = workspace.section("👤   Mon profil", () -> new ProfilView(stage, user).buildContent());
        Button changePassword = FixedDashboard.menuButton("🔐   Changement mot de passe");
        changePassword.setOnAction(event -> afficherFenetreChangementMotDePasse());

        Separator separator = new Separator();
        separator.setStyle("-fx-background-color:#ddd7e9;");
        side.getChildren().addAll(menu, dashboard, payments, search, profile, separator, changePassword);
        return side;
    }




    // =========================================================
    // CONTENU DU DASHBOARD
    // =========================================================

    private VBox content() {

        VBox content =
                new VBox(25);

        content.setPadding(
                new Insets(28, 32, 32, 32)
        );


        // =====================================================
        // TITRE
        // =====================================================

        Label title =
                new Label(
                        "Tableau de bord comptable"
                );

        title.setStyle(
                "-fx-font-size:27px;" +
                "-fx-font-weight:bold;" +
                "-fx-text-fill:#211b34;"
        );


        // =====================================================
        // MESSAGE BIENVENUE
        // =====================================================

        String nomAffiche =
                user.prenom() != null
                        && !user.prenom().isBlank()

                        ? user.prenom()
                        + " "
                        + user.nom()

                        : user.username();


        Label welcome =
                new Label(
                        "Bienvenue "
                        + nomAffiche
                        + " • Suivi financier"
                );

        welcome.setStyle(
                "-fx-font-size:14px;" +
                "-fx-text-fill:#5d566d;"
        );


        // =====================================================
        // STATISTIQUES
        // =====================================================

        GridPane stats =
                createStatistics();


        // =====================================================
        // TITRE ACCÈS RAPIDE
        // =====================================================

        Label quickTitle =
                new Label(
                        "Accès rapide"
                );

        quickTitle.setStyle(
                "-fx-font-size:19px;" +
                "-fx-font-weight:bold;" +
                "-fx-text-fill:#211b34;"
        );


        // =====================================================
        // BOUTONS ACCÈS RAPIDE
        // =====================================================

        HBox quickActions =
                new HBox(20);


        // =====================================================
        // PAIEMENTS
        // =====================================================

        Button paymentButton =
                quickButton(
                        "∑",
                        "Paiements",
                        "Gérer les paiements"
                );

        paymentButton.setOnAction(event -> payments.fire());


        // =====================================================
        // RECHERCHE
        // =====================================================

        Button searchButton =
                quickButton(
                        "⌕",
                        "Recherche",
                        "Rechercher un paiement"
                );

        searchButton.setOnAction(event -> search.fire());


        quickActions.getChildren().addAll(
                paymentButton,
                searchButton
        );


        // =====================================================
        // AJOUT DU CONTENU
        // =====================================================

        content.getChildren().addAll(
                title,
                welcome,
                stats,
                quickTitle,
                quickActions
        );

        return content;
    }




    // =========================================================
    // STATISTIQUES
    // =========================================================

    private GridPane createStatistics() {

        GridPane grid =
                new GridPane();

        grid.setHgap(14);

        grid.setVgap(14);

        // Quatre colonnes de même largeur pour les cartes de statistiques.
        for (int i = 0; i < 4; i++) {
            javafx.scene.layout.ColumnConstraints colonne = new javafx.scene.layout.ColumnConstraints();
            colonne.setPercentWidth(25);
            grid.getColumnConstraints().add(colonne);
        }


        try {

            Map<String, Number> stats =
                    new DashboardService()
                            .stats();


            double totalPaye =
                    getDouble(
                            stats,
                            "Paiements reçus"
                    );


            double reste =
                    getDouble(
                            stats,
                            "Paiements en attente"
                    );


            // Paiements d'inscription des candidats (dont PayTech), en plus de la scolarité.
            double[] inscriptions = statsInscriptions();
            totalPaye += inscriptions[1];
            reste += Math.max(0, inscriptions[0] - inscriptions[1]);

            double totalDu =
                    totalPaye
                    + reste;


            int nombre =
                    countPayments() + (int) inscriptions[2];


            // =================================================
            // TOTAL À ENCAISSER
            // =================================================

            grid.add(
                    statCard(
                            "💰",
                            "Montant dû",
                            formatMoney(
                                    totalDu
                            )
                    ),
                    0,
                    0
            );


            // =================================================
            // TOTAL ENCAISSÉ
            // =================================================

            grid.add(
                    statCard(
                            "💵",
                            "Montant payé",
                            formatMoney(
                                    totalPaye
                            )
                    ),
                    1,
                    0
            );


            // =================================================
            // RESTE À ENCAISSER
            // =================================================

            grid.add(
                    statCard(
                            "⚠️",
                            "Reste à payer",
                            formatMoney(
                                    reste
                            )
                    ),
                    2,
                    0
            );


            // =================================================
            // NOMBRE DE PAIEMENTS
            // =================================================

            grid.add(
                    statCard(
                            "🧾",
                            "Nombre de paiements",
                            String.valueOf(
                                    nombre
                            )
                    ),
                    3,
                    0
            );


        } catch (Exception ex) {

            Alerts.error(
                    "Tableau de bord comptable",
                    ex.getMessage()
            );

        }


        return grid;
    }


    // =========================================================
    // RÉCUPÉRER UNE STATISTIQUE
    // =========================================================

    private double getDouble(
            Map<String, Number> stats,
            String key
    ) {

        Number value =
                stats.get(key);


        if (value == null) {

            return 0;
        }


        return value.doubleValue();
    }


    // =========================================================
    // NOMBRE DE PAIEMENTS
    // =========================================================

    /**
     * Paiements d'inscription : {montant dû, montant payé, nombre de versements}
     * pour les candidats validés, payés, transmis ou inscrits.
     */
    private double[] statsInscriptions() throws Exception {
        String sql = """
            SELECT
              (SELECT COALESCE(SUM(montant_a_payer), 0) FROM apprenants
                 WHERE statut_inscription IN ('VALIDEE','PAYEE','TRANSMISE','INSCRITE')) AS du,
              (SELECT COALESCE(SUM(montant_paye), 0) FROM paiements
                 WHERE type_paiement = 'INSCRIPTION') AS paye,
              (SELECT COUNT(*) FROM paiements
                 WHERE type_paiement = 'INSCRIPTION') AS nombre
            """;
        try (java.sql.Connection c = com.edumanage.config.Database.getConnection();
             java.sql.PreparedStatement ps = c.prepareStatement(sql);
             java.sql.ResultSet rs = ps.executeQuery()) {
            rs.next();
            return new double[]{rs.getDouble("du"), rs.getDouble("paye"), rs.getDouble("nombre")};
        }
    }

    private int countPayments()
            throws Exception {

        return new com.edumanage.dao.PaymentDAO()
                .findAll()
                .size();
    }


    // =========================================================
    // CARTE STATISTIQUE
    // =========================================================

    /** Carte au style commun (voir StatCards) ; la couleur dépend de l'indicateur. */
    private VBox statCard(
            String icon,
            String title,
            String value
    ) {
        String accent = switch (title) {
            case "Montant dû" -> StatCards.VIOLET;
            case "Montant payé" -> StatCards.VERT;
            case "Reste à payer" -> StatCards.ORANGE;
            default -> StatCards.BLEU;
        };
        VBox card = StatCards.card(title, value, accent);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }


    // =========================================================
    // BOUTONS ACCÈS RAPIDE
    // =========================================================

    private Button quickButton(
            String icon,
            String title,
            String subtitle
    ) {

        Button button =
                new Button();

        button.setPrefSize(
                300,
                85
        );

        button.setAlignment(
                Pos.CENTER_LEFT
        );

        button.setPadding(
                new Insets(12)
        );


        // Icône en pastille de couleur, comme dans l'accès rapide de l'administrateur.
        Label iconLabel = StatCards.iconBadge(icon,
                "Paiements".equals(title) ? StatCards.VERT : StatCards.BLEU);


        Label titleLabel =
                new Label(
                        title
                );

        titleLabel.setStyle(
                "-fx-font-size:14px;" +
                "-fx-font-weight:bold;" +
                "-fx-text-fill:#211b34;"
        );


        Label subtitleLabel =
                new Label(
                        subtitle
                );

        subtitleLabel.setStyle(
                "-fx-font-size:11px;" +
                "-fx-text-fill:#5d566d;"
        );


        VBox texts =
                new VBox(
                        3,
                        titleLabel,
                        subtitleLabel
                );


        button.setGraphic(
                new HBox(
                        12,
                        iconLabel,
                        texts
                )
        );


        button.getStyleClass().add("edumanage-card");

        return button;
    }



    // =========================================================
    // FENÊTRE DE CHANGEMENT DU MOT DE PASSE
    // =========================================================

    private void afficherFenetreChangementMotDePasse() {

        Dialog<ButtonType> dialog =
                InternalFormLayout.dialog(stage);


        dialog.setTitle(
                "Changement mot de passe"
        );


        dialog.setHeaderText(
                "Sécurisez votre compte comptable"
        );


        // =====================================================
        // ANCIEN MOT DE PASSE
        // =====================================================

        PasswordField ancienMotDePasse =
                new PasswordField();


        ancienMotDePasse.setPromptText(
                "Ancien mot de passe"
        );


        ancienMotDePasse.setPrefWidth(
                320
        );


        // =====================================================
        // NOUVEAU MOT DE PASSE
        // =====================================================

        PasswordField nouveauMotDePasse =
                new PasswordField();


        nouveauMotDePasse.setPromptText(
                "Nouveau mot de passe"
        );


        nouveauMotDePasse.setPrefWidth(
                320
        );


        // =====================================================
        // CONFIRMATION
        // =====================================================

        PasswordField confirmation =
                new PasswordField();


        confirmation.setPromptText(
                "Confirmer le nouveau mot de passe"
        );


        confirmation.setPrefWidth(
                320
        );


        // =====================================================
        // AIDE
        // =====================================================

        Label aide =
                new Label(
                        "Le nouveau mot de passe doit contenir au moins 6 caractères."
                );


        aide.setStyle(
                "-fx-text-fill:#5d566d;" +
                "-fx-font-size:12px;"
        );


        // =====================================================
        // FORMULAIRE
        // =====================================================

        GridPane form =
                InternalFormLayout.grid();


        form.setHgap(15);

        form.setVgap(12);


        form.setPadding(
                new Insets(
                        15,
                        5,
                        5,
                        5
                )
        );


        // =====================================================
        // ANCIEN
        // =====================================================

        form.add(
                new Label(
                        "Ancien mot de passe :"
                ),
                0,
                0
        );


        form.add(
                PasswordReveal.wrap(ancienMotDePasse),
                1,
                0
        );


        // =====================================================
        // NOUVEAU
        // =====================================================

        form.add(
                new Label(
                        "Nouveau mot de passe :"
                ),
                0,
                1
        );


        form.add(
                PasswordReveal.wrap(nouveauMotDePasse),
                1,
                1
        );


        // =====================================================
        // CONFIRMATION
        // =====================================================

        form.add(
                new Label(
                        "Confirmation :"
                ),
                0,
                2
        );


        form.add(
                PasswordReveal.wrap(confirmation),
                1,
                2
        );


        // =====================================================
        // AIDE
        // =====================================================

        form.add(
                aide,
                1,
                3
        );


        dialog.getDialogPane()
                .setContent(
                        form
                );


        // =====================================================
        // BOUTON ANNULER
        // =====================================================

        ButtonType cancelButton =
                new ButtonType(
                        "Annuler",
                        ButtonBar.ButtonData.CANCEL_CLOSE
                );


        // =====================================================
        // BOUTON MODIFIER
        // =====================================================

        ButtonType saveButton =
                new ButtonType(
                        "Modifier",
                        ButtonBar.ButtonData.OK_DONE
                );


        dialog.getDialogPane()
                .getButtonTypes()
                .setAll(
                        cancelButton,
                        saveButton
                );


        Button modifierButton =
                (Button)
                        dialog
                                .getDialogPane()
                                .lookupButton(
                                        saveButton
                                );


        // =====================================================
        // VALIDATION AVANT MODIFICATION
        // =====================================================

        modifierButton.addEventFilter(
                javafx.event.ActionEvent.ACTION,
                event -> {

                    String ancien =
                            ancienMotDePasse
                                    .getText();


                    String nouveau =
                            nouveauMotDePasse
                                    .getText();


                    String confirmationValue =
                            confirmation
                                    .getText();


                    // =========================================
                    // ANCIEN MOT DE PASSE
                    // =========================================

                    if (ancien.isBlank()) {

                        afficherErreurMotDePasse(
                                "Veuillez saisir votre ancien mot de passe."
                        );


                        event.consume();

                        return;
                    }


                    // =========================================
                    // NOUVEAU MOT DE PASSE
                    // =========================================

                    if (nouveau.length() < 6) {

                        afficherErreurMotDePasse(
                                "Le nouveau mot de passe doit contenir au moins 6 caractères."
                        );


                        event.consume();

                        return;
                    }


                    // =========================================
                    // CONFIRMATION
                    // =========================================

                    if (!nouveau.equals(
                            confirmationValue
                    )) {

                        afficherErreurMotDePasse(
                                "Les deux nouveaux mots de passe ne correspondent pas."
                        );


                        event.consume();

                        return;
                    }


                    // =========================================
                    // MODIFICATION EN BASE
                    // =========================================

                    try {

                        boolean modifie =
                                new UserDAO()
                                        .changerMotDePasse(
                                                user.id(),
                                                ancien,
                                                nouveau
                                        );


                        // =====================================
                        // ANCIEN MOT DE PASSE INCORRECT
                        // =====================================

                        if (!modifie) {

                            afficherErreurMotDePasse(
                                    "L'ancien mot de passe est incorrect."
                            );


                            event.consume();

                            return;
                        }


                        // =====================================
                        // SUCCÈS
                        // =====================================

                        Alerts.info(
                                "Changement mot de passe",
                                "Votre mot de passe a été modifié avec succès."
                        );


                    } catch (Exception ex) {

                        afficherErreurMotDePasse(
                                "Impossible de modifier le mot de passe : "
                                        + ex.getMessage()
                        );


                        event.consume();
                    }
                }
        );


        dialog.showAndWait();
    }


    // =========================================================
    // ERREUR MOT DE PASSE
    // =========================================================

    private void afficherErreurMotDePasse(
            String message
    ) {

        MaterialDialog.error("Modification impossible", message);
    }


    // =========================================================
    // FORMAT MONÉTAIRE
    // =========================================================

    private String formatMoney(
            double value
    ) {

        return String.format(
                "%,.0f FCFA",
                value
        );
    }
}
