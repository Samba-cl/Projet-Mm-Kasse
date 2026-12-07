package com.edumanage.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;

/**
 * Champ mot de passe avec un œil à droite : un clic affiche le texte saisi,
 * un second clic le masque à nouveau.
 */
final class PasswordReveal {
    private PasswordReveal() {
    }

    static final String ICONE_OEIL =
            "M12 4.5C7 4.5 2.73 7.61 1 12c1.73 4.39 6 7.5 11 7.5s9.27-3.11 11-7.5c-1.73-4.39-6-7.5-11-7.5z"
            + "M12 17c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5zm0-8c-1.66 0-3 1.34-3 3s1.34 3 3 3 "
            + "3-1.34 3-3-1.34-3-3-3z";
    static final String ICONE_OEIL_BARRE =
            "M12 7c2.76 0 5 2.24 5 5 0 .65-.13 1.26-.36 1.83l2.92 2.92c1.51-1.26 2.7-2.89 3.43-4.75"
            + "-1.73-4.39-6-7.5-11-7.5-1.4 0-2.74.25-3.98.7l2.16 2.16C10.74 7.13 11.35 7 12 7z"
            + "M2 4.27l2.28 2.28.46.46C3.08 8.3 1.78 10.02 1 12c1.73 4.39 6 7.5 11 7.5 1.55 0 3.03-.3 "
            + "4.38-.84l.42.42L19.73 22 21 20.73 3.27 3 2 4.27z"
            + "M7.53 9.8l1.55 1.55c-.05.21-.08.43-.08.65 0 1.66 1.34 3 3 3 .22 0 .44-.03.65-.08l1.55 1.55"
            + "c-.67.33-1.41.53-2.2.53-2.76 0-5-2.24-5-5 0-.79.2-1.53.53-2.2z"
            + "m4.31-.78l3.15 3.15.02-.16c0-1.66-1.34-3-3-3l-.17.01z";

    /**
     * Version pour les fenêtres internes (styles en ligne, sans feuille CSS dédiée).
     * Le champ retourné remplace le PasswordField dans la mise en page ;
     * le PasswordField d'origine reste la source du texte saisi.
     */
    static StackPane wrap(PasswordField password) {
        String padding = "-fx-padding: 7 40 7 11;";
        TextField visible = companion(password);
        password.setStyle(password.getStyle() + padding);
        visible.setStyle(visible.getStyle() + padding);

        SVGPath icone = new SVGPath();
        icone.setContent(ICONE_OEIL);
        icone.setScaleX(0.8);
        icone.setScaleY(0.8);
        icone.setStyle("-fx-fill:#5d566d;");

        Button oeil = toggle(password, visible, icone);
        String repos = "-fx-background-color:transparent;-fx-background-radius:14;-fx-padding:3;-fx-cursor:hand;";
        oeil.setStyle(repos);
        oeil.setOnMouseEntered(e -> {
            oeil.setStyle(repos + "-fx-background-color:#ece6fa;");
            icone.setStyle("-fx-fill:#5141ad;");
        });
        oeil.setOnMouseExited(e -> {
            oeil.setStyle(repos);
            icone.setStyle("-fx-fill:#5d566d;");
        });

        StackPane zone = new StackPane(password, visible, oeil);
        StackPane.setAlignment(oeil, Pos.CENTER_RIGHT);
        StackPane.setMargin(oeil, new Insets(0, 6, 0, 0));
        zone.setMaxWidth(Double.MAX_VALUE);
        return zone;
    }

    /** Champ texte qui partage le contenu du mot de passe, masqué au départ. */
    static TextField companion(PasswordField password) {
        TextField visible = new TextField();
        visible.textProperty().bindBidirectional(password.textProperty());
        visible.promptTextProperty().bind(password.promptTextProperty());
        visible.prefWidthProperty().bind(password.prefWidthProperty());
        visible.setMaxWidth(Double.MAX_VALUE);
        password.setMaxWidth(Double.MAX_VALUE);
        visible.setVisible(false);
        visible.setManaged(false);
        return visible;
    }

    /** Bouton œil qui bascule entre le champ masqué et le champ visible. */
    static Button toggle(PasswordField password, TextField visible, SVGPath icone) {
        Button oeil = new Button();
        oeil.setGraphic(icone);
        oeil.setFocusTraversable(false);
        oeil.setTooltip(new Tooltip("Afficher le mot de passe"));
        oeil.setOnAction(event -> {
            boolean afficher = !visible.isVisible();
            TextField cible = afficher ? visible : password;
            TextField autre = afficher ? password : visible;

            cible.setVisible(true);
            cible.setManaged(true);
            autre.setVisible(false);
            autre.setManaged(false);

            icone.setContent(afficher ? ICONE_OEIL_BARRE : ICONE_OEIL);
            oeil.getTooltip().setText(afficher ? "Masquer le mot de passe" : "Afficher le mot de passe");

            cible.requestFocus();
            cible.positionCaret(cible.getText() == null ? 0 : cible.getText().length());
        });
        return oeil;
    }
}
