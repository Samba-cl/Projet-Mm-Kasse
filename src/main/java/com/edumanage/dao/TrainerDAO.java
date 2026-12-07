package com.edumanage.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.mindrot.jbcrypt.BCrypt;

import com.edumanage.config.Database;
import com.edumanage.model.Trainer;


public class TrainerDAO {

    public List<Trainer> search(String term) throws SQLException {
        String sql = """
            SELECT id, nom, prenom, email, telephone, specialite
            FROM formateurs
            WHERE nom LIKE ? OR prenom LIKE ? OR email LIKE ? OR telephone LIKE ?
               OR COALESCE(specialite, '') LIKE ?
            ORDER BY nom, prenom
            """;
        String t = "%" + (term == null ? "" : term.trim()) + "%";
        List<Trainer> out = new ArrayList<>();

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 1; i <= 5; i++) ps.setString(i, t);
            try (ResultSet r = ps.executeQuery()) {
                while (r.next()) {
                    out.add(new Trainer(
                        r.getInt("id"), r.getString("nom"), r.getString("prenom"),
                        r.getString("email"), r.getString("telephone"),
                        r.getString("specialite")));
                }
            }
        }
        return out;
    }

    public Trainer findByEmail(String email) throws SQLException {
    String sql = "SELECT id, nom, prenom, email, telephone, specialite FROM formateurs WHERE email = ?";
    try (Connection c = Database.getConnection();
         PreparedStatement ps = c.prepareStatement(sql)) {
        ps.setString(1, email);
        try (ResultSet r = ps.executeQuery()) {
            if (r.next()) {
                return new Trainer(r.getInt("id"), r.getString("nom"), r.getString("prenom"),
                    r.getString("email"), r.getString("telephone"), r.getString("specialite"));
                              }
            return null;
                 }
             }
        }
    // Compatibility method used by the cohort module.
    public List<Trainer> findAll(String term) throws SQLException {
        return search(term);
    }

    public void save(Trainer t) throws SQLException {
        String sql = t.id() == 0
            ? "INSERT INTO formateurs(nom, prenom, email, telephone, specialite) VALUES(?,?,?,?,?)"
            : "UPDATE formateurs SET nom=?, prenom=?, email=?, telephone=?, specialite=? WHERE id=?";

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, t.nom());
            ps.setString(2, t.prenom());
            ps.setString(3, t.email());
            ps.setString(4, t.telephone());
            ps.setString(5, blankToNull(t.specialite()));
            if (t.id() != 0) ps.setInt(6, t.id());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM formateurs WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
    /** Crée la fiche formateur et son compte ; renvoie le mot de passe par défaut attribué. */
    public String createWithAccount(Trainer t) throws SQLException {
    String password = com.edumanage.util.MotDePasse.FORMATEUR;
    String trainerSql = """
        INSERT INTO formateurs(nom, prenom, email, telephone, specialite)
        VALUES (?, ?, ?, ?, ?)
        """;

    String userSql = """
        INSERT INTO utilisateurs(
            username, nom, prenom, email, telephone,
            password_hash, role, actif
        )
        VALUES (?, ?, ?, ?, ?, ?, 'FORMATEUR', TRUE)
        """;

    String passwordHash = BCrypt.hashpw(password, BCrypt.gensalt(10));

    try (Connection c = Database.getConnection()) {
        c.setAutoCommit(false);

        try {
            try (PreparedStatement ps = c.prepareStatement(trainerSql)) {
                ps.setString(1, t.nom());
                ps.setString(2, t.prenom());
                ps.setString(3, t.email());
                ps.setString(4, t.telephone());
                ps.setString(5, blankToNull(t.specialite()));
                ps.executeUpdate();
            }

            try (PreparedStatement ps = c.prepareStatement(userSql)) {
                ps.setString(1, t.email());
                ps.setString(2, t.nom());
                ps.setString(3, t.prenom());
                ps.setString(4, t.email());
                ps.setString(5, t.telephone());
                ps.setString(6, passwordHash);
                ps.executeUpdate();
            }

            c.commit();
            return password;
        } catch (SQLException | RuntimeException ex) {
            c.rollback();

            if (ex instanceof SQLException sqlEx) {
                throw sqlEx;
            }
            throw ex;
        }
    }
}

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
