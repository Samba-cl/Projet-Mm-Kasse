package com.edumanage.ui;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.util.Duration;

import java.util.List;

/**
 * Boîtes de dialogue de l'application, dans le style Angular Material :
 * fond assombri, carte blanche arrondie avec ombre, animation d'ouverture,
 * boutons arrondis alignés à droite. Échap ou un clic à l'extérieur annule.
 *
 * Remplace les {@code javafx.scene.control.Alert} standards.
 */
public final class MaterialDialog {

    /** Variante visuelle : symbole et couleurs de la pastille / du bouton principal. */
    public enum Kind {
        INFO("i", "#5b3fa8", "#ede7f9"),
        SUCCESS("✓", "#1e7e34", "#e3f4e8"),
        WARNING("!", "#b26a00", "#fff3dc"),
        ERROR("✕", "#c62828", "#fde8e8"),
        CONFIRM("?", "#5b3fa8", "#ede7f9");

        final String symbol;
        final String color;
        final String background;

        Kind(String symbol, String color, String background) {
            this.symbol = symbol;
            this.color = color;
            this.background = background;
        }
    }

    private static final String PRIMARY = "#5b3fa8";
    private static final String DANGER = "#c62828";
    private static final String TEXT_BUTTON_HOVER = "#efe9fb";

    private MaterialDialog() {}

    // =================================================================
    // RACCOURCIS
    // =================================================================

    public static void info(String title, String message) {
        builder(Kind.INFO, title).message(message).show();
    }

    public static void success(String title, String message) {
        builder(Kind.SUCCESS, title).message(message).show();
    }

    public static void warning(String title, String message) {
        builder(Kind.WARNING, title).message(message).show();
    }

    public static void error(String title, String message) {
        builder(Kind.ERROR, title)
                .message(message == null || message.isBlank()
                        ? "Une erreur inattendue est survenue." : message)
                .show();
    }

    /** Confirmation simple (« Confirmer » / « Annuler »). */
    public static boolean confirm(String title, String message) {
        return builder(Kind.CONFIRM, title).message(message).ok("Confirmer").cancel("Annuler").show();
    }

    /** Confirmation d'une action destructive (bouton principal rouge). */
    public static boolean confirmDanger(String title, String message, String okText) {
        return builder(Kind.WARNING, title).message(message).ok(okText).cancel("Annuler").danger().show();
    }

    /** Confirmation avec une liste d'éléments concernés et une note. */
    static boolean confirm(Window owner, String symbol, String title, String message,
                           List<String> items, String note, String okText) {
        return builder(Kind.CONFIRM, title).owner(owner).symbol(symbol).message(message)
                .items(items).note(note).ok(okText).cancel("Annuler").show();
    }

    /** Information avec un symbole personnalisé. */
    static void info(Window owner, String symbol, String title, String message) {
        builder(Kind.INFO, title).owner(owner).symbol(symbol).message(message).show();
    }

    public static Builder builder(Kind kind, String title) {
        return new Builder(kind, title);
    }

    // =================================================================
    // CONSTRUCTEUR
    // =================================================================

    public static final class Builder {
        private final Kind kind;
        private final String title;
        private Window owner;
        private String symbol;
        private String message;
        private List<String> items = List.of();
        private String note;
        private Node content;
        private String okText = "OK";
        private String cancelText;
        private String extraText;
        private Runnable extraAction;
        private boolean danger;

        private Builder(Kind kind, String title) {
            this.kind = kind;
            this.title = title;
        }

        public Builder owner(Window owner) { this.owner = owner; return this; }
        public Builder symbol(String symbol) { this.symbol = symbol; return this; }
        public Builder message(String message) { this.message = message; return this; }
        public Builder items(List<String> items) { this.items = items == null ? List.of() : items; return this; }
        public Builder note(String note) { this.note = note; return this; }
        public Builder content(Node content) { this.content = content; return this; }
        public Builder ok(String text) { this.okText = text; return this; }
        public Builder cancel(String text) { this.cancelText = text; return this; }
        public Builder danger() { this.danger = true; return this; }

