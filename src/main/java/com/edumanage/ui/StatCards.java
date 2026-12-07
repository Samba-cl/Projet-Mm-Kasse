package com.edumanage.ui;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.Locale;

/**
 * Cartes de statistiques communes à toute l'application (modèle de la page Candidatures) :
 * carte blanche arrondie, barre de couleur à gauche, libellé en petites majuscules
 * et grand chiffre en gras.
 */
public final class StatCards {

    /** Couleurs d'accent, utilisées dans cet ordre par défaut. */
    public static final String VIOLET = "#5141ad";
    public static final String ORANGE = "#ea580c";
    public static final String VERT = "#16a34a";
    public static final String ROUGE = "#dc2626";
    public static final String BLEU = "#2563eb";
    public static final String ROSE = "#db2777";

    private static final String[] PALETTE = {VIOLET, ORANGE, VERT, ROUGE, BLEU, ROSE};

    private StatCards() {}

    /** Couleur d'accent n° index (cycle dans la palette). */
    public static String accent(int index) {
        return PALETTE[Math.floorMod(index, PALETTE.length)];
    }

    /**
     * Icône d'accès rapide : symbole dans une pastille arrondie teintée de la couleur d'accent.
     * La couleur du symbole est explicite (sinon le thème l'affiche en blanc, invisible).
     */
    public static Label iconBadge(String symbol, String accent) {
        Label icon = new Label(symbol);
        icon.setMinSize(46, 46);
        icon.setMaxSize(46, 46);
        icon.setAlignment(javafx.geometry.Pos.CENTER);
        icon.setStyle("-fx-font-family:'Segoe UI Symbol','Segoe UI Emoji',sans-serif;"
                + "-fx-font-size:20px;"
                + "-fx-text-fill:" + accent + ";"
                + "-fx-background-color:" + accent + "1f;"
                + "-fx-background-radius:14;");
        return icon;
    }

    /** Carte avec une valeur fixe. */
    public static VBox card(String title, String value, String accent) {
        return card(title, new Label(value), accent);
    }

    /** Carte dont la valeur est un Label mis à jour ailleurs (son style est appliqué ici). */
    public static VBox card(String title, Label value, String accent) {
        Label caption = new Label(title.toUpperCase(Locale.FRENCH));
        caption.setWrapText(true);
        caption.setStyle("-fx-text-fill:#5d566d;-fx-font-size:10px;-fx-font-weight:bold;");

        value.setStyle("-fx-text-fill:#211b34;-fx-font-size:25px;-fx-font-weight:bold;");

        VBox card = new VBox(8, caption, value);
        card.setPadding(new Insets(16));
        card.setMinWidth(0);
        card.setPrefWidth(1);
        card.setMinHeight(88);
        card.getStyleClass().add("internal-list-card");
        card.setStyle("-fx-background-radius:16;-fx-border-radius:16;-fx-border-width:1 1 1 4;"
                + "-fx-border-color:#ddd7e9 #ddd7e9 #ddd7e9 " + accent + ";");
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }
}
