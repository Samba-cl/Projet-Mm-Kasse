package com.edumanage.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.util.ArrayList;
import java.util.List;

import com.edumanage.config.Database;
import com.edumanage.model.Session;

public class SessionDAO {

    public List<Session> search(String term) throws SQLException {

        String sql = """
            SELECT id, cohort_id, date_session, heure_debut,
                   heure_fin, sujet, description
            FROM seances
            WHERE sujet LIKE ? OR description LIKE ?
            ORDER BY date_session DESC, heure_debut DESC
            """;

        String recherche = "%" + (term == null ? "" : term.trim()) + "%";

        List<Session> sessions = new ArrayList<>();

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, recherche);
            ps.setString(2, recherche);

            try (ResultSet r = ps.executeQuery()) {

                while (r.next()) {

                    sessions.add(
                        new Session(
                            r.getInt("id"),
                            r.getInt("cohort_id"),
                            r.getDate("date_session").toLocalDate(),
                            r.getTime("heure_debut").toLocalTime(),
                            r.getTime("heure_fin").toLocalTime(),
                            r.getString("sujet"),
                            r.getString("description")
                        )
                    );
                }
            }
        }

        return sessions;
    }

    public List<Session> findByTrainer(int trainerId, String term) throws SQLException {
        String sql = """
            SELECT s.id, s.cohort_id, s.date_session, s.heure_debut,
                   s.heure_fin, s.sujet, s.description
            FROM seances s
            JOIN cohortes c ON c.id = s.cohort_id
            WHERE c.trainer_id = ? AND (s.sujet LIKE ? OR s.description LIKE ?)
            ORDER BY s.date_session DESC, s.heure_debut DESC
            """;
        String t = "%" + (term == null ? "" : term.trim()) + "%";
        List<Session> out = new ArrayList<>();

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, trainerId);
            ps.setString(2, t);
            ps.setString(3, t);
            try (ResultSet r = ps.executeQuery()) {
                while (r.next()) {
                    out.add(new Session(
                        r.getInt("id"), r.getInt("cohort_id"),
                        r.getDate("date_session").toLocalDate(),
                        r.getTime("heure_debut").toLocalTime(),
                        r.getTime("heure_fin").toLocalTime(),
                        r.getString("sujet"), r.getString("description")
                    ));
                }
            }
        }
        return out;
    }

    public void save(Session s) throws SQLException {

        String sql;

        if (s.id() == 0) {

            sql = """
                INSERT INTO seances
                (cohort_id, date_session, heure_debut,
                 heure_fin, sujet, description)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        } else {

            sql = """
                UPDATE seances
                SET cohort_id = ?,
                    date_session = ?,
                    heure_debut = ?,
                    heure_fin = ?,
                    sujet = ?,
                    description = ?
                WHERE id = ?
                """;
        }

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, s.cohortId());

            ps.setDate(
                2,
                java.sql.Date.valueOf(s.dateSession())
            );

            ps.setTime(
                3,
                Time.valueOf(s.heureDebut())
            );

            ps.setTime(
                4,
                Time.valueOf(s.heureFin())
            );

            ps.setString(5, s.sujet());
            ps.setString(6, s.description());

            if (s.id() != 0) {
                ps.setInt(7, s.id());
            }

            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {

        String sql = "DELETE FROM seances WHERE id = ?";

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, id);

            ps.executeUpdate();
        }
    }
}