        /** Bouton annexe, à gauche, qui exécute une action sans fermer la fenêtre. */
        public Builder extra(String text, Runnable action) {
            this.extraText = text;
            this.extraAction = action;
            return this;
        }

        /** Affiche la fenêtre et attend. Renvoie true si le bouton principal a été choisi. */
        public boolean show() {
            return MaterialDialog.show(this);
        }
    }

    // =================================================================
    // AFFICHAGE
    // =================================================================

    private static boolean show(Builder b) {
        boolean[] result = {false};
        Window owner = b.owner != null ? b.owner : activeWindow();

        Stage dialog = new Stage(StageStyle.TRANSPARENT);
        if (owner != null) {
            dialog.initOwner(owner);
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.setX(owner.getX());
            dialog.setY(owner.getY());
            dialog.setWidth(owner.getWidth());
            dialog.setHeight(owner.getHeight());
        } else {
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setWidth(720);
            dialog.setHeight(520);
        }
        dialog.setTitle(b.title);

        // En-tête : pastille d'icône + titre
        Label icon = new Label(b.symbol != null ? b.symbol : b.kind.symbol);
        icon.setMinSize(44, 44);
        icon.setMaxSize(44, 44);
        icon.setAlignment(Pos.CENTER);
        icon.setStyle("-fx-background-color:" + b.kind.background + ";-fx-background-radius:22;"
                + "-fx-text-fill:" + b.kind.color + ";-fx-font-size:20px;-fx-font-weight:bold;");

        Label titleLabel = new Label(b.title);
        titleLabel.setWrapText(true);
        titleLabel.setStyle("-fx-font-size:20px;-fx-font-weight:bold;-fx-text-fill:#1d1b20;");

        HBox header = new HBox(14, icon, titleLabel);
        header.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(16, header);

        if (b.message != null && !b.message.isBlank()) {
            Label messageLabel = new Label(b.message);
            messageLabel.setWrapText(true);
            messageLabel.setStyle("-fx-font-size:14px;-fx-text-fill:#49454f;-fx-line-spacing:2;");
            card.getChildren().add(messageLabel);
        }

        // Éléments concernés, sous forme de lignes arrondies
        if (!b.items.isEmpty()) {
            VBox list = new VBox(8);
            for (String item : b.items) {
                Label dot = new Label("●");
                dot.setStyle("-fx-text-fill:" + b.kind.color + ";-fx-font-size:9px;");
                Label text = new Label(item);
                text.setWrapText(true);
                text.setStyle("-fx-font-size:14px;-fx-text-fill:#1d1b20;");
                HBox row = new HBox(10, dot, text);
                row.setAlignment(Pos.CENTER_LEFT);
                row.setStyle("-fx-background-color:#f6f2fd;-fx-background-radius:10;-fx-padding:10 14;");
                list.getChildren().add(row);
            }
            card.getChildren().add(list);
        }

        if (b.content != null) {
            card.getChildren().add(b.content);
        }

        if (b.note != null && !b.note.isBlank()) {
            Label noteLabel = new Label(b.note);
            noteLabel.setWrapText(true);
            noteLabel.setStyle("-fx-font-size:13px;-fx-text-fill:#6b6577;");
            card.getChildren().add(noteLabel);
        }

        // Actions : bouton annexe à gauche, Annuler / OK à droite
        HBox actions = new HBox(8);
        actions.setAlignment(Pos.CENTER_RIGHT);

        if (b.extraText != null) {
            Button extra = new Button(b.extraText);
            styleText(extra);
            extra.setOnAction(e -> {
                if (b.extraAction != null) b.extraAction.run();
            });
            actions.getChildren().add(extra);
        }

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        actions.getChildren().add(spacer);

        if (b.cancelText != null) {
            Button cancel = new Button(b.cancelText);
            styleText(cancel);
            cancel.setCancelButton(true);
            cancel.setOnAction(e -> dialog.close());
            actions.getChildren().add(cancel);
        }

        Button ok = new Button(b.okText);
        styleFilled(ok, b.danger ? DANGER : (b.kind == Kind.ERROR ? DANGER : PRIMARY));
        ok.setDefaultButton(true);
        ok.setOnAction(e -> {
            result[0] = true;
            dialog.close();
        });
        actions.getChildren().add(ok);

        VBox.setMargin(actions, new Insets(6, 0, 0, 0));
        card.getChildren().add(actions);

        card.setPadding(new Insets(24, 24, 18, 24));
        card.setMaxWidth(b.content != null ? 560 : 480);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        card.setStyle("-fx-background-color:white;-fx-background-radius:18;");
        card.setEffect(new DropShadow(32, 0, 10, Color.rgb(30, 15, 70, 0.30)));

        // Fond assombri sur toute la fenêtre parente
        StackPane backdrop = new StackPane(card);
        backdrop.setPadding(new Insets(16));
        backdrop.setStyle("-fx-background-color:rgba(20,12,45,0.40);");
        backdrop.setOnMouseClicked(e -> {
            if (e.getTarget() == backdrop) dialog.close();
        });

        Scene scene = new Scene(backdrop);
        scene.setFill(Color.TRANSPARENT);
        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) dialog.close();
        });
        dialog.setScene(scene);

        // Animation d'ouverture (fondu + léger zoom)
        backdrop.setOpacity(0);
        card.setScaleX(0.92);
        card.setScaleY(0.92);
        FadeTransition fade = new FadeTransition(Duration.millis(160), backdrop);
        fade.setToValue(1);
        ScaleTransition zoom = new ScaleTransition(Duration.millis(180), card);
        zoom.setToX(1);
        zoom.setToY(1);
        dialog.setOnShown(e -> {
            new ParallelTransition(fade, zoom).play();
            ok.requestFocus();
        });

        dialog.showAndWait();
        return result[0];
    }

    /** Fenêtre active de l'application (celle qui a le focus, sinon la première affichée). */
    private static Window activeWindow() {
        Window fallback = null;
        for (Window w : Window.getWindows()) {
            if (!w.isShowing()) continue;
            if (w.isFocused()) return w;
            if (fallback == null) fallback = w;
        }
        return fallback;
    }

    private static void styleFilled(Button button, String color) {
        String base = "-fx-text-fill:white;-fx-font-size:14px;-fx-font-weight:bold;"
                + "-fx-padding:9 22;-fx-background-radius:20;-fx-cursor:hand;";
        button.setStyle("-fx-background-color:" + color + ";" + base);
        button.setOnMouseEntered(e -> button.setStyle("-fx-background-color:" + color + ";-fx-opacity:0.88;" + base));
        button.setOnMouseExited(e -> button.setStyle("-fx-background-color:" + color + ";" + base));
    }

    /** Bouton texte au style Material, pour les actions placées dans un contenu personnalisé. */
    public static Button textButton(String text, Runnable action) {
        Button button = new Button(text);
        styleText(button);
        button.setOnAction(e -> action.run());
        return button;
    }

    private static void styleText(Button button) {
        String base = "-fx-text-fill:" + PRIMARY + ";-fx-font-size:14px;-fx-font-weight:bold;"
                + "-fx-padding:9 18;-fx-background-radius:20;-fx-cursor:hand;";
        button.setStyle("-fx-background-color:transparent;" + base);
        button.setOnMouseEntered(e -> button.setStyle("-fx-background-color:" + TEXT_BUTTON_HOVER + ";" + base));
        button.setOnMouseExited(e -> button.setStyle("-fx-background-color:transparent;" + base));
    }
}
