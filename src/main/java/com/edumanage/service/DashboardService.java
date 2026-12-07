package com.edumanage.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

import com.edumanage.config.Database;

public class DashboardService {

    public Map<String, Number> stats() throws SQLException {
        Map<String, Number> m = new LinkedHashMap<>();

        m.put("Formateurs", count("formateurs"));
        m.put("Apprenants", count("apprenants WHERE cohort_id IS NOT NULL"));
        m.put("Cohortes", count("cohortes"));
        m.put("Paiements reçus", sum("paiements WHERE type_paiement = 'SCOLARITE'", "montant_paye"));
        m.put("Paiements en attente", remainingPayments());
        m.put("Sessions aujourd'hui", todaySessions());

        return m;
    }

    private int count(String table) throws SQLException {
        try (Connection c = Database.getConnection();
             Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT COUNT(*) FROM " + table)) {

            r.next();
            return r.getInt(1);
        }
    }

    private double sum(String table, String col) throws SQLException {
        try (Connection c = Database.getConnection();
             Statement s = c.createStatement();
             ResultSet r = s.executeQuery(
                     "SELECT COALESCE(SUM(" + col + "),0) FROM " + table)) {

            r.next();
            return r.getDouble(1);
        }
    }

    private double remainingPayments() throws SQLException {
        String sql = """
            SELECT COALESCE(SUM(montant_du - montant_paye), 0)
            FROM paiements
            WHERE type_paiement = 'SCOLARITE'
            """;

        try (Connection c = Database.getConnection();
             Statement s = c.createStatement();
             ResultSet r = s.executeQuery(sql)) {

            r.next();
            return r.getDouble(1);
        }
    }

    private int todaySessions() throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "SELECT COUNT(*) FROM seances WHERE date_session=CURDATE()");
             ResultSet r = p.executeQuery()) {

            r.next();
            return r.getInt(1);
        }
    }
}