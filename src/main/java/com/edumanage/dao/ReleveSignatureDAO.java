package com.edumanage.dao;

import com.edumanage.config.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

/**
 * Signature des relevés de notes par le gestionnaire pédagogique
 * (colonnes releve_* de la table « apprenants »).
 * Sans signature, l'apprenant ne peut pas télécharger son relevé.
 */
public class ReleveSignatureDAO {

    public record Signature(int studentId, String signataire, LocalDateTime dateSignature) {}

    /** Signature du relevé de l'apprenant, ou null s'il n'est pas signé. */
    public Signature find(int studentId) throws SQLException {
        String sql = "SELECT releve_signataire, releve_signe_le FROM apprenants WHERE id = ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet r = ps.executeQuery()) {
                if (!r.next()) return null;
                Timestamp le = r.getTimestamp("releve_signe_le");
                if (le == null) return null;
                return new Signature(studentId, r.getString("releve_signataire"), le.toLocalDateTime());
            }
        }
    }

    /** Signe (ou signe de nouveau) le relevé de l'apprenant. */
    public void signer(int studentId, int userId, String signataire) throws SQLException {
        String sql = """
            UPDATE apprenants
            SET releve_signataire = ?, releve_signe_par = ?, releve_signe_le = NOW()
            WHERE id = ?
            """;
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, signataire);
            ps.setInt(2, userId);
            ps.setInt(3, studentId);
            ps.executeUpdate();
        }
    }

    /** Annule la signature (par exemple après la modification d'une note). */
    public static void annuler(Connection c, int studentId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE apprenants SET releve_signataire = NULL, releve_signe_par = NULL, releve_signe_le = NULL "
                        + "WHERE id = ? AND releve_signe_le IS NOT NULL")) {
            ps.setInt(1, studentId);
            ps.executeUpdate();
        }
    }
}
