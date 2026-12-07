package com.edumanage.dao;

import com.edumanage.config.Database;
import com.edumanage.model.TrainerAttendance;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TrainerAttendanceDAO {

    public Map<Integer, Boolean> findByDate(LocalDate date) throws SQLException {
        Map<Integer, Boolean> result = new HashMap<>();

        String sql = "SELECT trainer_id, present " +
                     "FROM presences WHERE trainer_id IS NOT NULL AND date_presence=?";

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setDate(1, Date.valueOf(date));

            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    result.put(r.getInt("trainer_id"),
                            r.getBoolean("present"));
                }
            }
        }

        return result;
    }

    /**
     * Présence du formateur pour une journée, enregistrée par l'administration :
     * TRUE = présent, FALSE = absent, null = pas encore enregistrée.
     */
    public Boolean presenceDuJour(int trainerId, LocalDate date) throws SQLException {
        String sql = "SELECT present FROM presences WHERE trainer_id = ? AND date_presence = ?";
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, trainerId);
            p.setDate(2, java.sql.Date.valueOf(date));
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? r.getBoolean(1) : null;
            }
        }
    }

    public void saveAll(LocalDate date, List<TrainerAttendance> rows) throws SQLException {
        String sql = "INSERT INTO presences " +
                "(trainer_id, date_presence, present) VALUES (?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE present=VALUES(present)";

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            for (TrainerAttendance a : rows) {
                p.setInt(1, a.trainerId());
                p.setDate(2, Date.valueOf(a.date()));
                p.setBoolean(3, a.present());
                p.addBatch();
            }

            p.executeBatch();
        }
    }
}
