package com.edumanage.ui;

import com.edumanage.dao.TrainerDAO;
import com.edumanage.model.Trainer;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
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

public class TrainerView {

    private final Stage stage;
    private final User user;
    private final TrainerDAO dao = new TrainerDAO();

    private final TableView<Trainer> table = new TableView<>();
    private final TextField search = new TextField();

    private final Button add = ActionButtons.primary(new Button("+  Ajouter un formateur"));
    private final Button edit = ActionButtons.edit(new Button("✎  Modifier"));
    private final Button delete = ActionButtons.danger(new Button("✕  Supprimer"));

    public TrainerView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        VBox root = new VBox(12);
        root.setPadding(new Insets(15));
        root.setStyle("-fx-background-color: #f5f7fb;");

        // En-tête
        Label title = new Label("Gestion des formateurs");
        title.setStyle(
            "-fx-font-size: 24px;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: #172033;"
        );
        // Le retour au tableau de bord se fait par le menu fixe à gauche.
        HBox header = new HBox(15, title);
        header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        header.setPadding(new Insets(0, 0, 5, 0));

        // Barre de recherche et actions
        search.setPromptText("Rechercher par nom, prénom, email ou spécialité...");
        HBox toolbar = new HBox(10, search, add, edit, delete);
        toolbar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        toolbar.setPadding(new Insets(5, 0, 5, 0));
        HBox.setHgrow(search, Priority.ALWAYS);

        // Colonnes du tableau
        table.getColumns().addAll(
            col("Nom", Trainer::nom),
            col("Prénom", Trainer::prenom),
            col("Email", Trainer::email),
            col("Téléphone", Trainer::telephone),
            col("Spécialité", t -> t.specialite() == null ? "" : t.specialite())
        );

        table.setColumnResizePolicy(
            TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS
        );
        table.setPlaceholder(
            new Label("Aucun formateur enregistré")
        );

        // Actions
        search.textProperty().addListener(
            (observable, oldValue, newValue) -> load()
        );

        add.setOnAction(e -> openForm(null));
        edit.setOnAction(e -> editSelected());
        delete.setOnAction(e -> deleteSelected());

