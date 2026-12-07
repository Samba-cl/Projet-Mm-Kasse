package com.edumanage.dao;

import com.edumanage.config.Database;
import com.edumanage.model.Certificate;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CertificateDAO {

    public List<Certificate> findAll() throws SQLException {
        return find("");
    }

    public List<Certificate> find(String text) throws SQLException {
        String sql =
                "SELECT c.id, c.student_id, c.formation_id, " +
                "c.date_generation, c.numero, " +
                "s.matricule, s.nom, s.prenom, f.nom AS formation " +
                "FROM certificats c " +
                "JOIN apprenants s ON s.id = c.student_id " +
                "JOIN formations f ON f.id = c.formation_id " +
                "WHERE s.matricule LIKE ? " +
                "OR s.nom LIKE ? " +
                "OR s.prenom LIKE ? " +
                "OR f.nom LIKE ? " +
                "OR c.numero LIKE ? " +
                "ORDER BY c.date_generation DESC, c.id DESC";

        String value = "%" + (text == null ? "" : text.trim()) + "%";
        List<Certificate> list = new ArrayList<>();

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            for (int i = 1; i <= 5; i++) {
                ps.setString(i, value);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date date = rs.getDate("date_generation");

                    list.add(new Certificate(
                            rs.getInt("id"),
                            rs.getInt("student_id"),
                            rs.getInt("formation_id"),
                            date.toLocalDate(),
                            rs.getString("numero"),
                            rs.getString("matricule"),
                            rs.getString("nom"),
                            rs.getString("prenom"),
                            rs.getString("formation")
                    ));
                }
            }
        }

        return list;
    }

    /**
     * Conditions pour délivrer un certificat :
     *  - la formation (cohorte) de l'apprenant est achevée ;
     *  - il n'a pas plus de 8 heures d'absence non justifiées.
     * Renvoie la liste des conditions non remplies (vide si le certificat peut être délivré).
     */
    public List<String> conditionsNonRemplies(int studentId) throws SQLException {
        List<String> raisons = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT co.date_fin FROM apprenants s JOIN cohortes co ON co.id = s.cohort_id WHERE s.id = ?")) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                Date fin = rs.next() ? rs.getDate(1) : null;
                if (fin == null) {
                    raisons.add("La date de fin de la formation n'est pas définie.");
                } else if (!fin.toLocalDate().isBefore(java.time.LocalDate.now())) {
                    raisons.add("La formation n'est pas encore achevée (fin le "
                            + fin.toLocalDate().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")) + ").");
                }
            }
        }
        int minutes = new JustificatifDAO().minutesAbsenceNonJustifiees(studentId);
        if (minutes > JustificatifDAO.MINUTES_ABSENCE_MAX) {
            raisons.add(JustificatifDAO.duree(minutes) + " d'absence non justifiée, au-delà du maximum autorisé de 8 h.");
        }
        return raisons;
    }

    /** Certificat déjà délivré à l'apprenant, ou null. */
    public Certificate findByStudent(int studentId) throws SQLException {
        return findAll().stream().filter(cert -> cert.studentId() == studentId).findFirst().orElse(null);
    }

    public void generate(int studentId) throws SQLException {
        List<String> raisons = conditionsNonRemplies(studentId);
        if (!raisons.isEmpty()) {
            throw new IllegalArgumentException("Certificat impossible à délivrer :\n• " + String.join("\n• ", raisons));
        }
        try (Connection c = Database.getConnection()) {

            String check =
                    "SELECT c.id FROM certificats c " +
                    "WHERE c.student_id = ? LIMIT 1";

            try (PreparedStatement ps = c.prepareStatement(check)) {
                ps.setInt(1, studentId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        throw new IllegalArgumentException(
                                "Cet apprenant possède déjà un certificat."
                        );
                    }
                }
            }

            String formationSql =
                    "SELECT c.formation_id " +
                    "FROM apprenants s " +
                    "JOIN cohortes c ON c.id = s.cohort_id " +
                    "WHERE s.id = ?";

            int formationId;

            try (PreparedStatement ps =
                         c.prepareStatement(formationSql)) {

                ps.setInt(1, studentId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException(
                                "Impossible de trouver la formation de cet apprenant."
                        );
                    }

                    formationId = rs.getInt("formation_id");
                }
            }

            String numero =
                    "CERT-" +
                    java.time.Year.now().getValue() +
                    "-" +
                    String.format("%06d", nextNumber(c));

            String insert =
                    "INSERT INTO certificats " +
                    "(student_id, formation_id, date_generation, numero) " +
                    "VALUES (?, ?, ?, ?)";

            try (PreparedStatement ps = c.prepareStatement(insert)) {
                ps.setInt(1, studentId);
                ps.setInt(2, formationId);
                ps.setDate(3, Date.valueOf(java.time.LocalDate.now()));
                ps.setString(4, numero);
                ps.executeUpdate();
            }
        }
    }

    private int nextNumber(Connection c) throws SQLException {
        int year = java.time.Year.now().getValue();

        /*
         * Ne pas utiliser COUNT(*) + 1 :
         * si un certificat est supprimé, COUNT() peut produire un numéro
         * qui existe déjà (ex. CERT-2026-000002).
         *
         * On récupère donc le plus grand numéro déjà utilisé pour l'année
         * courante et on ajoute 1.
         */
        String sql =
                "SELECT COALESCE(" +
                "MAX(CAST(SUBSTRING_INDEX(numero, '-', -1) AS UNSIGNED)), 0" +
                ") + 1 AS next_num " +
                "FROM certificats " +
                "WHERE numero LIKE ?";

        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, "CERT-" + year + "-%");

            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt("next_num");
            }
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM certificats WHERE id = ?";

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
