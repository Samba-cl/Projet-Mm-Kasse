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

public class ComptableDAO {


    /**
     * Récupère tous les utilisateurs ayant le rôle COMPTABLE.
     */
    public List<User> findAll() throws SQLException {

        String sql = """
                SELECT id,
                       username,
                       nom,
                       prenom,
                       genre,
                       email,
                       telephone,
                       role
                FROM utilisateurs
                WHERE role = 'COMPTABLE'
                ORDER BY username
                """;

        List<User> comptables = new ArrayList<>();

        try (
                Connection cn = Database.getConnection();
                PreparedStatement ps = cn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()
        ) {

            while (rs.next()) {

                comptables.add(
                        new User(
                                rs.getInt("id"),
                                rs.getString("username"),
                                rs.getString("nom"),
                                rs.getString("prenom"),
                                null,
                                rs.getString("email"),
                                rs.getString("telephone"),
                                rs.getString("role")
                        )
                );
            }
        }

        return comptables;
    }

    /**
     * Crée un nouveau comptable avec un mot de passe provisoire aléatoire
     * (stocké sous forme de hash BCrypt).
     *
     * @return le mot de passe provisoire, à envoyer au comptable
     */
    public String create(
            String nom,
            String prenom,
            String email,
            String telephone
    ) throws SQLException {

        String sql = """
                INSERT INTO utilisateurs(
                    username,
                    nom,
                    prenom,
                    email,
                    telephone,
                    password_hash,
                    role,
                    actif
                )
                VALUES (?, ?, ?, ?, ?, ?, 'COMPTABLE', TRUE)
                """;

        String motDePasse = com.edumanage.util.MotDePasse.COMPTABLE;

        String passwordHash = BCrypt.hashpw(
                motDePasse,
                BCrypt.gensalt(10)
        );

        try (
                Connection cn = Database.getConnection();
                PreparedStatement ps = cn.prepareStatement(sql)
        ) {

            // L'email sert d'identifiant
            ps.setString(1, email);

            // Informations personnelles
            ps.setString(2, nom);
            ps.setString(3, prenom);
            ps.setString(4, email);
            ps.setString(5, telephone);

            // Mot de passe hashé
            ps.setString(6, passwordHash);

            ps.executeUpdate();
        }

        return motDePasse;
    }

    /**
     * Met à jour les informations d'un comptable.
     * L'identifiant de connexion suit l'adresse e-mail (comme à la création).
     */
    public void update(int id, String nom, String prenom, String email, String telephone) throws SQLException {

        String sql = """
                UPDATE utilisateurs
                SET nom = ?, prenom = ?, email = ?, username = ?, telephone = ?
                WHERE id = ?
                  AND role = 'COMPTABLE'
                """;

        try (
                Connection cn = Database.getConnection();
                PreparedStatement ps = cn.prepareStatement(sql)
        ) {
            ps.setString(1, nom);
            ps.setString(2, prenom);
            ps.setString(3, email);
            ps.setString(4, email);
            ps.setString(5, telephone);
            ps.setInt(6, id);
            ps.executeUpdate();
        }
    }

    /**
     * Vérifie si un identifiant ou un e-mail est déjà utilisé par un autre compte.
     */
    public boolean existsForOther(String email, int id) throws SQLException {

        String sql = """
                SELECT COUNT(*)
                FROM utilisateurs
                WHERE (username = ? OR email = ?)
                  AND id <> ?
                """;

        try (
                Connection cn = Database.getConnection();
                PreparedStatement ps = cn.prepareStatement(sql)
        ) {
            ps.setString(1, email);
            ps.setString(2, email);
            ps.setInt(3, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    /**
     * Supprime un comptable.
     */
    public void delete(int id) throws SQLException {

        String sql = """
                DELETE FROM utilisateurs
                WHERE id = ?
                  AND role = 'COMPTABLE'
                """;

        try (
                Connection cn = Database.getConnection();
                PreparedStatement ps = cn.prepareStatement(sql)
        ) {

            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    /**
     * Vérifie si un identifiant ou un email existe déjà.
     */
    public boolean exists(String email) throws SQLException {

        String sql = """
                SELECT COUNT(*)
                FROM utilisateurs
                WHERE username = ?
                   OR email = ?
                """;

        try (
                Connection cn = Database.getConnection();
                PreparedStatement ps = cn.prepareStatement(sql)
        ) {

            ps.setString(1, email);
            ps.setString(2, email);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }

                return false;
            }
        }
    }
}