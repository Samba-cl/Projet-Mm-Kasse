package com.edumanage.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.security.SecureRandom;

import org.mindrot.jbcrypt.BCrypt;

import com.edumanage.config.Database;
import com.edumanage.model.User;

public class AuthDAO {

    /**
     * Connecte un utilisateur avec son nom d'utilisateur
     * ou son adresse e-mail et son mot de passe.
     *
     * Seuls les comptes actifs peuvent se connecter.
     */
    public User login(String usernameOrEmail, String password)
            throws SQLException {

        if (usernameOrEmail == null || usernameOrEmail.isBlank()
                || password == null || password.isEmpty()) {
            return null;
        }

        String identifier = usernameOrEmail.trim();

        String sql = """
                SELECT id,
                       username,
                       password_hash,
                       nom,
                       prenom,
                       genre,
                       email,
                       telephone,
                       role
                FROM utilisateurs
                WHERE (username = ? OR email = ?)
                  AND actif = 1
                """;

        try (
                Connection c = Database.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)
        ) {
            ps.setString(1, identifier);
            ps.setString(2, identifier);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    return null;
                }

                String hash = rs.getString("password_hash");

                if (hash == null || hash.isBlank()) {
                    return null;
                }

                if (!BCrypt.checkpw(password, hash)) {
                    return null;
                }

                return new User(
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getString("nom"),
                        rs.getString("prenom"),
                        rs.getString("genre"),
                        rs.getString("email"),
                        rs.getString("telephone"),
                        rs.getString("role")
                );
            }
        }
    }

    /** Résultat d'une réinitialisation : de quoi prévenir l'utilisateur et annuler si besoin. */
    public record Reinitialisation(
            int userId,
            String username,
            String email,
            String prenom,
            String nom,
            String ancienHash,
            String nouveauMotDePasse
    ) {}

    private static final String ALPHABET_MDP =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * Mot de passe oublié : attribue un mot de passe provisoire au compte actif
     * correspondant (nom d'utilisateur ou e-mail) qui possède une adresse e-mail.
     *
     * Retourne null si aucun compte ne correspond.
     */
    public Reinitialisation reinitialiserMotDePasse(String usernameOrEmail)
            throws SQLException {

        if (usernameOrEmail == null || usernameOrEmail.isBlank()) {
            return null;
        }

        String identifier = usernameOrEmail.trim();

        String selectSql = """
                SELECT id, username, email, nom, prenom, password_hash
                FROM utilisateurs
                WHERE (username = ? OR email = ?)
                  AND actif = 1
                  AND email IS NOT NULL
                  AND email <> ''
                """;

        Reinitialisation compte;

        try (
                Connection c = Database.getConnection();
                PreparedStatement ps = c.prepareStatement(selectSql)
        ) {
            ps.setString(1, identifier);
            ps.setString(2, identifier);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }

                StringBuilder mdp = new StringBuilder();
                for (int i = 0; i < 10; i++) {
                    mdp.append(ALPHABET_MDP.charAt(RANDOM.nextInt(ALPHABET_MDP.length())));
                }

                compte = new Reinitialisation(
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getString("email"),
                        rs.getString("prenom"),
                        rs.getString("nom"),
                        rs.getString("password_hash"),
                        mdp.toString()
                );
            }
        }

        ecrireHash(compte.userId(),
                BCrypt.hashpw(compte.nouveauMotDePasse(), BCrypt.gensalt(10)));
        return compte;
    }

    /** Remet l'ancien mot de passe (par exemple si l'e-mail n'a pas pu partir). */
    public void annulerReinitialisation(Reinitialisation compte) throws SQLException {
        ecrireHash(compte.userId(), compte.ancienHash());
    }

    private void ecrireHash(int userId, String hash) throws SQLException {
        String sql = "UPDATE utilisateurs SET password_hash = ? WHERE id = ?";

        try (
                Connection c = Database.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)
        ) {
            ps.setString(1, hash);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    /**
     * Change le mot de passe après vérification de l'ancien.
     *
     * Retourne true si la modification réussit.
     */
    public boolean changePassword(
            int userId,
            String currentPassword,
            String newPassword
    ) throws SQLException {

        if (currentPassword == null || currentPassword.isEmpty()) {
            return false;
        }

        if (newPassword == null || newPassword.length() < 8) {
            throw new SQLException(
                    "Le nouveau mot de passe doit contenir au moins 8 caractères."
            );
        }

        String selectSql = """
                SELECT password_hash
                FROM utilisateurs
                WHERE id = ?
                  AND actif = 1
                """;

        String currentHash;

        try (
                Connection c = Database.getConnection();
                PreparedStatement ps = c.prepareStatement(selectSql)
        ) {
            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return false;
                }

                currentHash = rs.getString("password_hash");
            }
        }

        if (currentHash == null || currentHash.isBlank()
                || !BCrypt.checkpw(currentPassword, currentHash)) {
            return false;
        }

        String newHash = BCrypt.hashpw(
                newPassword,
                BCrypt.gensalt(10)
        );

        String updateSql = """
                UPDATE utilisateurs
                SET password_hash = ?
                WHERE id = ?
                  AND actif = 1
                """;

        try (
                Connection c = Database.getConnection();
                PreparedStatement ps = c.prepareStatement(updateSql)
        ) {
            ps.setString(1, newHash);
            ps.setInt(2, userId);

            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Modifie l'adresse e-mail de l'utilisateur.
     *
     * L'adresse e-mail devient également son nom d'utilisateur.
     * Retourne la nouvelle adresse après modification.
     */
    public String changeEmail(int userId, String newEmail)
            throws SQLException {

        if (newEmail == null || newEmail.isBlank()) {
            throw new SQLException(
                    "L'adresse e-mail est obligatoire."
            );
        }

        String normalizedEmail = newEmail.trim();

        String emailRegex =
                "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

        if (!normalizedEmail.matches(emailRegex)) {
            throw new SQLException(
                    "Veuillez saisir une adresse e-mail valide."
            );
        }

        String sql = """
                UPDATE utilisateurs
                SET username = ?,
                    email = ?
                WHERE id = ?
                """;

        try (
                Connection c = Database.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)
        ) {
            ps.setString(1, normalizedEmail);
            ps.setString(2, normalizedEmail);
            ps.setInt(3, userId);

            try {
                if (ps.executeUpdate() != 1) {
                    throw new SQLException(
                            "Utilisateur introuvable ou modification impossible."
                    );
                }
            } catch (SQLException ex) {
                if ("23000".equals(ex.getSQLState())) {
                    throw new SQLException(
                            "Cette adresse e-mail ou ce nom d'utilisateur est déjà utilisé.",
                            ex
                    );
                }

                throw ex;
            }
        }

        return normalizedEmail;
    }
}