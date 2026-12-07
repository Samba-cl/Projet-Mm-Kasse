package com.edumanage.dao;

import com.edumanage.config.Database;
import com.edumanage.model.Cohort;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CohortDAO {

    public List<Cohort> search(String term) throws SQLException {
        String sql = """
            SELECT id, nom, formation_id, trainer_id, date_debut, date_fin
            FROM cohortes
            WHERE nom LIKE ?
            ORDER BY date_debut DESC
            """;
        String t = "%" + (term == null ? "" : term.trim()) + "%";
        List<Cohort> out = new ArrayList<>();

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, t);
            try (ResultSet r = ps.executeQuery()) {
                while (r.next()) {
                    out.add(new Cohort(
                        r.getInt("id"),
                        r.getString("nom"),
                        r.getInt("formation_id"),
                        r.getInt("trainer_id"),
                        r.getString("date_debut"),
                        r.getString("date_fin")
                    ));
                }
            }
        }
        return out;
    }
public List<Cohort> findByTrainer(int trainerId, String term) throws SQLException {
    String sql = """
        SELECT id, nom, formation_id, trainer_id, date_debut, date_fin
        FROM cohortes
        WHERE trainer_id = ? AND nom LIKE ?
        ORDER BY date_debut DESC
        """;
    String t = "%" + (term == null ? "" : term.trim()) + "%";
    List<Cohort> out = new ArrayList<>();

    try (Connection c = Database.getConnection();
         PreparedStatement ps = c.prepareStatement(sql)) {
        ps.setInt(1, trainerId);
        ps.setString(2, t);
        try (ResultSet r = ps.executeQuery()) {
            while (r.next()) {
                out.add(new Cohort(
                    r.getInt("id"), r.getString("nom"), r.getInt("formation_id"),
                    r.getInt("trainer_id"), r.getString("date_debut"), r.getString("date_fin")
                ));
            }
        }
    }
    return out;
}
    public void save(Cohort cohort) throws SQLException {
        String sql = cohort.id() == 0
            ? "INSERT INTO cohortes(nom, formation_id, trainer_id, date_debut, date_fin) VALUES(?,?,?,?,?)"
            : "UPDATE cohortes SET nom=?, formation_id=?, trainer_id=?, date_debut=?, date_fin=? WHERE id=?";

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, cohort.nom());
            ps.setInt(2, cohort.formationId());
            ps.setInt(3, cohort.trainerId());
            ps.setDate(4, Date.valueOf(cohort.dateDebut()));
            ps.setDate(5, Date.valueOf(cohort.dateFin()));
            if (cohort.id() != 0) ps.setInt(6, cohort.id());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM cohortes WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
