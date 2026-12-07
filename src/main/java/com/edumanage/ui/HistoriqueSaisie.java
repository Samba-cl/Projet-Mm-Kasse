package com.edumanage.ui;

import javafx.geometry.Side;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.prefs.Preferences;

/**
 * Historique des saisies d'un champ texte : un clic dans le champ affiche juste en dessous
 * les valeurs déjà utilisées ; la liste se filtre pendant la frappe et un clic sur une valeur
 * la recopie dans le champ.
 *
 * Les valeurs sont mémorisées sur le poste (préférences utilisateur Java), seulement quand
 * l'écran appelle {@link #memoriser(TextField)} — par exemple après une connexion réussie.
 * Ne jamais l'utiliser pour un mot de passe.
 */
public final class HistoriqueSaisie {

    private static final String CLE = "edumanager.historiqueSaisie.cle";
    private static final int MAX_VALEURS = 8;
    private static final int LONGUEUR_MAX = 200;
    private static final String SEPARATEUR = "\n";

    private static final Preferences PREFS =
            Preferences.userRoot().node("edumanager/historique-saisie");

    private HistoriqueSaisie() {}

    /** Affiche l'historique {@code cle} sous le champ quand on clique dedans ou qu'on tape. */
    public static void activer(TextField champ, String cle) {
        champ.getProperties().put(CLE, cle);
        ContextMenu menu = new ContextMenu();
        menu.setAutoHide(true);

        champ.addEventHandler(MouseEvent.MOUSE_CLICKED, e -> afficher(champ, cle, menu));
        champ.textProperty().addListener((obs, ancien, texte) -> {
            if (champ.isFocused()) {
                afficher(champ, cle, menu);
            }
        });
        champ.focusedProperty().addListener((obs, avait, a) -> {
            if (!a) {
                menu.hide();
            }
        });
    }

    /** Ajoute la valeur actuelle du champ en tête de son historique. */
    public static void memoriser(TextField champ) {
        Object cle = champ.getProperties().get(CLE);
        String valeur = champ.getText() == null ? "" : champ.getText().trim();
        if (!(cle instanceof String c) || valeur.isEmpty()
                || valeur.length() > LONGUEUR_MAX || valeur.contains(SEPARATEUR)) {
            return;
        }
        List<String> valeurs = new ArrayList<>(lire(c));
        valeurs.removeIf(v -> v.equalsIgnoreCase(valeur));
        valeurs.add(0, valeur);
        while (valeurs.size() > MAX_VALEURS) {
            valeurs.remove(valeurs.size() - 1);
        }
        PREFS.put(nomPreference(c), String.join(SEPARATEUR, valeurs));
    }

    private static void afficher(TextField champ, String cle, ContextMenu menu) {
        if (champ.getScene() == null || champ.getScene().getWindow() == null
                || !champ.getScene().getWindow().isShowing()) {
            return;
        }
        String saisi = champ.getText() == null ? "" : champ.getText().trim();
        String filtre = saisi.toLowerCase(Locale.ROOT);
        List<MenuItem> elements = new ArrayList<>();
        for (String valeur : lire(cle)) {
            if (valeur.equalsIgnoreCase(saisi) || !valeur.toLowerCase(Locale.ROOT).contains(filtre)) {
                continue;
            }
            Label texte = new Label(valeur);
            texte.setPrefWidth(Math.max(160, champ.getWidth() - 32));
            CustomMenuItem element = new CustomMenuItem(texte, true);
            element.setOnAction(e -> {
                champ.setText(valeur);
                champ.positionCaret(valeur.length());
                menu.hide();
            });
            elements.add(element);
        }
        if (elements.isEmpty()) {
            menu.hide();
            return;
        }
        MenuItem effacer = new MenuItem("Effacer l'historique");
        effacer.setOnAction(e -> PREFS.remove(nomPreference(cle)));
        elements.add(new SeparatorMenuItem());
        elements.add(effacer);
        menu.getItems().setAll(elements);
        if (!menu.isShowing()) {
            menu.show(champ, Side.BOTTOM, 0, 0);
        }
    }

    private static List<String> lire(String cle) {
        String brut = PREFS.get(nomPreference(cle), "");
        if (brut.isEmpty()) {
            return List.of();
        }
        return Arrays.stream(brut.split(SEPARATEUR)).filter(v -> !v.isBlank()).toList();
    }

    /** Les clés de préférences sont limitées à 80 caractères. */
    private static String nomPreference(String cle) {
        return cle.length() <= 80 ? cle : "c" + Integer.toHexString(cle.hashCode());
    }
}
