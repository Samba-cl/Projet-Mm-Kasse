package com.edumanage.ui;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

import java.util.IdentityHashMap;
import java.util.Map;

/** Habillage commun et menu latéral rétractable pour tous les tableaux de bord. */
public final class DashboardTheme {
    private DashboardTheme() {}

    public static void install(BorderPane root) {
        install(root, true);
    }

    static void install(BorderPane root, boolean collapsibleSidebar) {
        root.getStyleClass().add("edumanage-root");
        root.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                var css = DashboardTheme.class.getResource("/styles/edumanage.css");
                if (css != null && !newScene.getStylesheets().contains(css.toExternalForm())) {
                    newScene.getStylesheets().add(css.toExternalForm());
                }
            }
        });
        if (root.getTop() != null) {
            root.getTop().getStyleClass().add("edumanage-toolbar");
        }
        // Boutons d'action des pages : style « pilule » commun (voir ActionButtons).
        ActionButtons.styleAll(root.getTop());
        ActionButtons.styleAll(root.getCenter());
        ActionButtons.styleAll(root.getBottom());

        Node left = root.getLeft();
        if (!(left instanceof VBox sidebar) || Boolean.TRUE.equals(sidebar.getProperties().get("edumanage.sidebar.installed"))) return;

        sidebar.getProperties().put("edumanage.sidebar.installed", true);
        sidebar.setPrefWidth(232);
        sidebar.setMinWidth(232);
        sidebar.setMaxWidth(232);
        sidebar.getStyleClass().add("edumanage-sidebar");

        Map<Button, String> labels = new IdentityHashMap<>();
        for (Node child : sidebar.getChildren()) {
            if (child instanceof Button button) {
                labels.put(button, button.getText() == null ? "" : button.getText());
                button.setMaxWidth(Double.MAX_VALUE);
                button.setPrefHeight(42);
                button.getStyleClass().add("edumanage-nav-button");
                button.setTooltip(new javafx.scene.control.Tooltip(labels.get(button)));
            }
        }

        Label heading = sidebar.getChildren().stream()
                .filter(Label.class::isInstance).map(Label.class::cast).findFirst().orElse(null);
        if (heading != null) {
            heading.getStyleClass().add("edumanage-nav-title");
        }
        if (!collapsibleSidebar) return;

        Button toggle = new Button("☰   Réduire le menu");
        toggle.setAlignment(Pos.CENTER_LEFT);
        toggle.setMaxWidth(Double.MAX_VALUE);
        toggle.setPrefHeight(40);
        toggle.getStyleClass().add("edumanage-nav-toggle");
        toggle.setAccessibleText("Réduire le menu");
        toggle.setOnAction(event -> {
            boolean collapsed = sidebar.getPrefWidth() > 100;
            double width = collapsed ? 76 : 232;
            sidebar.setPrefWidth(width);
            sidebar.setMinWidth(width);
            sidebar.setMaxWidth(width);
            toggle.setText(collapsed ? "☰" : "☰   Réduire le menu");
            toggle.setAccessibleText(collapsed ? "Agrandir le menu" : "Réduire le menu");
            toggle.setAlignment(collapsed ? Pos.CENTER : Pos.CENTER_LEFT);
            if (heading != null) heading.setVisible(!collapsed);
            if (heading != null) heading.setManaged(!collapsed);
            labels.forEach((button, fullText) -> {
                if (collapsed) {
                    String compact = compactLabel(fullText);
                    button.setText(compact);
                    button.setAlignment(Pos.CENTER);
                } else {
                    button.setText(fullText);
                    button.setAlignment(Pos.CENTER_LEFT);
                }
            });
        });
        sidebar.getChildren().add(0, toggle);

    }

    private static String compactLabel(String text) {
        if (text == null || text.isBlank()) return "•";
        String value = text.trim();
        int spaces = value.indexOf("   ");
        if (spaces > 0) return value.substring(0, spaces).trim();
        int firstSpace = value.indexOf(' ');
        return firstSpace > 0 ? value.substring(0, firstSpace) : value.substring(0, Math.min(2, value.length()));
    }
}
