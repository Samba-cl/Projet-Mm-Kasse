package com.edumanage.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Appels à l'API PayTech (https://paytech.sn/api).
 *
 * Fonctionnement sans serveur : l'application crée une demande de paiement,
 * obtient un lien que le candidat ouvre pour payer, puis interroge PayTech
 * (get-status) pour savoir si le paiement a abouti.
 *
 * Configuration lue, par ordre de priorité :
 *  1. variables d'environnement ;
 *  2. fichier {@code paytech.properties} dans le dossier de lancement.
 *
 * Clés : PAYTECH_API_KEY, PAYTECH_API_SECRET (obligatoires),
 * PAYTECH_ENV (test ou prod, défaut test),
 * PAYTECH_SUCCESS_URL, PAYTECH_CANCEL_URL, PAYTECH_IPN_URL (facultatives, HTTPS).
 */
public final class PayTechService {
    private PayTechService() {}

    public record DemandePaiement(String token, String lienPaiement) {}

    public enum Etat { EN_ATTENTE, PAYE, ANNULE }

    public record StatutPaiement(Etat etat, String moyenPaiement, String reponseBrute) {}

    private static final String BASE_URL = "https://paytech.sn/api";
    private static final String CONFIG_FILE = "paytech.properties";

    /** En dessous, PayTech répond « Format de requete invalid » (vérifié : 99 refusé, 100 accepté). */
    public static final long MONTANT_MINIMUM = 100;

    /** Pages de retour hébergées par PayTech (documentées pour les intégrations sans site web). */
    private static final String PAGE_SUCCES_PAYTECH = "https://paytech.sn/mobile/success";
    private static final String PAGE_ANNULATION_PAYTECH = "https://paytech.sn/mobile/cancel";

    /** Valeurs d'état qui signifient sans ambiguïté que le paiement est encaissé. */
    private static final Set<String> ETATS_PAYES =
            Set.of("completed", "complete", "sale_complete", "paid");

    /** Valeurs d'état qui signifient que le paiement n'aboutira pas. */
    private static final Set<String> ETATS_ANNULES =
            Set.of("canceled", "cancelled", "sale_canceled", "failed",
                    "expired", "refused", "rejected");

    /** Clés JSON dans lesquelles PayTech peut indiquer l'état du paiement. */
    private static final Set<String> CLES_ETAT =
            Set.of("state", "status", "statut", "payment_status", "type_event");

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    private static Properties fileConfig;

    // ---------------------------------------------------------------- API

    public static boolean estConfigure() {
        return lookup("PAYTECH_API_KEY") != null && lookup("PAYTECH_API_SECRET") != null;
    }

    /** "test" ou "prod". En test, PayTech débite 100 à 150 FCFA quel que soit le montant. */
    public static String environnement() {
        String env = optional("PAYTECH_ENV", "test").toLowerCase(Locale.ROOT);
        return "prod".equals(env) ? "prod" : "test";
    }

    /**
     * Crée une demande de paiement et renvoie le token et le lien de paiement.
     *
     * @param refCommande référence unique de la commande (une par demande)
     */
    public static DemandePaiement demanderPaiement(
            String refCommande, String article, long montant,
            String description, int candidatureId)
            throws IOException, InterruptedException {

        if (montant <= 0) {
            throw new IllegalArgumentException("Le montant doit être supérieur à zéro.");
        }

        JsonObject custom = new JsonObject();
        custom.addProperty("candidature_id", candidatureId);

        JsonObject body = new JsonObject();
        body.addProperty("item_name", article);
        body.addProperty("item_price", montant);
        body.addProperty("currency", "XOF");
        body.addProperty("ref_command", refCommande);
        body.addProperty("command_name", description);
        body.addProperty("env", environnement());
        body.addProperty("custom_field", custom.toString());
        // PayTech exige une ipn_url (sauf IPN par défaut défini sur le compte). L'application
        // n'en a pas besoin (elle interroge get-status) : par défaut on pointe vers les pages
        // de PayTech lui-même, pour qu'aucune donnée de paiement ne parte chez un tiers.
        body.addProperty("success_url", optional("PAYTECH_SUCCESS_URL", PAGE_SUCCES_PAYTECH));
        body.addProperty("cancel_url", optional("PAYTECH_CANCEL_URL", PAGE_ANNULATION_PAYTECH));
        body.addProperty("ipn_url", optional("PAYTECH_IPN_URL", PAGE_SUCCES_PAYTECH));

        HttpRequest request = requete(BASE_URL + "/payment/request-payment")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                .build();

        JsonObject json = envoyer(request);

        if (!estSucces(json)) {
            throw new IOException("PayTech a refusé la demande : " + message(json));
        }

        String token = texte(json, "token");
        String lien = texte(json, "redirect_url");
        if (lien == null) lien = texte(json, "redirectUrl");

        if (token == null || lien == null) {
            throw new IOException("Réponse PayTech inattendue : " + json);
        }

        return new DemandePaiement(token, lien);
    }

