package com.edumanage.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

import com.edumanage.config.Database;

public class FormateurDashboardService {

    public Map<String, Number> stats(int trainerId) throws SQLException {
        Map<String, Number> m = new LinkedHashMap<>();
        m.put("Mes cohortes", countCohorts(trainerId));
        m.put("Mes apprenants", countStudents(trainerId));
        m.put("Sessions aujourd'hui", countTodaySessions(trainerId));
        return m;
    }

    private int countCohorts(int trainerId) throws SQLException {
        return runCount("SELECT COUNT(*) FROM cohortes WHERE trainer_id = ?", trainerId);
    }

    private int countStudents(int trainerId) throws SQLException {
        String sql = """
            SELECT COUNT(*) FROM apprenants s
            JOIN cohortes c ON c.id = s.cohort_id
            WHERE c.trainer_id = ?
            """;
        return runCount(sql, trainerId);
    }

    private int countTodaySessions(int trainerId) throws SQLException {
        String sql = """
            SELECT COUNT(*) FROM seances se
            JOIN cohortes c ON c.id = se.cohort_id
            WHERE c.trainer_id = ? AND se.date_session = CURDATE()
            """;
        return runCount(sql, trainerId);
    }

    private int runCount(String sql, int trainerId) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, trainerId);
            try (ResultSet r = ps.executeQuery()) {
                r.next();
                return r.getInt(1);
            }
        }
    }
}
    

