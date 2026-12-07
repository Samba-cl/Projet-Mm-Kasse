
package com.edumanage.ui;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import com.edumanage.config.Database;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/** Tableau de bord de l'apprenant connecté. */
public class ApprenantDashboardView {

    private final Stage stage;
    private final FixedDashboard workspace = new FixedDashboard();
    private final Label account = new Label();
    private User user;

    public ApprenantDashboardView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    // Construit le tableau de bord
    public Parent build() {
        Button home = workspace.section("📊   Tableau de bord", this::content);
        return workspace.build(topBar(), sidebar(home), home);
    }

    // Barre supérieure
    private HBox topBar() {
        HBox bar = new HBox(15);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(14, 25, 14, 25));

        Label logo = new Label(AppBrand.NAME);
        logo.setStyle("-fx-font-size:22px;-fx-font-weight:bold;-fx-text-fill:#5141ad;");

        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);

        updateAccountLabel();

        Button logout = new Button("Déconnexion");
        logout.setOnAction(e ->
            stage.setScene(new Scene(new LoginView(stage).build(), 1000, 650))
        );

        bar.getChildren().addAll(logo, space, account, logout);
        return bar;
    }

    // Menu de navigation

    private VBox sidebar(Button dashboard) {
        VBox side = new VBox(8);
        side.setPadding(new Insets(20, 12, 20, 12));
        side.setPrefWidth(220);

        Label title = new Label("MENU APPRENANT");


        Button courses = workspace.section("📚   Mes cours", () -> new StudentCoursesView(stage, user).build());
        Button schedule = workspace.section("🗓   Emploi du temps", () -> new StudentScheduleView(stage, user).build());
        Button notes = workspace.section("📝   Mes notes", () -> new StudentGradesView(stage, user).build());
        Button absences = workspace.section("📋   Mes absences", () -> new StudentAbsencesView(stage, user).build());
        Button transcript = FixedDashboard.menuButton("📄   Télécharger mon relevé");
        Button receipt = FixedDashboard.menuButton("💰   Télécharger mon reçu");
        Button certificat = FixedDashboard.menuButton("🎓   Télécharger mon certificat");
        certificat.setOnAction(e -> telechargerCertificat());
        Button password = FixedDashboard.menuButton("🔒   Changement Mot de passe");

        transcript.setOnAction(e -> notes.fire());
        receipt.setOnAction(e -> telechargerRecu());
        password.setOnAction(e -> openPasswordDialog());

        // Trait de séparation entre les rubriques et « Changement Mot de passe ».
        Separator separator = new Separator();
        separator.setStyle("-fx-background-color:#ddd7e9;");

        side.getChildren().addAll(
            title, dashboard, courses, schedule,
            notes, absences, transcript, receipt, certificat, separator, password
        );

        return side;
    }

    // Contenu principal
    private Parent content() {
        VBox content = new VBox(20);
        content.setPadding(new Insets(28, 32, 32, 32));

        HBox welcome = new HBox(15);
        welcome.setAlignment(Pos.CENTER_LEFT);
        welcome.setPadding(new Insets(15));
        welcome.getStyleClass().add("edumanage-welcome");

        Label message = new Label(
            "Bonjour, " + user.username() +
            "\nRetrouvez ici votre profil et votre emploi du temps."
        );
        message.setStyle("-fx-text-fill:white;-fx-font-size:15px;");

        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);

        Label date = new Label(
            LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        );
        date.setStyle("-fx-text-fill:white;-fx-font-weight:bold;");

        welcome.getChildren().addAll(message, space, date);

        Label title = new Label("Mon espace");
        title.setStyle("-fx-font-size:20px;-fx-font-weight:bold;-fx-text-fill:#211b34;");

        content.getChildren().addAll(
            welcome,
            title,
            profileSummary()
        );

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color:transparent;-fx-background:transparent;");
        return scroll;
    }

    // Deux blocs : profil à gauche et emploi du temps à droite
    private HBox profileSummary() {

        VBox personal = new VBox(8);
        personal.setPadding(new Insets(18));
        personal.setPrefWidth(440);
        personal.getStyleClass().add("edumanage-card");

        Label personalTitle = new Label("À propos de moi");
        personalTitle.setStyle("-fx-font-size:20px;-fx-font-weight:bold;-fx-text-fill:#211b34;");
        personal.getChildren().add(personalTitle);

                // Carte de droite : fond gris clair (comme le fond de l'appli), les cours seront en cartes blanches dedans
        VBox schedule = new VBox(12);
        schedule.setPadding(new Insets(18));
        schedule.setPrefWidth(520);
        schedule.getStyleClass().add("edumanage-card");

        // Titre de la carte (avec une petite icône)
        Label scheduleTitle = new Label("🗓 Emploi du temps du jour");
        scheduleTitle.setStyle("-fx-font-size:20px;-fx-font-weight:bold;-fx-text-fill:#211b34;");

        // Espace flexible qui pousse la date vers la droite
        Region titleSpace = new Region();
        HBox.setHgrow(titleSpace, Priority.ALWAYS);

        // Date du jour, par exemple "29 sept. 2026"
        Label scheduleDate = new Label(
            LocalDate.now().format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRENCH))
        );
        scheduleDate.setStyle("-fx-font-size:14px;-fx-text-fill:#5d566d;");

        // Ligne d'en-tête : titre à gauche, date à droite
        HBox scheduleHeader = new HBox(scheduleTitle, titleSpace, scheduleDate);
        scheduleHeader.setAlignment(Pos.CENTER_LEFT);

        schedule.getChildren().add(scheduleHeader);

        // Recherche de l'apprenant
        String sql =
            "SELECT s.matricule,s.prenom,s.nom,s.telephone,s.email," +
            "s.cohort_id,f.nom AS formation " +
            "FROM apprenants s " +
            "JOIN cohortes c ON c.id=s.cohort_id " +
            "JOIN formations f ON f.id=c.formation_id " +
            "WHERE s.email=? LIMIT 1";

        try (
            var c = Database.getConnection();
            PreparedStatement p = c.prepareStatement(sql)
        ) {
            p.setString(1, user.username());

            try (ResultSet r = p.executeQuery()) {
                if (r.next()) {

                    // Informations personnelles
                    personal.getChildren().addAll(
                        profileLine("Matricule", r.getString("matricule")),
                        profileLine(
                            "Prénom et Nom",
                            r.getString("prenom") + " " + r.getString("nom")
                        ),
                        profileLine("Régime", "Régime normal"),
                        profileLine("Téléphone", r.getString("telephone")),
                        profileLine("Email", r.getString("email"))
                    );

                    // Formation
                    personal.getChildren().add(new Separator());

                    Label formation = new Label("Ma formation");
                    formation.setStyle("-fx-font-size:16px;-fx-font-weight:bold;-fx-text-fill:#211b34;");

                    personal.getChildren().addAll(
                        formation,
                        profileLine("Formation", r.getString("formation"))
                    );

                    // Emploi du temps de la cohorte
                    loadSchedule(schedule, r.getInt("cohort_id"));
                }
            }

        } catch (Exception e) {
            personal.getChildren().add(new Label("Profil indisponible."));
            schedule.getChildren().add(new Label("Emploi du temps indisponible."));
        }

        return new HBox(18, personal, schedule);
    }

   
         // Charge uniquement les sessions d'AUJOURD'HUI et les affiche en cartes colorées
    private void loadSchedule(VBox schedule, int cohortId) {

        // Requête SQL : sessions de la cohorte dont la date est celle du jour
        String sql =
            "SELECT s.heure_debut,s.heure_fin,s.sujet," +
            "m.nom AS matiere," +
            "CONCAT(COALESCE(t.prenom,''),' ',COALESCE(t.nom,'')) AS formateur " +
            "FROM seances s " +
            "LEFT JOIN matieres m ON m.id=s.matiere_id " +
            "LEFT JOIN formateurs t ON t.id=s.formateur_id " +
            "WHERE s.cohort_id=? AND s.date_session=CURRENT_DATE " +
            "ORDER BY s.heure_debut";

        // Couleurs de la barre à gauche (bleu, bleu foncé, bleu clair : celles de l'appli)
        String[] barColors  = {"#5141ad", "#211b34", "#a692e0"};
        // Couleurs de fond de la pastille d'horaire
        String[] pillColors = {"#e9e1ff", "#ddd7e9", "#f5f0fc"};
        // Couleurs du texte de la pastille
        String[] pillText   = {"#5141ad", "#211b34", "#5141ad"};

        try (
            var c = Database.getConnection();                  // ouvre la connexion MySQL
            PreparedStatement p = c.prepareStatement(sql)      // prépare la requête
        ) {
            // Remplace le ? par l'identifiant de la cohorte
            p.setInt(1, cohortId);

            try (ResultSet r = p.executeQuery()) {

                // Compteur : sert à choisir la couleur de chaque carte (et à savoir s'il y a des cours)
                int index = 0;

                while (r.next()) {

                    // Nom de la matière : celui de la table matieres, sinon celui saisi dans "sujet"
                    String matiere = r.getString("matiere");
                    if (matiere == null || matiere.isBlank()) {
                        matiere = r.getString("sujet");
                    }
                    if (matiere == null || matiere.isBlank()) {
                        matiere = "Cours";
                    }

                    // Nom du formateur (trim() enlève les espaces inutiles)
                    String formateur = r.getString("formateur").trim();
                    if (formateur.isEmpty()) {
                        formateur = "non défini";
                    }

                    // Choix des couleurs : on tourne dans les tableaux avec le reste de la division
                    int k = index % barColors.length;

                    // Barre colorée à gauche de la carte
                    Region bar = new Region();
                    bar.setMinWidth(5);
                    bar.setPrefWidth(5);
                    bar.setStyle("-fx-background-color:" + barColors[k] + ";-fx-background-radius:3px;");

                    // Nom de la matière (en gras)
                    Label titre = new Label(matiere);
                    titre.setWrapText(true);
                    titre.setStyle("-fx-font-size:15px;-fx-font-weight:bold;-fx-text-fill:#211b34;");

                    // Formateur (en gris, plus petit)
                    Label sousTitre = new Label("Formateur : " + formateur);
                    sousTitre.setStyle("-fx-font-size:12px;-fx-text-fill:#5d566d;");

                    // Les deux textes l'un sous l'autre
                    VBox textes = new VBox(4, titre, sousTitre);

                    // Pastille d'horaire, par exemple "08h — 10h"
                    Label pastille = new Label(
                        formatHeure(r.getTime("heure_debut").toLocalTime()) +
                        " — " +
                        formatHeure(r.getTime("heure_fin").toLocalTime())
                    );
                    pastille.setStyle(
                        "-fx-background-color:" + pillColors[k] + ";" +
                        "-fx-text-fill:" + pillText[k] + ";" +
                        "-fx-font-weight:bold;-fx-padding:6 14 6 14;" +
                        "-fx-background-radius:20px;"
                    );

                    // Espace flexible : pousse la pastille tout à droite
                    Region espace = new Region();
                    HBox.setHgrow(espace, Priority.ALWAYS);

                    // Carte blanche : textes à gauche, pastille à droite
                    HBox carte = new HBox(12, textes, espace, pastille);
                    carte.setAlignment(Pos.CENTER_LEFT);
                    carte.setPadding(new Insets(14));
                    carte.getStyleClass().add("internal-list-card");

                    // Ligne complète : barre colorée + carte (la carte prend toute la largeur restante)
                    HBox ligne = new HBox(8, bar, carte);
                    HBox.setHgrow(carte, Priority.ALWAYS);

                    // Ajoute la ligne dans la carte de droite
                    schedule.getChildren().add(ligne);

                    index++;
                }

                // Si aucun cours aujourd'hui, on affiche un message
                if (index == 0) {
                    Label vide = new Label("Aucun cours aujourd'hui.");
                    vide.setStyle("-fx-text-fill:#5d566d;");
                    schedule.getChildren().add(vide);
                }
            }

        } catch (Exception e) {
            // En cas d'erreur (base indisponible, etc.)
            schedule.getChildren().add(
                new Label("Impossible de charger l'emploi du temps.")
            );
        }
    }

    // =========================================================
    // REÇU DE PAIEMENT (même document que celui du comptable)
    // =========================================================

    /** Paiement de l'apprenant pouvant donner lieu à un reçu. */
    private record PaiementRecu(int id, String type, double montantDu, double montantPaye,
                                java.time.LocalDateTime date, String mode, String comptable) {
        String libelle(java.text.NumberFormat money) {
            String quand = date == null ? "" : " du " + date.toLocalDate()
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            return ("INSCRIPTION".equals(type) ? "Frais d'inscription" : "Frais de scolarité")
                    + quand + " — " + money.format(montantPaye) + " FCFA";
        }
    }

    private void telechargerRecu() {
        java.text.NumberFormat money = java.text.NumberFormat.getNumberInstance(Locale.FRANCE);
        money.setMaximumFractionDigits(0);

        com.edumanage.model.Student student;
        java.util.List<PaiementRecu> paiements = new java.util.ArrayList<>();
        try {
            student = new com.edumanage.dao.StudentDAO().findByEmail(user.username());
            if (student == null) {
                MaterialDialog.error("Reçu de paiement", "Votre profil apprenant est introuvable.");
                return;
            }

            // Paiements enregistrés (inscription et scolarité), avec le comptable qui les a validés.
            String sql = """
                SELECT p.id, p.type_paiement, p.montant_du, p.montant_paye, p.date_paiement, p.mode_paiement,
                       a.montant_a_payer,
                       TRIM(CONCAT(COALESCE(u.prenom, ''), ' ', COALESCE(u.nom, ''))) AS comptable
                FROM paiements p
                JOIN apprenants a ON a.id = p.student_id
                LEFT JOIN utilisateurs u ON u.id = p.enregistre_par
                WHERE p.student_id = ?
                  AND p.type_paiement IN ('INSCRIPTION', 'SCOLARITE')
                  AND p.montant_paye > 0
                ORDER BY p.date_paiement DESC, p.id DESC
                """;
            try (var c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setInt(1, student.id());
                try (ResultSet r = ps.executeQuery()) {
                    while (r.next()) {
                        String type = r.getString("type_paiement");
                        // Pour l'inscription, le montant dû est celui fixé lors de la validation.
                        double du = r.getObject("montant_du") != null
                                ? r.getDouble("montant_du") : r.getDouble("montant_a_payer");
                        java.sql.Timestamp ts = r.getTimestamp("date_paiement");
                        paiements.add(new PaiementRecu(r.getInt("id"), type, du, r.getDouble("montant_paye"),
                                ts == null ? null : ts.toLocalDateTime(),
                                r.getString("mode_paiement"), r.getString("comptable")));
                    }
                }
            }
        } catch (Exception ex) {
            MaterialDialog.error("Reçu de paiement", ex.getMessage());
            return;
        }

        if (paiements.isEmpty()) {
            MaterialDialog.info("Aucun reçu disponible",
                    "Aucun paiement n'a encore été enregistré pour votre compte.");
            return;
        }

        // Un seul paiement : reçu direct. Plusieurs : l'apprenant choisit lequel.
        PaiementRecu choisi = paiements.get(0);
        if (paiements.size() > 1) {
            javafx.scene.control.ListView<PaiementRecu> liste =
                    new javafx.scene.control.ListView<>(javafx.collections.FXCollections.observableArrayList(paiements));
            liste.setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
                @Override
                protected void updateItem(PaiementRecu p, boolean empty) {
                    super.updateItem(p, empty);
                    setText(empty || p == null ? null : p.libelle(money));
                }
            });
            liste.getSelectionModel().selectFirst();
            liste.setPrefHeight(220);
            boolean ok = MaterialDialog.builder(MaterialDialog.Kind.INFO, "Télécharger mon reçu")
                    .message("Choisissez le paiement dont vous voulez le reçu.")
                    .content(liste)
                    .ok("Télécharger")
                    .cancel("Annuler")
                    .show();
            if (!ok || liste.getSelectionModel().getSelectedItem() == null) return;
            choisi = liste.getSelectionModel().getSelectedItem();
        }

        javafx.stage.FileChooser chooser = new javafx.stage.FileChooser();
        chooser.setTitle("Enregistrer mon reçu de paiement");
        chooser.setInitialFileName("Recu_" + student.matricule() + "_" + choisi.id() + ".pdf");
        chooser.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("Fichier PDF", "*.pdf"));
        java.io.File file = chooser.showSaveDialog(stage);
        if (file == null) return;

        boolean solde = choisi.montantPaye() >= choisi.montantDu();
        String comptable = choisi.comptable() == null || choisi.comptable().isBlank()
                ? "Service comptabilité" : choisi.comptable();
        try {
            com.edumanage.service.ReceiptPdfService.generate(file, new com.edumanage.service.ReceiptPdfService.Recu(
                    String.valueOf(choisi.id()),
                    student.matricule(),
                    student.nom(),
                    student.prenom(),
                    "INSCRIPTION".equals(choisi.type()) ? "Frais d'inscription" : "Frais de scolarité",
                    choisi.date() == null ? "" : choisi.date().toLocalDate().toString(),
                    choisi.montantDu(),
                    choisi.montantPaye(),
                    choisi.mode(),
                    solde ? "PAYÉ" : "PARTIEL",
                    comptable));
            MaterialDialog.success("Reçu téléchargé", "Votre reçu a été enregistré :\n" + file.getAbsolutePath());
        } catch (Exception ex) {
            MaterialDialog.error("Reçu de paiement", "Impossible de générer le reçu : " + ex.getMessage());
        }
    }

    // =========================================================
    // CERTIFICAT
    // =========================================================

    /**
     * Téléchargement du certificat : formation achevée, au plus 8 h d'absence
     * non justifiées, et certificat délivré par le service pédagogique.
     */
    private void telechargerCertificat() {
        try {
            com.edumanage.model.Student student = new com.edumanage.dao.StudentDAO().findByEmail(user.username());
            if (student == null) {
                MaterialDialog.error("Certificat", "Votre profil apprenant est introuvable.");
                return;
            }
            com.edumanage.dao.CertificateDAO certificateDAO = new com.edumanage.dao.CertificateDAO();

            java.util.List<String> raisons = certificateDAO.conditionsNonRemplies(student.id());
            if (!raisons.isEmpty()) {
                MaterialDialog.builder(MaterialDialog.Kind.WARNING, "Certificat pas encore disponible")
                        .message("Votre certificat ne peut pas encore être délivré :")
                        .items(raisons)
                        .note("Le certificat est délivré une fois la formation achevée, avec au plus 8 h d'absence "
                                + "non justifiées. Les absences dont la justification est acceptée ne sont pas comptées.")
                        .show();
                return;
            }

            com.edumanage.model.Certificate certificate = certificateDAO.findByStudent(student.id());
            if (certificate == null) {
                MaterialDialog.info("Certificat en préparation",
                        "Vous remplissez les conditions, mais votre certificat n'a pas encore été délivré "
                                + "par le service pédagogique. Réessayez prochainement.");
                return;
            }

            javafx.stage.FileChooser chooser = new javafx.stage.FileChooser();
            chooser.setTitle("Enregistrer mon certificat");
            chooser.setInitialFileName("Certificat_" + student.matricule() + ".pdf");
            chooser.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("PDF", "*.pdf"));
            java.io.File file = chooser.showSaveDialog(stage);
            if (file == null) return;

            com.edumanage.service.CertificatePdfService.generate(certificate, file.toPath());
            MaterialDialog.success("Certificat téléchargé", "Votre certificat a été enregistré :\n" + file.getAbsolutePath());
        } catch (Exception ex) {
            MaterialDialog.error("Certificat", ex.getMessage());
        }
    }

    // Transforme une heure en texte court : 08:00 -> "08h", 10:30 -> "10h30"
    private String formatHeure(LocalTime t) {
        if (t.getMinute() == 0) {
            return String.format("%02dh", t.getHour());
        }
        return String.format("%02dh%02d", t.getHour(), t.getMinute());
    }
    // Affiche une information du profil
    private VBox profileLine(String title, String value) {
        Label key = new Label(title);
        key.setStyle("-fx-font-size:11px;-fx-font-weight:bold;-fx-text-fill:#5d566d;");

        Label data = new Label(
            value == null || value.isBlank() ? "-" : value
        );
        data.setWrapText(true);
        // Couleur explicite : sans elle, la valeur s'affichait en blanc sur la carte blanche.
        data.setStyle("-fx-font-size:14px;-fx-text-fill:#211b34;");

        return new VBox(
            3,
            key,
            data
        );
    }

    private void updateAccountLabel() {
        account.setText(user.username() + " • " + user.role());
    }

    // Modification de l'adresse email
    private void openEmailDialog() {
        Dialog<ButtonType> dialog = InternalFormLayout.dialog(stage);
        dialog.setTitle("Modifier mon adresse email");
        dialog.getDialogPane().getButtonTypes().addAll(
            ButtonType.OK, ButtonType.CANCEL
        );

        TextField email = new TextField(user.username());

        GridPane form = InternalFormLayout.grid();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(15));
        form.addRow(0, new Label("Nouvelle adresse"), email);

        dialog.getDialogPane().setContent(form);

        Button ok = (Button) dialog.getDialogPane()
            .lookupButton(ButtonType.OK);

        ok.addEventFilter(
            javafx.event.ActionEvent.ACTION,
            event -> {
                try {
                    String updatedEmail =
                        new com.edumanage.dao.AuthDAO().changeEmail(
                            user.id(),
                            email.getText().trim()
                        );

                    Alerts.info(
                        "Adresse email",
                        "Votre adresse email a été modifiée."
                    );

                    user = new User(user.id(), updatedEmail, user.nom(), user.prenom(), user.genre(),
                            updatedEmail, user.telephone(), user.role());
                    updateAccountLabel();
                    DashboardNavigation.showHome(stage, user);

                } catch (Exception ex) {
                    Alerts.error("Adresse email", ex.getMessage());
                    event.consume();
                }
            }
        );

        dialog.showAndWait();
    }

    // Modification du mot de passe
    private void openPasswordDialog() {
        Dialog<ButtonType> dialog = InternalFormLayout.dialog(stage);
        dialog.setTitle("Modifier mon mot de passe");
        dialog.getDialogPane().getButtonTypes().addAll(
            ButtonType.OK, ButtonType.CANCEL
        );

        PasswordField current = new PasswordField();
        PasswordField next = new PasswordField();
        PasswordField confirm = new PasswordField();

        GridPane form = InternalFormLayout.grid();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(15));

        form.addRow(0, new Label("Mot de passe actuel"), PasswordReveal.wrap(current));
        form.addRow(1, new Label("Nouveau mot de passe"), PasswordReveal.wrap(next));
        form.addRow(2, new Label("Confirmation"), PasswordReveal.wrap(confirm));

        dialog.getDialogPane().setContent(form);

        Button ok = (Button) dialog.getDialogPane()
            .lookupButton(ButtonType.OK);

        ok.addEventFilter(
            javafx.event.ActionEvent.ACTION,
            event -> {

                if (current.getText().isBlank() ||
                    next.getText().isBlank()) {

                    Alerts.error(
                        "Mot de passe",
                        "Tous les champs sont obligatoires."
                    );

                    event.consume();
                    return;
                }

                if (!next.getText().equals(confirm.getText())) {
                    Alerts.error(
                        "Mot de passe",
                        "La confirmation ne correspond pas."
                    );

                    event.consume();
                    return;
                }

                try {
                    new com.edumanage.dao.AuthDAO().changePassword(
                        user.id(),
                        current.getText(),
                        next.getText()
                    );

                    Alerts.info(
                        "Mot de passe",
                        "Votre mot de passe a bien été modifié."
                    );

                } catch (Exception ex) {
                    Alerts.error(
                        "Mot de passe",
                        ex.getMessage()
                    );
                    event.consume();
                }
            }
        );

        dialog.showAndWait();
    }
}

