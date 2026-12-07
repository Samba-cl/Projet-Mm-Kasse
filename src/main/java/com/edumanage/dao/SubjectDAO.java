package com.edumanage.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import com.edumanage.config.Database;
import com.edumanage.model.Subject;

public class SubjectDAO {

    // ============================================================
    // RECHERCHE
    // ============================================================

    public List<Subject> search(String term) throws SQLException {

        String sql =
                "SELECT id, cohort_id, nom, description, coefficient, trainer_id " +
                "FROM matieres " +
                "WHERE nom LIKE ? OR description LIKE ? " +
                "ORDER BY cohort_id, nom";

        String t = "%" + (term == null ? "" : term.trim()) + "%";

        List<Subject> out = new ArrayList<>();

        try (
                Connection c = Database.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)
        ) {

            ps.setString(1, t);
            ps.setString(2, t);

            try (ResultSet r = ps.executeQuery()) {

                while (r.next()) {

                    out.add(
                            new Subject(
                                    r.getInt("id"),
                                    r.getInt("cohort_id"),
                                    r.getString("nom"),
                                    r.getString("description"),
                                    r.getDouble("coefficient"),
                                    r.getInt("trainer_id")
                            )
                    );
                }
            }
        }

        return out;
    }

    // ============================================================
    // MATIERES D'UN APPRENANT
    // ============================================================

    public List<Subject> forStudent(int studentId)
            throws SQLException {

        String sql =
                "SELECT sub.id, sub.cohort_id, sub.nom, " +
                "sub.description, sub.coefficient, sub.trainer_id " +
                "FROM matieres sub " +
                "JOIN apprenants st ON st.cohort_id = sub.cohort_id " +
                "WHERE st.id=? " +
                "ORDER BY sub.nom";

        List<Subject> out = new ArrayList<>();

        try (
                Connection c = Database.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)
        ) {

            ps.setInt(1, studentId);

            try (ResultSet r = ps.executeQuery()) {

                while (r.next()) {

                    out.add(
                            new Subject(
                                    r.getInt("id"),
                                    r.getInt("cohort_id"),
                                    r.getString("nom"),
                                    r.getString("description"),
                                    r.getDouble("coefficient"),
                                    r.getInt("trainer_id")
                            )
                    );
                }
            }
        }

        return out;
    }

    // ============================================================
    // MATIERES D'UNE COHORTE
    // ============================================================

    public List<Subject> forCohort(int cohortId)
            throws SQLException {

        String sql =
                "SELECT id, cohort_id, nom, description, " +
                "coefficient, trainer_id " +
                "FROM matieres " +
                "WHERE cohort_id=? " +
                "ORDER BY nom";

        List<Subject> out = new ArrayList<>();

        try (
                Connection c = Database.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)
        ) {

            ps.setInt(1, cohortId);

            try (ResultSet r = ps.executeQuery()) {

                while (r.next()) {

                    out.add(
                            new Subject(
                                    r.getInt("id"),
                                    r.getInt("cohort_id"),
                                    r.getString("nom"),
                                    r.getString("description"),
                                    r.getDouble("coefficient"),
                                    r.getInt("trainer_id")
                            )
                    );
                }
            }
        }

        return out;
    }

    // ============================================================
    // ENREGISTRER
    // ============================================================

    public void save(Subject s) throws SQLException {

        /*
         * On récupère automatiquement la formation
         * correspondant à la cohorte.
         */
        String formationSql =
                "SELECT formation_id FROM cohortes WHERE id=?";

        int formationId;

        try (
                Connection c = Database.getConnection();
                PreparedStatement ps = c.prepareStatement(formationSql)
        ) {

            ps.setInt(1, s.cohortId());

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    throw new SQLException(
                            "La cohorte sélectionnée n'existe pas."
                    );
                }

                formationId = rs.getInt("formation_id");
            }
        }

        // ========================================================
        // INSERTION
        // ========================================================

        if (s.id() == 0) {

            String sql =
                    "INSERT INTO matieres " +
                    "(cohort_id, formation_id, nom, description, coefficient, trainer_id) " +
                    "VALUES (?, ?, ?, ?, ?, ?)";

            try (
                    Connection c = Database.getConnection();
                    PreparedStatement ps = c.prepareStatement(sql)
            ) {

                ps.setInt(1, s.cohortId());
                ps.setInt(2, formationId);
                ps.setString(3, s.nom());
                ps.setString(4, s.description());
                ps.setDouble(5, s.coefficient());

                if (s.trainerId() > 0) {
                    ps.setInt(6, s.trainerId());
                } else {
                    ps.setNull(6, Types.INTEGER);
                }

                ps.executeUpdate();
            }

        } else {

            // ====================================================
            // MODIFICATION
            // ====================================================

            String sql =
                    "UPDATE matieres SET " +
                    "cohort_id=?, " +
                    "formation_id=?, " +
                    "nom=?, " +
                    "description=?, " +
                    "coefficient=?, " +
                    "trainer_id=? " +
                    "WHERE id=?";

            try (
                    Connection c = Database.getConnection();
                    PreparedStatement ps = c.prepareStatement(sql)
            ) {

                ps.setInt(1, s.cohortId());
                ps.setInt(2, formationId);
                ps.setString(3, s.nom());
                ps.setString(4, s.description());
                ps.setDouble(5, s.coefficient());

                if (s.trainerId() > 0) {
                    ps.setInt(6, s.trainerId());
                } else {
                    ps.setNull(6, Types.INTEGER);
                }

                ps.setInt(7, s.id());

                ps.executeUpdate();
            }
        }
    }

    // ============================================================
    // SUPPRIMER
    // ============================================================

    public void delete(int id) throws SQLException {

        try (
                Connection c = Database.getConnection();
                PreparedStatement ps =
                        c.prepareStatement(
                                "DELETE FROM matieres WHERE id=?"
                        )
        ) {

            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}