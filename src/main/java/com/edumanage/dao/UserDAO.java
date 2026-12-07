package com.edumanage.dao;

import com.edumanage.config.Database;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class UserDAO {

    /**
     * Crée un compte comptable.
     *
     * Le mot de passe est enregistré sous forme
     * de hash BCrypt et jamais en clair.
     */
    public void createComptable(
            String username,
            String password,
            String nom,
            String prenom,
            String genre,
            String email,
            String telephone
    ) throws Exception {

        String sql = """
                INSERT INTO utilisateurs (
                    username,
                    password_hash,
                    nom,
                    prenom,
                    genre,
                    email,
                    telephone,
                    role,
                    actif
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, 'COMPTABLE', TRUE)
                """;

        String passwordHash =
                BCrypt.hashpw(
                        password,
                        BCrypt.gensalt(10)
                );

        try (
                Connection c =
                        Database.getConnection();

                PreparedStatement ps =
                        c.prepareStatement(sql)
        ) {

            ps.setString(1, username);
            ps.setString(2, passwordHash);
            ps.setString(3, nom);
            ps.setString(4, prenom);
            ps.setString(5, genre);
            ps.setString(6, email);
            ps.setString(7, telephone);

            ps.executeUpdate();
        }
    }

    /**
     * Désactive un compte comptable.
     *
     * Le compte n'est pas supprimé physiquement de la base.
     * Il devient simplement inactif et ne pourra plus se connecter.
     */
    public void desactiverComptable(int id) throws Exception {

        String sql = """
                UPDATE utilisateurs
                SET actif = FALSE
                WHERE id = ?
                  AND role = 'COMPTABLE'
                """;

        try (
                Connection c =
                        Database.getConnection();

                PreparedStatement ps =
                        c.prepareStatement(sql)
        ) {

            ps.setInt(1, id);

            ps.executeUpdate();
        }
    }

    /**
     * Modifie le mot de passe d'un utilisateur.
     *
     * Vérifie d'abord l'ancien mot de passe avec BCrypt,
     * puis enregistre le nouveau mot de passe sous forme de hash.
     *
     * @return true si le mot de passe a été modifié,
     *         false si l'ancien mot de passe est incorrect
     */
    public boolean changerMotDePasse(
            int userId,
            String ancienMotDePasse,
            String nouveauMotDePasse
    ) throws Exception {

        String selectSql = """
                SELECT password_hash
                FROM utilisateurs
                WHERE id = ?
                  AND role = 'COMPTABLE'
                  AND actif = TRUE
                """;

        String updateSql = """
                UPDATE utilisateurs
                SET password_hash = ?
                WHERE id = ?
                  AND role = 'COMPTABLE'
                  AND actif = TRUE
                """;

        try (
                Connection c =
                        Database.getConnection();

                PreparedStatement selectPs =
                        c.prepareStatement(selectSql)
        ) {

            selectPs.setInt(1, userId);

            try (ResultSet rs = selectPs.executeQuery()) {

                if (!rs.next()) {
                    return false;
                }

                String passwordHash =
                        rs.getString("password_hash");

                if (passwordHash == null
                        || !BCrypt.checkpw(
                                ancienMotDePasse,
                                passwordHash
                        )) {

                    return false;
                }
            }
        }

        String nouveauHash =
                BCrypt.hashpw(
                        nouveauMotDePasse,
                        BCrypt.gensalt(10)
                );

        try (
                Connection c =
                        Database.getConnection();

                PreparedStatement updatePs =
                        c.prepareStatement(updateSql)
        ) {

            updatePs.setString(1, nouveauHash);
            updatePs.setInt(2, userId);

            return updatePs.executeUpdate() == 1;
        }
    }
}
