package com.edumanage.ui;

import com.edumanage.dao.PaymentDAO;
import com.edumanage.dao.StudentDAO;
import com.edumanage.model.Payment;
import com.edumanage.model.Student;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Affiche l'historique financier d'un apprenant. */
public class StudentPaymentsView {
    private final Stage stage;
    private final User user;
    private final StudentDAO studentDAO = new StudentDAO();
    private final PaymentDAO paymentDAO = new PaymentDAO();
    private final TableView<Payment> table = new TableView<>();

    public StudentPaymentsView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color:#f5f7fb;");

        Button back = new Button("← Retour");
        back.setOnAction(e -> DashboardNavigation.showHome(stage, user));
        Label title = new Label("Mes paiements");
        title.setStyle("-fx-font-size:22px;-fx-font-weight:bold;");
        Label info = new Label("Consultez l'état de votre paiement et le montant restant.");
        VBox header = new VBox(8, back, title, info);
        header.setPadding(new Insets(15));
        root.setTop(header);

        table.getColumns().addAll(
                column("Montant dû", payment -> money(payment.montantDu())),
                column("Montant payé", payment -> money(payment.montantPaye())),
                column("Restant", payment -> money(payment.reste())),
                column("Date", payment -> payment.datePaiement() == null ? "-" :
                        payment.datePaiement().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))),
                column("Mode", payment -> payment.modePaiement() == null ? "-" : payment.modePaiement()),
                column("Statut", Payment::statut)
        );
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(new Label("Aucun paiement enregistré par l'administration."));
        root.setCenter(table);
        load();
        DashboardTheme.install(root);
        return root;
    }

    private TableColumn<Payment, String> column(String title,
                                                 java.util.function.Function<Payment, String> value) {
        TableColumn<Payment, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell ->
                new javafx.beans.property.SimpleStringProperty(value.apply(cell.getValue())));
        return column;
    }

    private String money(double amount) {
        return String.format(Locale.US, "%.2f", amount);
    }

    private void load() {
        try {
            Student student = studentDAO.findByEmail(user.username());
            if (student == null) throw new IllegalStateException("Votre profil apprenant est introuvable.");
            table.setItems(FXCollections.observableArrayList(paymentDAO.findByStudent(student.id())));
        } catch (Exception e) {
            Alerts.error("Mes paiements", e.getMessage());
        }
    }
}
