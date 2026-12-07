package com.edumanage.dao;

import com.edumanage.config.AppConfig;
import com.edumanage.config.Database;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Supports de cours déposés par les formateurs : un support par séance,
 * rangé dans les colonnes support_* de la table « seances ».
 * Le fichier est copié dans le dossier « documents.dir » (application.properties,
 * par défaut ~/EduManager/supports_cours).
 */
public class SupportCoursDAO {

    /** Taille maximale d'un support : 50 Mo. */
    public static final long TAILLE_MAX = 50L * 1024 * 1024;

    /**
     * Support de cours d'une séance. {@code id} est l'identifiant de la séance ;
     * {@code titre} est null tant qu'aucun support n'est déposé.
     */
    public record SupportCours(int id, int cohortId, String cohorte, String matiere,
                               int formateurId, String formateur, LocalDate dateSeance, String debut, String fin,
                               String titre, String description, String nomFichier, String chemin,
                               long taille, LocalDateTime dateDepot) {
        public boolean depose() { return chemin != null; }

        /** Libellé de la séance : « 22/11/2026 · 08:00–10:00 · Sql ». */
        public String seance() {
            return dateSeance.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    + " · " + debut + "–" + fin + " · " + matiere;
        }
    }

    private static final String SELECT = """
        SELECT s.id, s.cohort_id, c.nom AS cohorte,
               COALESCE(NULLIF(m.nom, ''), NULLIF(s.sujet, ''), 'Cours') AS matiere,
               COALESCE(s.formateur_id, 0) AS formateur_id,
               TRIM(CONCAT(COALESCE(f.prenom, ''), ' ', COALESCE(f.nom, ''))) AS formateur,
               s.date_session, s.heure_debut, s.heure_fin,
               s.support_titre, s.support_description, s.support_chemin, s.support_date_depot
        FROM seances s
        JOIN cohortes c ON c.id = s.cohort_id
        LEFT JOIN matieres m ON m.id = s.matiere_id
        LEFT JOIN formateurs f ON f.id = s.formateur_id
        """;

    /**
     * Nom d'enregistrement d'un fichier déposé : « &lt;UUID&gt;_&lt;nom d'origine&gt; ».
     * Seuls les caractères interdits par le système de fichiers sont remplacés.
     */
    public static String nomEnregistre(String nomOrigine) {
        return UUID.randomUUID() + "_" + nomOrigine.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_");
    }

    /** Nom d'origine d'un fichier, retrouvé à partir de son nom d'enregistrement. */
    public static String nomOrigine(String chemin) {
        if (chemin == null) return null;
        return chemin.matches("[0-9a-fA-F-]{36}_.+") ? chemin.substring(37) : chemin;
    }

    /** Taille d'un fichier rangé dans {@code dir} (0 si le fichier est introuvable). */
    static long taille(Path dir, String chemin) {
        if (chemin == null) return 0;
        try {
            return Files.size(dir.resolve(chemin));
        } catch (IOException | RuntimeException ex) {
            return 0;
        }
    }

    /** Dossier où sont rangés les fichiers. */
    public static Path dossier() throws IOException {
        Path dir = Paths.get(AppConfig.get("documents.dir",
                Paths.get(System.getProperty("user.home"), "EduManager", "supports_cours").toString()));
        Files.createDirectories(dir);
        return dir;
    }

    /** Fichier enregistré d'un support. */
    public static Path fichier(SupportCours support) throws IOException {
        return dossier().resolve(support.chemin());
    }

    /** Toutes les séances du formateur (avec ou sans support), les plus récentes d'abord. */
    public List<SupportCours> seancesForTrainer(int formateurId) throws SQLException {
        return query(SELECT + " WHERE s.formateur_id = ? ORDER BY s.date_session DESC, s.heure_debut", formateurId);
    }

    /** Supports déposés par le formateur. */
    public List<SupportCours> forTrainer(int formateurId) throws SQLException {
        return query(SELECT + " WHERE s.formateur_id = ? AND s.support_chemin IS NOT NULL "
                + "ORDER BY s.support_date_depot DESC", formateurId);
    }

