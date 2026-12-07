package com.edumanage.ui;

import com.edumanage.model.User;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class FormateurLayout {
    static final String STYLESHEET = FormateurLayout.class.getResource("/styles/formateur.css").toExternalForm();
    static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRENCH);

    private FormateurLayout() {}

    static VBox page(String title, String subtitle) {
        VBox page = new VBox(16, hero(title, subtitle));
        page.getStyleClass().add("trainer-page");
        return page;
    }

    static VBox hero(String title, String subtitle) {
        VBox hero = new VBox(6, label(title, "trainer-title"), label(subtitle, "trainer-subtitle"));
        hero.getStyleClass().add("trainer-hero");
        return hero;
    }

    static Parent view(Stage stage, User user, VBox page) {
        ScrollPane scroll = scroll(page);
        if (DashboardNavigation.hasWorkspace(stage)) return scroll;

        Button back = button("← Tableau de bord", () -> DashboardNavigation.showHome(stage, user));
        HBox toolbar = new HBox(16, label(AppBrand.NAME, "trainer-brand"), back);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.getStyleClass().add("trainer-standalone");
        toolbar.getStylesheets().add(STYLESHEET);
        BorderPane root = new BorderPane(scroll);
        root.setTop(toolbar);
        return root;
    }

    static ScrollPane scroll(VBox page) {
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("trainer-scroll");
        scroll.getStylesheets().add(STYLESHEET);
        return scroll;
    }

    static VBox listPage(String title, String subtitle, TextField search, Label count, VBox cards, Runnable refresh) {
        VBox page = page(title, subtitle);
        search.setAccessibleText(search.getPromptText());
        HBox.setHgrow(search, Priority.ALWAYS);
        HBox toolbar = new HBox(10, search);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        count.getStyleClass().add("trainer-count");
        VBox filters = new VBox(10, toolbar, count);
        filters.getStyleClass().add("trainer-filters");
        page.getChildren().addAll(filters, cards);
        return page;
    }

    static HBox listCard(String symbol, String title, String subtitle, String detail) {
        Label icon = label(symbol, "trainer-icon");
        VBox text = new VBox(4, label(title, "trainer-section-title"), label(subtitle, "trainer-caption"));
        text.setMinWidth(0);
        HBox.setHgrow(text, Priority.ALWAYS);
        Label badge = label(detail, "trainer-badge");
        badge.setMinWidth(Region.USE_PREF_SIZE);
        HBox card = new HBox(14, icon, text, badge);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("trainer-list-card");
        return card;
    }

    static VBox panel(Node... nodes) {
        VBox panel = new VBox(12, nodes);
        panel.getStyleClass().add("trainer-panel");
        return panel;
    }

    static Label empty(String message) {
        Label label = label(message, "trainer-empty");
        label.setMaxWidth(Double.MAX_VALUE);
        return label;
    }

    static Button button(String text, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add("internal-form-secondary");
        button.setOnAction(event -> action.run());
        return button;
    }

    static Label label(String text, String style) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add(style);
        return label;
    }
}
