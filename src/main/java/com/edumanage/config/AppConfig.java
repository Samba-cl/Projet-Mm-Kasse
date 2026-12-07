
package com.edumanage.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class AppConfig {

    private static final Properties PROPS = new Properties();
    private static boolean initialized = false;

    private AppConfig() {}

    public static synchronized void init() {
        if (initialized) {
            return;
        }

        try (InputStream in = AppConfig.class
                .getResourceAsStream("/application.properties")) {

            if (in == null) {
                throw new IllegalStateException(
                        "Fichier application.properties introuvable dans src/main/resources."
                );
            }

            PROPS.load(in);
            initialized = true;

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Impossible de charger application.properties.", e
            );
        }
    }

    /** Propriété facultative : renvoie la valeur par défaut si elle est absente ou vide. */
    public static String get(String key, String defaultValue) {
        init();
        String value = PROPS.getProperty(key);
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }

    public static String get(String key) {
        init();

        String value = PROPS.getProperty(key);

        if (value == null) {
            throw new IllegalStateException(
                    "Propriété manquante dans application.properties : " + key
            );
        }

        return value;
    }
}