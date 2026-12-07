
package com.edumanage.util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import org.mindrot.jbcrypt.BCrypt;

import com.edumanage.config.Database;

public class VerifyRolePasswords {

    public static void main(String[] args) throws Exception {

        verify("admin@edumanage.local", "Admin123");
        verify("comptable@edumanage.local", "comptable2026");
        verify("apprenant@edumanage.local", "123456");
        verify("inscriptions@edumanage.local", "InsEdu@2026");
        verify("formateur@edumanage.local", "Formateur2026");
    }

    private static void verify(String email, String password)
            throws Exception {

        String sql = """
            SELECT password_hash
            FROM utilisateurs
            WHERE email = ?
              AND actif = 1
            """;

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    System.out.println(email + " : COMPTE INTROUVABLE");
                    return;
                }

                String hash = rs.getString("password_hash");

                boolean valid = hash != null
                        && BCrypt.checkpw(password, hash);

                System.out.println(email + " : "
                        + (valid ? "MOT DE PASSE VALIDE"
                                 : "MOT DE PASSE INVALIDE"));
            }
        }
    }
}
