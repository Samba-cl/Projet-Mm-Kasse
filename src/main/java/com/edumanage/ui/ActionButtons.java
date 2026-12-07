package com.edumanage.ui;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TitledPane;

import java.util.Locale;

/**
 * Style commun des boutons d'action des pages (celui de la page Apprenants) :
 * boutons « pilule » arrondis, aux couleurs de l'application.
 *
 *  - PRIMARY : violet plein, texte blanc (Ajouter, Créer, Enregistrer, Envoyer…)
 *  - EDIT    : texte violet sur fond violet clair (Modifier, Réinitialiser…)
 *  - DANGER  : texte rouge sur fond rose clair (Supprimer, Désactiver, Déconnexion)
 *  - NEUTRAL : texte violet sur fond blanc (Retour, Rechercher, Générer, Ouvrir…)
 *
 * {@link #styleAll(Node)} parcourt une page et habille automatiquement ses boutons
 * selon leur libellé ; il est appelé à l'affichage de chaque page.
 */
public final class ActionButtons {

    public enum Kind { PRIMARY, EDIT, DANGER, NEUTRAL }

    private static final String STYLED = "edumanage.action.styled";

    private ActionButtons() {}

    public static Button primary(Button b) { return apply(b, Kind.PRIMARY); }
    public static Button edit(Button b) { return apply(b, Kind.EDIT); }
    public static Button danger(Button b) { return apply(b, Kind.DANGER); }
    public static Button neutral(Button b) { return apply(b, Kind.NEUTRAL); }

    /** Applique le style demandé au bouton (et le marque pour ne pas le ré-habiller). */
    public static Button apply(Button button, Kind kind) {
        String text;
        String background;
        String hover;
        String border;
        switch (kind) {
            case PRIMARY -> { text = "white"; background = "#5b3fa8"; hover = "#4a3290"; border = "#5b3fa8"; }
            case EDIT -> { text = "#5b3fa8"; background = "#ede7f9"; hover = "#ddd2f5"; border = "#5b3fa833"; }
            case DANGER -> { text = "#c62828"; background = "#fde8e8"; hover = "#fbd3d3"; border = "#c6282833"; }
            default -> { text = "#5b3fa8"; background = "white"; hover = "#f4f0fb"; border = "#d9cff0"; }
        }
        String base = "-fx-text-fill:" + text + ";-fx-font-size:13px;-fx-font-weight:bold;"
                + "-fx-padding:8 18;-fx-background-radius:20;-fx-border-radius:20;"
                + "-fx-border-color:" + border + ";-fx-cursor:hand;";
        button.setStyle("-fx-background-color:" + background + ";" + base);
        button.setOnMouseEntered(e -> button.setStyle("-fx-background-color:" + hover + ";" + base));
        button.setOnMouseExited(e -> button.setStyle("-fx-background-color:" + background + ";" + base));
        button.setText(cleanText(button.getText()));
        button.getProperties().put(STYLED, kind);
        return button;
    }

    /** Habille tous les boutons d'action d'une page selon leur libellé. */
    public static void styleAll(Node node) {
        forEachButton(node, button -> {
            if (shouldStyle(button)) apply(button, kindOf(button.getText()));
        });
    }

    /**
     * Masque les boutons « ← Retour au tableau de bord » (et équivalents) d'une page :
     * dans un espace avec menu fixe, on revient au tableau de bord par le menu.
     * Les retours internes (« ← Retour aux cohortes », « Retour à l'accueil ») sont conservés.
     */
    public static void hideBackButtons(Node node) {
        forEachButton(node, button -> {
            String t = button.getText() == null ? "" : button.getText().strip().toLowerCase(Locale.FRENCH);
            // Uniquement les vrais retours (« ← Retour… », « ← Tableau de bord », « ← Dashboard… ») :
            // les autres flèches, comme « ← Semaine précédente », restent visibles.
            if (!t.startsWith("←")) return;
            boolean retour = t.contains("retour") || t.contains("tableau de bord") || t.contains("dashboard");
            if (!retour || t.contains("cohorte") || t.contains("accueil")) return;
            button.setVisible(false);
            button.setManaged(false);
        });
    }

    private static void forEachButton(Node node, java.util.function.Consumer<Button> action) {
        if (node == null) return;
        if (node instanceof Button button) {
            action.accept(button);
            return;
        }
        if (node instanceof ScrollPane scroll) {
            forEachButton(scroll.getContent(), action);
        } else if (node instanceof TabPane tabs) {
            for (Tab tab : tabs.getTabs()) forEachButton(tab.getContent(), action);
        } else if (node instanceof TitledPane titled) {
            forEachButton(titled.getContent(), action);
        } else if (node instanceof SplitPane split) {
            for (Node item : split.getItems()) forEachButton(item, action);
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) forEachButton(child, action);
        }
    }

    private static boolean shouldStyle(Button button) {
        if (button.getProperties().containsKey(STYLED)) return false;
        if (button.getText() == null || button.getText().isBlank()) return false;
        if (button.getGraphic() != null) return false;
        for (String style : button.getStyleClass()) {
            // Cartes d'accès rapide, menu latéral, boutons des formulaires et de l'espace formateur.
            if (style.startsWith("edumanage-") || style.startsWith("internal-form")
                    || style.startsWith("trainer-")) {
                return false;
            }
        }
        return true;
    }

    static Kind kindOf(String label) {
        String t = cleanText(label).toLowerCase(Locale.FRENCH)
                .replaceAll("^[^\\p{L}+＋]+", "");
        if (t.startsWith("+") || t.startsWith("＋") || t.startsWith("ajouter") || t.startsWith("créer")
                || t.startsWith("enregistrer") || t.startsWith("envoyer") || t.startsWith("valider")) {
            return Kind.PRIMARY;
        }
        if (t.startsWith("supprimer") || t.startsWith("désactiver") || t.startsWith("déconnexion")
                || t.startsWith("rejeter")) {
            return Kind.DANGER;
        }
        if (t.startsWith("modifier") || t.startsWith("réinitialiser") || t.startsWith("éditer")) {
            return Kind.EDIT;
        }
        return Kind.NEUTRAL;
    }

    /**
     * Remplace les icônes qui s'affichent en carré vide sous Windows (🗑, ✏, 🧾…)
     * par des symboles lisibles, ou les retire.
     */
    static String cleanText(String text) {
        if (text == null) return "";
        String t = text.replace("🗑", "✕").replace("✏️", "✎").replace("✏", "✎");
        StringBuilder sb = new StringBuilder();
        t.codePoints().forEach(cp -> {
            // Les emojis hors du plan de base (🧾, 🔒, 🔑, 💳…) ne sont pas rendus par la police.
            if (cp <= 0xFFFF && cp != 0xFE0F) sb.appendCodePoint(cp);
        });
        return sb.toString().strip().replaceAll("^\\s+", "");
    }
}
