package com.edumanage.util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.mindrot.jbcrypt.BCrypt;

import com.edumanage.config.Database;

/**
 * Crée (ou réinitialise) les comptes de démonstration.
 * Si le compte existe déjà, son mot de passe et son e-mail sont mis à jour.
 *
 * Lancement : mvn -q compile exec:java -Dexec.mainClass=com.edumanage.util.CreateRoleAccounts
 */
public class CreateRoleAccounts {

    public static void main(String[] args) throws SQLException {

        upsertAccount("admin", "admin@edumanage.local",
                "Admin", "EduManager", "ADMINISTRATEUR", "Admin123");

        upsertAccount("comptable@edumanage.local", "comptable@edumanage.local",
                "Comptable", "EduManager", "COMPTABLE", "comptable2026");

        upsertAccount("inscriptions@edumanage.local", "inscriptions@edumanage.local",
                "Gestionnaire", "Inscriptions et pédagogie", "GESTIONNAIRE_INSCRIPTIONS", "InsEdu@2026");

        upsertAccount("formateur@edumanage.local", "formateur@edumanage.local",
                "Formateur", "Démo", "FORMATEUR", "Formateur2026");

        upsertAccount("apprenant@edumanage.local", "apprenant@edumanage.local",
                "Apprenant", "Demo", "APPRENANT", "123456");
        ensureStudent("apprenant@edumanage.local", "Apprenant", "Demo");

        System.out.println("Traitement terminé.");
    }

    private static void upsertAccount(String username, String email, String nom,
                                      String prenom, String role, String password) throws SQLException {

        String hash = BCrypt.hashpw(password, BCrypt.gensalt(10));

        try (Connection c = Database.getConnection()) {
            Integer id = null;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT id FROM utilisateurs WHERE username = ? OR email = ? LIMIT 1")) {
                ps.setString(1, username);
                ps.setString(2, email);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) id = rs.getInt(1);
                }
            }

            if (id != null) {
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE utilisateurs SET email = ?, password_hash = ?, role = ?, actif = 1 WHERE id = ?")) {
                    ps.setString(1, email);
                    ps.setString(2, hash);
                    ps.setString(3, role);
                    ps.setInt(4, id);
                    ps.executeUpdate();
                }
                System.out.println("Compte mis à jour : " + email + " (" + role + ")");
            } else {
                try (PreparedStatement ps = c.prepareStatement("""
                        INSERT INTO utilisateurs (username, nom, prenom, email, password_hash, role, actif)
                        VALUES (?, ?, ?, ?, ?, ?, 1)
                        """)) {
                    ps.setString(1, username);
                    ps.setString(2, nom);
                    ps.setString(3, prenom);
                    ps.setString(4, email);
                    ps.setString(5, hash);
                    ps.setString(6, role);
                    ps.executeUpdate();
                }
                System.out.println("Compte créé : " + email + " (" + role + ")");
            }
        }
    }

    /** L'espace apprenant retrouve la fiche dans "apprenants" par l'e-mail du compte. */
    private static void ensureStudent(String email, String nom, String prenom) throws SQLException {
        try (Connection c = Database.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement("SELECT id FROM apprenants WHERE email = ?")) {
                ps.setString(1, email);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        System.out.println("Fiche apprenant déjà présente : " + email);
                        return;
                    }
                }
            }

            Integer cohortId = null;
            try (PreparedStatement ps = c.prepareStatement("SELECT id FROM cohortes ORDER BY id LIMIT 1");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) cohortId = rs.getInt(1);
            }
            if (cohortId == null) {
                System.out.println("Aucune cohorte en base : créez-en une, puis relancez pour la fiche apprenant.");
                return;
            }

            try (PreparedStatement ps = c.prepareStatement("""
                    INSERT INTO apprenants (matricule, nom, prenom, email, telephone, cohort_id)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """)) {
                ps.setString(1, "DEMO-APP-001");
                ps.setString(2, nom);
                ps.setString(3, prenom);
                ps.setString(4, email);
                ps.setString(5, "770000001");
                ps.setInt(6, cohortId);
                ps.executeUpdate();
            }
            System.out.println("Fiche apprenant créée : " + email + " (cohorte " + cohortId + ")");
        }
    }
}
