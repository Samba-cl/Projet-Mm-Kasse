package com.edumanage.dao;

import com.edumanage.config.Database;
import com.edumanage.model.Grade;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class GradeDAO {

    public List<Grade> search(String term) throws SQLException {
        String sql = """
            SELECT g.id, g.student_id, g.matiere, g.note, g.coefficient
            FROM notes g
            JOIN apprenants s ON s.id = g.student_id
            WHERE g.matiere LIKE ?
               OR s.nom LIKE ?
               OR s.prenom LIKE ?
               OR s.matricule LIKE ?
            ORDER BY s.nom, s.prenom, g.matiere
            """;

        String t = "%" + (term == null ? "" : term.trim()) + "%";
        List<Grade> list = new ArrayList<>();

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            for (int i = 1; i <= 4; i++) {
                p.setString(i, t);
            }

            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    list.add(new Grade(
                        r.getInt("id"),
                        r.getInt("student_id"),
                        r.getString("matiere"),
                        r.getDouble("note"),
                        r.getDouble("coefficient")
                    ));
                }
            }
        }

        return list;
    }

    public void save(Grade g) throws SQLException {
        validateSubjectForStudent(g.studentId(), g.matiere());
        ensureNoDuplicate(g);

        String sql = g.id() == 0
            ? "INSERT INTO notes(student_id,matiere,note,coefficient) VALUES(?,?,?,?)"
            : "UPDATE notes SET student_id=?,matiere=?,note=?,coefficient=? WHERE id=?";

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            // En modification, l'ancien apprenant perd aussi la signature de son relevé.
            Integer ancienApprenant = g.id() == 0 ? null : studentOf(c, g.id());

            p.setInt(1, g.studentId());
            p.setString(2, g.matiere());
            p.setDouble(3, g.note());
            p.setDouble(4, g.coefficient());

            if (g.id() != 0) {
                p.setInt(5, g.id());
            }

            p.executeUpdate();

            // Le relevé n'est plus à jour : il devra être signé de nouveau.
            ReleveSignatureDAO.annuler(c, g.studentId());
            if (ancienApprenant != null && ancienApprenant != g.studentId()) {
                ReleveSignatureDAO.annuler(c, ancienApprenant);
            }
        }
    }

    private static Integer studentOf(Connection c, int gradeId) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("SELECT student_id FROM notes WHERE id=?")) {
            p.setInt(1, gradeId);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? r.getInt(1) : null;
            }
        }
    }

    /** Nombre de matières définies pour la cohorte de l'apprenant. */
    public int countCohortSubjects(int studentId) throws SQLException {
        String sql = """
            SELECT COUNT(*)
            FROM matieres sub
            JOIN apprenants st ON st.cohort_id = sub.cohort_id
            WHERE st.id = ?
            """;
        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, studentId);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? r.getInt(1) : 0;
            }
        }
    }

    /**
     * Matières de la cohorte de l'apprenant qui n'ont pas encore de note pour lui.
     * Le relevé n'est disponible que lorsque cette liste est vide.
     */
    public List<String> missingSubjects(int studentId) throws SQLException {
        String sql = """
            SELECT sub.nom
            FROM matieres sub
            JOIN apprenants st ON st.cohort_id = sub.cohort_id
            WHERE st.id = ?
              AND NOT EXISTS (
                  SELECT 1 FROM notes n
                  WHERE n.student_id = st.id
                    AND LOWER(TRIM(n.matiere)) = LOWER(TRIM(sub.nom)))
            ORDER BY sub.nom
            """;
        List<String> missing = new java.util.ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, studentId);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) missing.add(r.getString(1));
            }
        }
        return missing;
    }

    private void validateSubjectForStudent(int studentId, String matiere)
            throws SQLException {

        String sql = """
            SELECT COUNT(*)
            FROM matieres sub
            JOIN apprenants st ON st.cohort_id = sub.cohort_id
            WHERE st.id = ?
              AND sub.nom = ?
            """;

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setInt(1, studentId);
            p.setString(2, matiere);

            try (ResultSet r = p.executeQuery()) {
                if (!r.next() || r.getInt(1) == 0) {
                    throw new SQLException(
                        "Cette matière n'appartient pas à la cohorte de l'apprenant."
                    );
                }
            }
        }
    }

    private void ensureNoDuplicate(Grade g) throws SQLException {
        String sql = g.id() == 0
            ? "SELECT COUNT(*) FROM notes WHERE student_id=? AND matiere=?"
            : "SELECT COUNT(*) FROM notes WHERE student_id=? AND matiere=? AND id<>?";

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setInt(1, g.studentId());
            p.setString(2, g.matiere());

            if (g.id() != 0) {
                p.setInt(3, g.id());
            }

            try (ResultSet r = p.executeQuery()) {
                if (r.next() && r.getInt(1) > 0) {
                    throw new SQLException(
                        "Cet apprenant possède déjà une note pour cette matière."
                    );
                }
            }
        }
    }

    public void delete(int id) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(
                 "DELETE FROM notes WHERE id=?")) {
            Integer apprenant = studentOf(c, id);
            p.setInt(1, id);
            p.executeUpdate();
            // Le relevé n'est plus à jour : il devra être signé de nouveau.
            if (apprenant != null) ReleveSignatureDAO.annuler(c, apprenant);
        }
    }

    public double weightedAverage(int studentId) throws SQLException {
        String sql = """
            SELECT COALESCE(
                SUM(note * coefficient) / NULLIF(SUM(coefficient), 0),
                0
            )
            FROM notes
            WHERE student_id=?
            """;

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setInt(1, studentId);

            try (ResultSet r = p.executeQuery()) {
                return r.next() ? r.getDouble(1) : 0;
            }
        }
    }
    public List<Grade> findByStudent(int studentId) throws SQLException {
        String sql = """
            SELECT id, student_id, matiere, note, coefficient
            FROM notes
            WHERE student_id=?
            ORDER BY matiere
            """;

        List<Grade> list = new ArrayList<>();

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setInt(1, studentId);

            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    list.add(new Grade(
                        r.getInt("id"),
                        r.getInt("student_id"),
                        r.getString("matiere"),
                        r.getDouble("note"),
                        r.getDouble("coefficient")
                    ));
                }
            }
        }
        return list;
    }

}
