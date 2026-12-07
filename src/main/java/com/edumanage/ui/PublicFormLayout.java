package com.edumanage.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Control;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;

final class PublicFormLayout {
    private PublicFormLayout() {
    }

    static Parent page(Stage stage, VBox card) {
        BorderPane page = embedded(card);
        Label mark = label("E", "form-brand-mark");
        mark.setAlignment(Pos.CENTER);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button back = new Button("←  Retour à l’accueil");
        back.getStyleClass().add("form-back");
        back.setOnAction(event -> showHome(stage));

        HBox header = new HBox(12, mark, label(AppBrand.NAME, "form-brand-name"), spacer, back);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("form-toolbar");
        header.setMaxWidth(1280);
        StackPane toolbar = new StackPane(header);
        toolbar.getStyleClass().add("form-toolbar-band");

        page.setTop(toolbar);
        return page;
    }

    /** Affiche la page d'accueil publique. */
    static void showHome(Stage stage) {
        stage.getScene().setRoot(new PublicHomeView(stage).build());
        stage.setTitle(AppBrand.NAME + " - Centre de formation");
    }

    static BorderPane embedded(VBox card) {
        Region photo = new Region();
        photo.getStyleClass().add("form-photo");
        photo.setMouseTransparent(true);

        Region gradient = new Region();
        gradient.getStyleClass().add("form-gradient");
        gradient.setMouseTransparent(true);

        StackPane body = new StackPane(photo, gradient, card);
        body.getStyleClass().add("form-body");
        photo.maxWidthProperty().bind(body.widthProperty().multiply(0.64));
        StackPane.setAlignment(photo, Pos.CENTER_LEFT);
        StackPane.setMargin(card, new Insets(20, 38, 20, 38));

        ScrollPane scroll = new ScrollPane(body);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("form-scroll");

        BorderPane page = new BorderPane(scroll);
        page.getStyleClass().add("public-form");
        page.getStylesheets().add(PublicFormLayout.class.getResource("/styles/public-form.css").toExternalForm());
        return page;
    }

    static VBox card(double width, String title, String description) {
        VBox heading = new VBox(6, label(title, "form-title"), label(description, "form-description"));
        VBox card = new VBox(20, heading);
        card.setMaxSize(width, Region.USE_PREF_SIZE);
        card.getStyleClass().add("form-card");
        return card;
    }

    static VBox field(String name, Control input) {
        Label caption = label(name, "form-caption");
        caption.setLabelFor(input);
        input.setMaxWidth(Double.MAX_VALUE);
        input.getStyleClass().add("form-input");
        return new VBox(6, caption, input);
    }

    /**
     * Champ mot de passe avec un œil à droite : un clic affiche le texte saisi,
     * un second clic le masque à nouveau.
     */
    static VBox passwordField(String name, PasswordField password) {
        TextField visible = PasswordReveal.companion(password);
        for (Control input : new Control[]{password, visible}) {
            input.getStyleClass().addAll("form-input", "form-password-input");
        }

        SVGPath icone = new SVGPath();
        icone.setContent(PasswordReveal.ICONE_OEIL);
        icone.getStyleClass().add("form-eye-icon");

        Button oeil = PasswordReveal.toggle(password, visible, icone);
        oeil.getStyleClass().add("form-eye");

        StackPane zone = new StackPane(password, visible, oeil);
        StackPane.setAlignment(oeil, Pos.CENTER_RIGHT);
        StackPane.setMargin(oeil, new Insets(0, 8, 0, 0));

        Label caption = label(name, "form-caption");
        caption.setLabelFor(password);
        return new VBox(6, caption, zone);
    }

    static Hyperlink link(String text) {
        Hyperlink link = new Hyperlink(text);
        link.getStyleClass().add("form-link");
        return link;
    }

    static Button submit(String text) {
        Button button = new Button(text);
        button.setMaxWidth(Double.MAX_VALUE);
        button.getStyleClass().add("form-submit");
        return button;
    }

    static Label label(String text, String styleClass) {
        Label label = new Label(text);
        label.getStyleClass().add(styleClass);
        label.setWrapText(true);
        label.setMinHeight(Region.USE_PREF_SIZE);
        return label;
    }
}