        table.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                editSelected();
            }
        });

        load();

        root.getChildren().addAll(header, toolbar, table);
        VBox.setVgrow(table, Priority.ALWAYS);

        return root;
    }

    private TableColumn<Trainer, String> col(
            String title,
            java.util.function.Function<Trainer, String> getter) {

        TableColumn<Trainer, String> column =
            new TableColumn<>(title);

        column.setCellValueFactory(cell ->
            new javafx.beans.property.SimpleStringProperty(
                getter.apply(cell.getValue())
            )
        );

        return column;
    }

    private void load() {
        try {
            table.setItems(
                FXCollections.observableArrayList(
                    dao.search(search.getText())
                )
            );
        } catch (Exception ex) {
            Alerts.error(
                "Formateurs",
                ex.getMessage() == null
                    ? "Impossible de charger les formateurs."
                    : ex.getMessage()
            );
        }
    }

    private void openForm(Trainer old) {
        Dialog<ButtonType> dialog = InternalFormLayout.dialog(stage);

        dialog.setTitle(
            old == null
                ? "Ajouter un formateur"
                : "Modifier un formateur"
        );

        ButtonType save = new ButtonType(
            "Enregistrer",
            ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane()
            .getButtonTypes()
            .addAll(save, ButtonType.CANCEL);

        // Champs
        TextField nom = new TextField();
        TextField prenom = new TextField();
        TextField email = new TextField();
        TextField telephone = new TextField();
        TextField specialite = new TextField();

        nom.setPromptText("Nom");
        prenom.setPromptText("Prénom");
        email.setPromptText("exemple@email.com");
        telephone.setPromptText("Téléphone");
        specialite.setPromptText("Ex. : Développement Java, Réseaux...");

        // Préremplir en cas de modification
        if (old != null) {
            nom.setText(old.nom());
            prenom.setText(old.prenom());
            email.setText(old.email());
            telephone.setText(old.telephone());
            specialite.setText(old.specialite() == null ? "" : old.specialite());
        }

        // Formulaire
        GridPane form = InternalFormLayout.grid();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(15));

        form.addRow(0, new Label("Nom *"), nom);
        form.addRow(1, new Label("Prénom *"), prenom);
        form.addRow(2, new Label("Email *"), email);
        form.addRow(3, new Label("Téléphone *"), telephone);
        form.addRow(4, new Label("Spécialité"), specialite);

        if (old == null) {
            Label information = new Label(
                "Mot de passe par défaut : formateur2026 " +
                "(envoyé au formateur par e-mail avec son identifiant)."
            );
            information.setWrapText(true);
            form.add(information, 0, 5, 2, 1);
        } else {
            Label information = new Label(
                "Le mot de passe du compte existant reste inchangé."
            );
            information.setWrapText(true);
            form.add(information, 0, 5, 2, 1);
        }

        dialog.getDialogPane().setContent(form);

        // Validation avant fermeture du formulaire
        Node saveButton = dialog.getDialogPane()
            .lookupButton(save);

        saveButton.addEventFilter(
            javafx.event.ActionEvent.ACTION,
            event -> {
                String n = nom.getText().trim();
                String p = prenom.getText().trim();
                String em = email.getText().trim();
                String tel = telephone.getText().trim();
                String spec = specialite.getText().trim();

                if (spec.length() > 120) {
                    Alerts.error(
                        "Validation",
                        "La spécialité ne doit pas dépasser 120 caractères."
                    );
                    event.consume();
                    return;
                }

                if (n.isEmpty()
                        || p.isEmpty()
                        || em.isEmpty()
                        || tel.isEmpty()) {

                    Alerts.error(
                        "Validation",
                        "Tous les champs marqués * sont obligatoires."
                    );
                    event.consume();
                    return;
                }

                if (!em.matches(
                        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {

                    Alerts.error(
                        "Validation",
                        "Veuillez saisir une adresse email valide."
                    );
                    event.consume();
                    return;
                }

                if (tel.length() < 8) {
                    Alerts.error(
                        "Validation",
                        "Le numéro de téléphone doit contenir " +
                        "au moins 8 caractères."
                    );
                    event.consume();
                    return;
                }

                try {
                    Trainer trainer = new Trainer(
                        old == null ? 0 : old.id(),
                        n,
                        p,
                        em,
                        tel,
                        spec
                    );

                    if (old == null) {
                        // Crée la fiche et le compte FORMATEUR.
                        String motDePasse = dao.createWithAccount(trainer);
                        EnvoiIdentifiants.envoyer(p, n, em,
                            "Formateur", motDePasse, "créé");
                    } else {
                        // Modifie la fiche existante.
                        dao.save(trainer);
                    }

                } catch (
                    java.sql.SQLIntegrityConstraintViolationException ex
                ) {
                    Alerts.error(
                        "Validation",
                        "Cet email est déjà utilisé. " +
                        "Vérifiez qu'aucun compte ne l'utilise."
                    );
                    event.consume();

                } catch (Exception ex) {
                    Alerts.error(
                        "Formateur",
                        ex.getMessage() == null
                            ? "Une erreur est survenue lors de l'enregistrement."
                            : ex.getMessage()
                    );
                    event.consume();
                }
            }
        );

        dialog.showAndWait();
        load();
    }

    private void editSelected() {
        Trainer trainer =
            table.getSelectionModel().getSelectedItem();

        if (trainer == null) {
            Alerts.info(
                "Formateur",
                "Sélectionnez un formateur."
            );
            return;
        }

        openForm(trainer);
    }

    private void deleteSelected() {
        Trainer trainer =
            table.getSelectionModel().getSelectedItem();

        if (trainer == null) {
            Alerts.info(
                "Formateur",
                "Sélectionnez un formateur."
            );
            return;
        }

        if (!Alerts.confirm(
                "Suppression",
                "Supprimer « " + trainer.prenom() + " " +
                trainer.nom() + " » ?")) {
            return;
        }

        try {
            dao.delete(trainer.id());
            load();

            Alerts.info(
                "Formateur",
                "Formateur supprimé."
            );

        } catch (
            java.sql.SQLIntegrityConstraintViolationException ex
        ) {
            Alerts.error(
                "Suppression",
                "Ce formateur est responsable d'une ou plusieurs " +
                "cohortes. Modifiez d'abord les cohortes concernées."
            );

        } catch (Exception ex) {
            Alerts.error(
                "Suppression",
                ex.getMessage() == null
                    ? "Impossible de supprimer ce formateur."
                    : ex.getMessage()
            );
        }
    }
}