    /** Interroge PayTech sur l'état d'un paiement à partir de son token. */
    public static StatutPaiement verifierStatut(String token)
            throws IOException, InterruptedException {

        String url = BASE_URL + "/payment/get-status?token_payment="
                + URLEncoder.encode(token, StandardCharsets.UTF_8);

        HttpRequest request = requete(url).GET().build();
        JsonObject json = envoyer(request);

        if (json.has("success") && !estSucces(json)) {
            throw new IOException("PayTech n'a pas pu donner l'état du paiement : " + message(json));
        }

        Etat etat = Etat.EN_ATTENTE;

        // Format réel de get-status (constaté sur un vrai paiement) :
        //   {"success":1,"payment":{"state":"running" | "success", "date_checkout":..., ...}}
        // "success" à la racine indique seulement que l'appel a réussi ; l'état du paiement
        // est dans payment.state.
        JsonElement payment = json.get("payment");
        String etatPaiement = payment != null && payment.isJsonObject()
                ? texte(payment.getAsJsonObject(), "state") : null;

        if (etatPaiement != null) {
            String v = etatPaiement.toLowerCase(Locale.ROOT).trim();
            if ("success".equals(v) || ETATS_PAYES.contains(v)) {
                etat = Etat.PAYE;
            } else if (ETATS_ANNULES.contains(v)) {
                etat = Etat.ANNULE;
            }
        } else {
            // Format inconnu : on ne reconnaît que des valeurs sans ambiguïté.
            for (String valeur : valeursPourCles(json, CLES_ETAT)) {
                String v = valeur.toLowerCase(Locale.ROOT).trim();
                if (ETATS_PAYES.contains(v)) {
                    etat = Etat.PAYE;
                    break;
                }
                if (ETATS_ANNULES.contains(v)) {
                    etat = Etat.ANNULE;
                }
            }
        }

        var moyens = valeursPourCles(json, Set.of("payment_method"));
        String moyen = moyens.isEmpty() ? null : moyens.get(0);

        return new StatutPaiement(etat, moyen, json.toString());
    }

    // ---------------------------------------------------------------- HTTP

    private static HttpRequest.Builder requete(String url) {
        return HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("Accept", "application/json")
                .header("API_KEY", required("PAYTECH_API_KEY"))
                .header("API_SECRET", required("PAYTECH_API_SECRET"));
    }

    private static JsonObject envoyer(HttpRequest request)
            throws IOException, InterruptedException {

        HttpResponse<String> response =
                HTTP.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        String corps = response.body() == null ? "" : response.body().trim();
        JsonElement element;
        try {
            element = JsonParser.parseString(corps);
        } catch (RuntimeException e) {
            throw new IOException("Réponse PayTech illisible (HTTP " + response.statusCode() + ") : "
                    + abreger(corps));
        }

        if (!element.isJsonObject()) {
            throw new IOException("Réponse PayTech inattendue (HTTP " + response.statusCode() + ") : "
                    + abreger(corps));
        }

        JsonObject json = element.getAsJsonObject();
        if (response.statusCode() >= 400 && !json.has("success")) {
            throw new IOException("PayTech a répondu HTTP " + response.statusCode() + " : " + message(json));
        }
        return json;
    }

    private static boolean estSucces(JsonObject json) {
        JsonElement s = json.get("success");
        if (s == null || !s.isJsonPrimitive()) return false;
        var p = s.getAsJsonPrimitive();
        if (p.isBoolean()) return p.getAsBoolean();
        if (p.isNumber()) return p.getAsInt() == 1;
        return "1".equals(p.getAsString()) || "true".equalsIgnoreCase(p.getAsString());
    }

    private static String message(JsonObject json) {
        String m = texte(json, "message");
        if (m == null) m = texte(json, "error");
        if (m == null && json.has("errors")) m = json.get("errors").toString();
        return m == null ? abreger(json.toString()) : m;
    }

    private static String texte(JsonObject json, String cle) {
        JsonElement e = json.get(cle);
        return e == null || e.isJsonNull() || !e.isJsonPrimitive() ? null : e.getAsString();
    }

    /** Toutes les valeurs texte associées à l'une des clés, à n'importe quelle profondeur. */
    private static java.util.List<String> valeursPourCles(JsonElement element, Set<String> cles) {
        java.util.List<String> out = new java.util.ArrayList<>();
        if (element == null) return out;
        if (element.isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : element.getAsJsonObject().entrySet()) {
                JsonElement v = e.getValue();
                if (cles.contains(e.getKey()) && v.isJsonPrimitive()) {
                    out.add(v.getAsString());
                } else {
                    out.addAll(valeursPourCles(v, cles));
                }
            }
        } else if (element.isJsonArray()) {
            for (JsonElement v : element.getAsJsonArray()) out.addAll(valeursPourCles(v, cles));
        }
        return out;
    }

    private static String abreger(String s) {
        return s.length() > 300 ? s.substring(0, 300) + "…" : s;
    }

    // ---------------------------------------------------------------- configuration

    private static String required(String key) {
        String value = lookup(key);
        if (value == null) {
            throw new IllegalStateException("Configuration PayTech manquante : " + key
                    + " (variable d'environnement ou fichier " + CONFIG_FILE + ")");
        }
        return value;
    }

    private static String optional(String key, String fallback) {
        String value = lookup(key);
        return value == null ? fallback : value;
    }

    private static String lookup(String key) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) value = loadFileConfig().getProperty(key);
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static synchronized Properties loadFileConfig() {
        if (fileConfig != null) return fileConfig;
        Properties props = new Properties();
        Path path = Path.of(CONFIG_FILE);
        if (Files.isRegularFile(path)) {
            try (InputStream in = Files.newInputStream(path);
                 Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                props.load(reader);
            } catch (Exception e) {
                System.err.println("Impossible de lire " + path.toAbsolutePath() + " : " + e.getMessage());
            }
        }
        fileConfig = props;
        return fileConfig;
    }
}
