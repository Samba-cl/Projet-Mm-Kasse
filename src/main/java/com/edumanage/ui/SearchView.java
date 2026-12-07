package com.edumanage.ui;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import com.edumanage.config.Database;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Recherche globale d'EduManager.
 *
 * La recherche porte sur les données réellement présentes dans la base :
 * apprenants, formateurs, cohortes et formations.
 */
public class SearchView {
    private final Stage stage;
    private final User user;

    public SearchView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        VBox root = new VBox(12);
        root.setPadding(new Insets(15));
        root.setStyle("-fx-background-color:#f5f7fb;");

        HBox header = new HBox(10);
        Button back = new Button("← Retour au tableau de bord");

        back.setOnAction(event -> {
            String role = user.role() == null ? "" : user.role().trim().toUpperCase(java.util.Locale.ROOT);
            switch (role) {
                case "COMPTABLE", "FORMATEUR", "APPRENANT", "ADMIN", "ADMINISTRATEUR" ->
                        DashboardNavigation.showHome(stage, user);
                default -> Alerts.error("Navigation", "Rôle utilisateur inconnu : " + role);
            }
        });

        Label title = new Label("Recherche globale");
        title.setStyle("-fx-font-size:22px;-fx-font-weight:bold;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        header.getChildren().addAll(back, spacer, title);

        TextField q = new TextField();
        q.setPromptText("Matricule, nom, prénom, téléphone, formation, cohorte, formateur...");

        Button go = new Button("🔎 Rechercher");

        TableView<String[]> result = new TableView<>();
        result.getColumns().addAll(
                column("Type", 0),
                column("Résultat", 1),
                column("Information", 2),
                column("Formation / Cohorte", 3)
        );
        result.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        result.setPlaceholder(new Label("Aucun résultat."));

        go.setOnAction(e -> search(q.getText(), result));
        q.setOnAction(e -> search(q.getText(), result));

        HBox bar = new HBox(8, q, go);
        HBox.setHgrow(q, Priority.ALWAYS);

        Label hint = new Label(
                "Recherchez par matricule, nom, prénom, téléphone, email, formation, cohorte ou formateur.");
        hint.setStyle("-fx-text-fill:#667085;-fx-font-size:12px;");

        root.getChildren().addAll(header, bar, hint, result);
        VBox.setVgrow(result, Priority.ALWAYS);

        return root;
    }

    private TableColumn<String[], String> column(String title, int index) {
        TableColumn<String[], String> c = new TableColumn<>(title);
        c.setCellValueFactory(x ->
                new javafx.beans.property.SimpleStringProperty(x.getValue()[index]));
        return c;
    }

    private void search(String query, TableView<String[]> table) {
        try {
            var rows = FXCollections.<String[]>observableArrayList();
            String value = query == null ? "" : query.trim();
            String term = "%" + value + "%";

            try (Connection c = Database.getConnection()) {
                String sql = """
                    SELECT 'Apprenant' AS type,
                           CONCAT(s.prenom, ' ', s.nom) AS resultat,
                           CONCAT('Matricule: ', s.matricule,
                                  ' | Tél: ', s.telephone,
                                  ' | Email: ', COALESCE(s.email, '-')) AS information,
                           CONCAT(f.nom, ' / ', co.nom) AS contexte
                    FROM apprenants s
                    JOIN cohortes co ON co.id = s.cohort_id
                    JOIN formations f ON f.id = co.formation_id
                    WHERE s.matricule LIKE ?
                       OR s.nom LIKE ?
                       OR s.prenom LIKE ?
                       OR COALESCE(s.email, '') LIKE ?
                       OR s.telephone LIKE ?
                       OR co.nom LIKE ?
                       OR f.nom LIKE ?

                    UNION ALL

                    SELECT 'Formateur',
                           CONCAT(t.prenom, ' ', t.nom),
                           CONCAT('Tél: ', t.telephone,
                                  ' | Email: ', COALESCE(t.email, '-'),
                                  ' | Spécialité: ', COALESCE(t.specialite, '-')),
                           COALESCE(GROUP_CONCAT(DISTINCT co.nom ORDER BY co.nom SEPARATOR ', '), '-')
                    FROM formateurs t
                    LEFT JOIN cohortes co ON co.trainer_id = t.id
                    LEFT JOIN formations f ON f.id = co.formation_id
                    WHERE t.nom LIKE ?
                       OR t.prenom LIKE ?
                       OR COALESCE(t.email, '') LIKE ?
                       OR t.telephone LIKE ?
                       OR co.nom LIKE ?
                       OR f.nom LIKE ?
                    GROUP BY t.id, t.prenom, t.nom, t.telephone, t.email

                    UNION ALL

                    SELECT 'Cohorte',
                           co.nom,
                           CONCAT('Du ', co.date_debut, ' au ', co.date_fin,
                                  ' | Formateur: ', t.prenom, ' ', t.nom),
                           f.nom
                    FROM cohortes co
                    JOIN formations f ON f.id = co.formation_id
                    JOIN formateurs t ON t.id = co.trainer_id
                    WHERE co.nom LIKE ?
                       OR f.nom LIKE ?
                       OR t.nom LIKE ?
                       OR t.prenom LIKE ?

                    UNION ALL

                    SELECT 'Formation',
                           f.nom,
                           COALESCE(f.description, 'Aucune description'),
                           CONCAT(f.duree_heures, ' heures')
                    FROM formations f
                    WHERE f.nom LIKE ?
                       OR COALESCE(f.description, '') LIKE ?
                    ORDER BY type, resultat
                    """;

                try (PreparedStatement p = c.prepareStatement(sql)) {
                    int index = 1;

                    // 7 paramètres apprenant
                    for (int i = 0; i < 7; i++) p.setString(index++, term);
                    // 6 paramètres formateur
                    for (int i = 0; i < 6; i++) p.setString(index++, term);
                    // 4 paramètres cohorte
                    for (int i = 0; i < 4; i++) p.setString(index++, term);
                    // 2 paramètres formation
                    for (int i = 0; i < 2; i++) p.setString(index++, term);

                    try (ResultSet r = p.executeQuery()) {
                        while (r.next()) {
                            rows.add(new String[]{
                                    r.getString("type"),
                                    r.getString("resultat"),
                                    r.getString("information"),
                                    r.getString("contexte")
                            });
                        }
                    }
                }
            }

            table.setItems(rows);
        } catch (Exception ex) {
            Alerts.error("Recherche", "Impossible d'effectuer la recherche :\n" + ex.getMessage());
        }
    }
}
