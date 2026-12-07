package com.edumanage.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.mindrot.jbcrypt.BCrypt;

import com.edumanage.config.Database;
import com.edumanage.model.User;
import com.edumanage.util.MotDePasse;

/**
 * Comptes « Gestionnaire des inscriptions et pédagogie » (rôle GESTIONNAIRE_INSCRIPTIONS).
 * Créés uniquement par l'administrateur.
 */
public class GestionnaireDAO {

    public static final String ROLE = "GESTIONNAIRE_INSCRIPTIONS";

    public List<User> findAll() throws SQLException {
        String sql = """
                SELECT id, username, nom, prenom, email, telephone, role
                FROM utilisateurs
                WHERE role = 'GESTIONNAIRE_INSCRIPTIONS'
                ORDER BY nom, prenom, username
                """;

        List<User> gestionnaires = new ArrayList<>();

        try (Connection cn = Database.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                gestionnaires.add(new User(
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getString("nom"),
                        rs.getString("prenom"),
                        null,
                        rs.getString("email"),
                        rs.getString("telephone"),
                        rs.getString("role")));
            }
        }

        return gestionnaires;
    }

    /**
     * Crée un gestionnaire. L'e-mail sert d'identifiant.
     *
     * @return le mot de passe par défaut attribué (à envoyer au gestionnaire)
     */
    public String create(String nom, String prenom, String email, String telephone)
            throws SQLException {

        if (exists(email)) {
            throw new IllegalArgumentException("Un utilisateur utilisant cet e-mail existe déjà.");
        }

        String motDePasse = MotDePasse.GESTIONNAIRE;

        String sql = """
                INSERT INTO utilisateurs
                    (username, nom, prenom, email, telephone, password_hash, role, actif)
                VALUES (?, ?, ?, ?, ?, ?, 'GESTIONNAIRE_INSCRIPTIONS', TRUE)
                """;

        try (Connection cn = Database.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, nom);
            ps.setString(3, prenom);
            ps.setString(4, email);
            ps.setString(5, telephone);
            ps.setString(6, BCrypt.hashpw(motDePasse, BCrypt.gensalt(10)));
            ps.executeUpdate();
        } catch (java.sql.SQLIntegrityConstraintViolationException ex) {
            throw new IllegalArgumentException("Un utilisateur utilisant cet e-mail existe déjà.", ex);
        }

        return motDePasse;
    }

    /**
     * Remet le mot de passe par défaut (gestionnaire qui a perdu le sien).
     *
     * @return le nouveau mot de passe, ou null si le compte n'existe pas
     */
    public String reinitialiserMotDePasse(int id) throws SQLException {
        String motDePasse = MotDePasse.GESTIONNAIRE;

        String sql = """
                UPDATE utilisateurs
                SET password_hash = ?
                WHERE id = ?
                  AND role = 'GESTIONNAIRE_INSCRIPTIONS'
                """;

        try (Connection cn = Database.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, BCrypt.hashpw(motDePasse, BCrypt.gensalt(10)));
            ps.setInt(2, id);
            return ps.executeUpdate() == 1 ? motDePasse : null;
        }
    }

    /** Met à jour un gestionnaire ; l'identifiant de connexion suit l'adresse e-mail. */
    public void update(int id, String nom, String prenom, String email, String telephone) throws SQLException {
        String sql = """
                UPDATE utilisateurs
                SET nom = ?, prenom = ?, email = ?, username = ?, telephone = ?
                WHERE id = ?
                  AND role = 'GESTIONNAIRE_INSCRIPTIONS'
                """;

        try (Connection cn = Database.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, nom);
            ps.setString(2, prenom);
            ps.setString(3, email);
            ps.setString(4, email);
            ps.setString(5, telephone);
            ps.setInt(6, id);
            ps.executeUpdate();
        }
    }

    /** Vrai si l'e-mail est déjà utilisé par un autre compte que celui indiqué. */
    public boolean existsForOther(String email, int id) throws SQLException {
        String sql = "SELECT COUNT(*) FROM utilisateurs WHERE (username = ? OR email = ?) AND id <> ?";

        try (Connection cn = Database.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, email);
            ps.setInt(3, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public void delete(int id) throws SQLException {
        String sql = """
                DELETE FROM utilisateurs
                WHERE id = ?
                  AND role = 'GESTIONNAIRE_INSCRIPTIONS'
                """;

        try (Connection cn = Database.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public boolean exists(String email) throws SQLException {
        String sql = "SELECT COUNT(*) FROM utilisateurs WHERE username = ? OR email = ?";

        try (Connection cn = Database.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }
}