    /** Supports disponibles pour une cohorte (vue de l'apprenant). */
    public List<SupportCours> forCohort(int cohortId) throws SQLException {
        return query(SELECT + " WHERE s.cohort_id = ? AND s.support_chemin IS NOT NULL "
                + "ORDER BY s.date_session DESC, s.heure_debut", cohortId);
    }

    /**
     * Dépose (ou remplace) le support d'une séance du formateur :
     * le fichier est copié dans le dossier des supports puis décrit dans la séance.
     */
    public void deposer(int seanceId, int formateurId, String titre, String description, Path source) throws Exception {
        if (Files.size(source) > TAILLE_MAX) {
            throw new IllegalArgumentException("Le fichier dépasse la taille maximale de 50 Mo.");
        }
        String ancienChemin;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT support_chemin FROM seances WHERE id = ? AND formateur_id = ?")) {
            ps.setInt(1, seanceId);
            ps.setInt(2, formateurId);
            try (ResultSet r = ps.executeQuery()) {
                if (!r.next()) throw new IllegalArgumentException("Cette séance ne vous est pas attribuée.");
                ancienChemin = r.getString(1);
            }
        }

        // Le nom d'origine et la taille se retrouvent à partir du fichier enregistré.
        String chemin = nomEnregistre(source.getFileName().toString());
        Path cible = dossier().resolve(chemin);
        Files.copy(source, cible, StandardCopyOption.REPLACE_EXISTING);

        String sql = """
            UPDATE seances
            SET support_titre = ?, support_description = ?, support_chemin = ?, support_date_depot = NOW()
            WHERE id = ? AND formateur_id = ?
            """;
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, titre);
            ps.setString(2, description == null || description.isBlank() ? null : description);
            ps.setString(3, chemin);
            ps.setInt(4, seanceId);
            ps.setInt(5, formateurId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            Files.deleteIfExists(cible); // pas de fichier orphelin si l'enregistrement échoue
            throw ex;
        }
        // Le nouveau support remplace l'ancien.
        if (ancienChemin != null) Files.deleteIfExists(dossier().resolve(ancienChemin));
    }

    /** Retire le support d'une séance du formateur (colonnes vidées et fichier supprimé). */
    public void supprimer(SupportCours support, int formateurId) throws Exception {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("""
                     UPDATE seances
                     SET support_titre = NULL, support_description = NULL,
                         support_chemin = NULL, support_date_depot = NULL
                     WHERE id = ? AND formateur_id = ?
                     """)) {
            ps.setInt(1, support.id());
            ps.setInt(2, formateurId);
            if (ps.executeUpdate() == 0) return;
        }
        if (support.chemin() != null) Files.deleteIfExists(fichier(support));
    }

    private List<SupportCours> query(String sql, int param) throws SQLException {
        List<SupportCours> list = new ArrayList<>();
        Path dir = null;
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, param);
            try (ResultSet r = ps.executeQuery()) {
                while (r.next()) {
                    Timestamp depot = r.getTimestamp("support_date_depot");
                    String chemin = r.getString("support_chemin");
                    if (chemin != null && dir == null) {
                        try { dir = dossier(); } catch (IOException ex) { dir = Paths.get(""); }
                    }
                    list.add(new SupportCours(r.getInt("id"), r.getInt("cohort_id"), r.getString("cohorte"),
                            r.getString("matiere"), r.getInt("formateur_id"), r.getString("formateur"),
                            r.getDate("date_session").toLocalDate(), heure(r.getTime("heure_debut")),
                            heure(r.getTime("heure_fin")), r.getString("support_titre"),
                            r.getString("support_description"), nomOrigine(chemin),
                            chemin, chemin == null ? 0 : taille(dir, chemin),
                            depot == null ? null : depot.toLocalDateTime()));
                }
            }
        }
        return list;
    }

    private static String heure(Time time) {
        return time == null ? "--:--" : time.toLocalTime().toString().substring(0, 5);
    }
}
