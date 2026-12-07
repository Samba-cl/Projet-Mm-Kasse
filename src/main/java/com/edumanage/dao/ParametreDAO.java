package com.edumanage.dao;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

/**
 * Paramètres du centre (coordonnées affichées dans « Contact »), modifiables par l'administrateur.
 * Ils sont enregistrés dans le fichier « coordonnees.properties » (UTF-8), à côté du dossier
 * des documents (par défaut ~/EduManager/coordonnees.properties) : pas de table dédiée en base.
 */
public class ParametreDAO {

    /** Nombre de numéros de téléphone proposés dans « Coordonnées du centre ». */
    public static final int NB_TELEPHONES = 4;

    /** Fichier des paramètres. */
    public static Path fichier() throws IOException {
        Path documents = SupportCoursDAO.dossier();
        Path dir = documents.getParent() == null ? documents : documents.getParent();
        return dir.resolve("coordonnees.properties");
    }

    public Map<String, String> all() throws IOException {
        Map<String, String> map = new LinkedHashMap<>();
        Path f = fichier();
        if (!Files.exists(f)) return map;
        Properties props = new Properties();
        try (Reader in = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
            props.load(in);
        }
        new TreeMap<>(props).forEach((k, v) -> map.put(k.toString(), v.toString()));
        return map;
    }

    /** Enregistre plusieurs paramètres d'un coup (une valeur vide efface le paramètre). */
    public void saveAll(Map<String, String> values) throws IOException {
        Properties props = new Properties();
        props.putAll(all());
        values.forEach((cle, valeur) -> {
            String v = valeur == null ? "" : valeur.trim();
            if (v.isEmpty()) props.remove(cle); else props.setProperty(cle, v);
        });
        Path f = fichier();
        Files.createDirectories(f.getParent());
        try (Writer out = Files.newBufferedWriter(f, StandardCharsets.UTF_8)) {
            props.store(out, "Coordonnées du centre EduManager (modifiables dans l'espace administrateur)");
        }
    }
}
