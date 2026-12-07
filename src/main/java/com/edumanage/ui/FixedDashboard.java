package com.edumanage.ui;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.event.EventHandler;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.util.function.Supplier;

/** Cadre permanent des espaces de travail avec un tiroir de navigation. */
final class FixedDashboard {
    private final BorderPane root = new BorderPane();
    private Button activeSection;

    Parent build(HBox toolbar, VBox menu, Button home) {
        return build(toolbar, menu, home, null, null);
    }

    /** Variante avec navigation vers les cohortes et le détail d'une cohorte (espace gestionnaire). */
    Parent build(HBox toolbar, VBox menu, Button home, Runnable cohorts,
                 java.util.function.Consumer<com.edumanage.model.Cohort> cohortDetails) {
        root.setTop(toolbar);
        root.setLeft(menu);
        DashboardTheme.install(root, false);
        installDrawer(toolbar, menu);
        DashboardNavigation.registerWorkspace(root, home::fire, cohorts, cohortDetails);
        home.fire();
        return root;
    }

    /** Racine du cadre (pour y ajouter une feuille de style ou une classe). */
    BorderPane root() {
        return root;
    }

    /** Affiche une vue dans la zone de contenu en marquant la rubrique du menu comme active. */
    void display(Button section, Parent view) {
        ActionButtons.hideBackButtons(view);
        ActionButtons.styleAll(view);
        root.setCenter(view);
        if (activeSection != null) activeSection.getStyleClass().remove("edumanage-nav-current");
        activeSection = section;
        section.getStyleClass().add("edumanage-nav-current");
    }

    private void installDrawer(HBox toolbar, VBox menu) {
        double expandedWidth = menu.getPrefWidth();
        var drawerWidth = new SimpleDoubleProperty(expandedWidth);
        StackPane drawer = new StackPane(menu);
        drawer.getStyleClass().add("edumanage-drawer");
        drawer.setMinHeight(0);
        drawer.minWidthProperty().bind(drawerWidth);
        drawer.prefWidthProperty().bind(drawerWidth);
        drawer.maxWidthProperty().bind(drawerWidth);
        drawer.visibleProperty().bind(drawerWidth.greaterThan(0));
        StackPane.setAlignment(menu, Pos.TOP_LEFT);
        menu.translateXProperty().bind(drawerWidth.subtract(expandedWidth));

        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(drawer.widthProperty());
        clip.heightProperty().bind(drawer.heightProperty());
        drawer.setClip(clip);

        ToggleButton toggle = new ToggleButton("☰");
        toggle.getStyleClass().add("edumanage-drawer-toggle");
        toggle.setSelected(true);
        Tooltip tooltip = new Tooltip();
        tooltip.textProperty().bind(Bindings.when(toggle.selectedProperty())
                .then("Fermer le menu de navigation").otherwise("Ouvrir le menu de navigation"));
        toggle.setTooltip(tooltip);
        toggle.accessibleTextProperty().bind(tooltip.textProperty());
        drawer.mouseTransparentProperty().bind(toggle.selectedProperty().not());

        Timeline animation = new Timeline();
        toggle.selectedProperty().addListener((obs, previous, open) -> {
            if (!open) toggle.requestFocus();
            double currentWidth = drawerWidth.get();
            animation.stop();
            animation.getKeyFrames().setAll(new KeyFrame(Duration.ZERO, new KeyValue(drawerWidth, currentWidth)),
                    new KeyFrame(Duration.millis(190),
                            new KeyValue(drawerWidth, open ? expandedWidth : 0, Interpolator.EASE_BOTH)));
            animation.playFromStart();
        });
        EventHandler<KeyEvent> closeOnEscape = event -> {
            if (event.getCode() == KeyCode.ESCAPE && toggle.isSelected()) {
                toggle.setSelected(false);
                event.consume();
            }
        };
        drawer.addEventHandler(KeyEvent.KEY_PRESSED, closeOnEscape);
        toggle.addEventHandler(KeyEvent.KEY_PRESSED, closeOnEscape);

        toolbar.getChildren().add(0, toggle);
        root.setLeft(drawer);
    }

    Button section(String text, Supplier<? extends Parent> buildContent) {
        Button button = menuButton(text);
        button.setOnAction(event -> display(button, buildContent.get()));
        return button;
    }

    static Button menuButton(String text) {
        Button button = new Button(text);
        button.setAlignment(Pos.CENTER_LEFT);
        return button;
    }
}
