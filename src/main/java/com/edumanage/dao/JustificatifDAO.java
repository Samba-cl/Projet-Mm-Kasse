package com.edumanage.dao;

import com.edumanage.config.Database;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Absences des apprenants (marquées par les formateurs lors de l'appel)
 * et leurs justifications.
 */
public class JustificatifDAO {

    /** Taille maximale d'une pièce jointe : 10 Mo. */
    public static final long TAILLE_MAX = 10L * 1024 * 1024;

    /** Une absence d'un apprenant, avec sa justification éventuelle. */
    public record Absence(int presenceId, int studentId, String apprenant, String matricule, String cohorte,
                          LocalDate date, String debut, String fin, String matiere, String formateur,
                          Integer justificatifId, String motif, String nomFichier, String chemin,
                          String statut) {
        public boolean justifiee() { return justificatifId != null; }

        /** Statut lisible de la justification. */
        public String statutLibelle() {
            if (justificatifId == null) return "Non justifiée";
            return switch (statut) {
                case "ACCEPTEE" -> "Justification acceptée";
                case "REFUSEE" -> "Justification refusée";
                default -> "Justification en attente";
            };
        }
    }

    private static final String SELECT = """
        SELECT p.id AS presence_id, a.id AS student_id,
               TRIM(CONCAT(COALESCE(a.prenom, ''), ' ', COALESCE(a.nom, ''))) AS apprenant,
               a.matricule, c.nom AS cohorte, s.date_session, s.heure_debut, s.heure_fin,
               COALESCE(NULLIF(m.nom, ''), NULLIF(s.sujet, ''), 'Cours') AS matiere,
               TRIM(CONCAT(COALESCE(f.prenom, ''), ' ', COALESCE(f.nom, ''))) AS formateur,
               CASE WHEN p.justif_statut IS NULL THEN NULL ELSE p.id END AS justificatif_id,
               p.justif_motif AS motif, p.justif_chemin AS chemin, p.justif_statut AS statut
        FROM presences p
        JOIN seances s ON s.id = p.session_id
        JOIN apprenants a ON a.id = p.student_id
        JOIN cohortes c ON c.id = s.cohort_id
        LEFT JOIN matieres m ON m.id = s.matiere_id
        LEFT JOIN formateurs f ON f.id = s.formateur_id
        WHERE p.present = FALSE
        """;

    /** Seuil d'absences au-delà duquel le relevé de notes n'est pas délivré : 8 heures. */
    public static final int MINUTES_ABSENCE_MAX = 8 * 60;

    /**
     * Durée totale (en minutes) des absences de l'apprenant qui ne sont pas excusées,
     * c'est-à-dire sans justification acceptée par le formateur.
     */
    public int minutesAbsenceNonJustifiees(int studentId) throws SQLException {
        String sql = """
            SELECT COALESCE(SUM(TIME_TO_SEC(TIMEDIFF(s.heure_fin, s.heure_debut))), 0) / 60
            FROM presences p
            JOIN seances s ON s.id = p.session_id
            WHERE p.student_id = ?
              AND p.present = FALSE
              AND s.heure_debut IS NOT NULL AND s.heure_fin IS NOT NULL
              AND (p.justif_statut IS NULL OR p.justif_statut <> 'ACCEPTEE')
            """;
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet r = ps.executeQuery()) {
                return r.next() ? r.getInt(1) : 0;
            }
        }
    }

    /** Durée lisible : 90 → « 1 h 30 ». */
    public static String duree(int minutes) {
        int h = minutes / 60, m = minutes % 60;
        return m == 0 ? h + " h" : h + " h " + String.format("%02d", m);
    }

    /** Absences de l'apprenant, les plus récentes d'abord. */
    public List<Absence> forStudent(int studentId) throws SQLException {
        return query(SELECT + " AND p.student_id = ? ORDER BY s.date_session DESC, s.heure_debut", studentId);
    }

    /** Absences justifiées (à traiter ou traitées) aux séances du formateur. */
    public List<Absence> justifieesForTrainer(int formateurId) throws SQLException {
        return query(SELECT + " AND s.formateur_id = ? AND p.justif_statut IS NOT NULL "
                + "ORDER BY FIELD(p.justif_statut, 'EN_ATTENTE', 'REFUSEE', 'ACCEPTEE'), s.date_session DESC", formateurId);
    }

    /**
     * Enregistre (ou remplace) la justification d'une absence de l'apprenant.
     * Une justification déjà acceptée ne peut plus être modifiée.
     */
    public void justifier(int presenceId, int studentId, String motif, Path pieceJointe) throws Exception {
        if (motif == null || motif.isBlank()) {
            throw new IllegalArgumentException("Expliquez le motif de votre absence.");
        }
        try (Connection c = Database.getConnection()) {
            // L'absence doit bien appartenir à l'apprenant connecté.
            String ancienChemin = null;
            try (PreparedStatement ps = c.prepareStatement("""
                    SELECT p.justif_statut AS statut, p.justif_chemin AS chemin FROM presences p
                    WHERE p.id = ? AND p.student_id = ? AND p.present = FALSE
                    """)) {
                ps.setInt(1, presenceId);
                ps.setInt(2, studentId);
                try (ResultSet r = ps.executeQuery()) {
                    if (!r.next()) throw new IllegalArgumentException("Cette absence est introuvable.");
                    if ("ACCEPTEE".equals(r.getString("statut"))) {
                        throw new IllegalArgumentException("Cette justification a déjà été acceptée.");
                    }
                    ancienChemin = r.getString("chemin");
                }
            }

            String chemin = ancienChemin;
            if (pieceJointe != null) {
                if (Files.size(pieceJointe) > TAILLE_MAX) {
                    throw new IllegalArgumentException("La pièce jointe dépasse la taille maximale de 10 Mo.");
                }
                // Le nom d'origine se retrouve à partir du nom d'enregistrement.
                chemin = SupportCoursDAO.nomEnregistre(pieceJointe.getFileName().toString());
                Files.copy(pieceJointe, dossier().resolve(chemin), StandardCopyOption.REPLACE_EXISTING);
            }

            // La justification est rangée dans la ligne de présence (colonnes justif_*).
            String sql = pieceJointe != null
                    ? """
                      UPDATE presences
                      SET justif_motif = ?, justif_chemin = ?, justif_statut = 'EN_ATTENTE',
                          justif_traite_par = NULL, justif_date_traitement = NULL
                      WHERE id = ?
                      """
                    : """
                      UPDATE presences
                      SET justif_motif = ?, justif_statut = 'EN_ATTENTE',
                          justif_traite_par = NULL, justif_date_traitement = NULL
                      WHERE id = ?
                      """;
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, motif.trim());
                if (pieceJointe != null) {
                    ps.setString(2, chemin);
                    ps.setInt(3, presenceId);
                } else {
                    ps.setInt(2, presenceId);
                }
                ps.executeUpdate();
            }
            // Une nouvelle pièce jointe remplace l'ancienne.
            if (pieceJointe != null && ancienChemin != null) {
                Files.deleteIfExists(dossier().resolve(ancienChemin));
            }
        }
    }

    /** Le formateur accepte ou refuse une justification de son cours. */
    public void decider(int presenceId, int formateurId, int userId, boolean acceptee) throws SQLException {
        String sql = """
            UPDATE presences p
            JOIN seances s ON s.id = p.session_id
            SET p.justif_statut = ?, p.justif_traite_par = ?, p.justif_date_traitement = NOW()
            WHERE p.id = ? AND s.formateur_id = ? AND p.justif_statut IS NOT NULL
            """;
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, acceptee ? "ACCEPTEE" : "REFUSEE");
            ps.setInt(2, userId);
            ps.setInt(3, presenceId);
            ps.setInt(4, formateurId);
            ps.executeUpdate();
        }
    }

    /** Dossier des pièces jointes, à côté de celui des supports de cours. */
    public static Path dossier() throws java.io.IOException {
        Path supports = SupportCoursDAO.dossier();
        Path dir = supports.getParent() == null
                ? supports.resolve("justificatifs_absence")
                : supports.resolveSibling("justificatifs_absence");
        Files.createDirectories(dir);
        return dir;
    }

    private List<Absence> query(String sql, int param) throws SQLException {
        List<Absence> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, param);
            try (ResultSet r = ps.executeQuery()) {
                while (r.next()) {
                    int justificatifId = r.getInt("justificatif_id");
                    Integer justificatif = r.wasNull() ? null : justificatifId;
                    String chemin = r.getString("chemin");
                    list.add(new Absence(r.getInt("presence_id"), r.getInt("student_id"), r.getString("apprenant"),
                            r.getString("matricule"), r.getString("cohorte"),
                            r.getDate("date_session").toLocalDate(), heure(r.getTime("heure_debut")),
                            heure(r.getTime("heure_fin")), r.getString("matiere"), r.getString("formateur"),
                            justificatif, r.getString("motif"), SupportCoursDAO.nomOrigine(chemin), chemin,
                            r.getString("statut")));
                }
            }
        }
        return list;
    }

    private static String heure(Time time) {
        return time == null ? "--:--" : time.toLocalTime().toString().substring(0, 5);
    }
}
