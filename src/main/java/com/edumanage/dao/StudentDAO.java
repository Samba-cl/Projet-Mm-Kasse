package com.edumanage.dao;

import com.edumanage.config.Database;
import com.edumanage.model.Student;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class StudentDAO {

    /**
     * Rechercher des apprenants par matricule, nom, prénom ou email.
     */
    public List<Student> search(String term) throws SQLException {

        String sql = """
            SELECT id, matricule, nom, prenom, email, telephone, cohort_id
            FROM apprenants
            WHERE cohort_id IS NOT NULL
              AND (matricule LIKE ?
                   OR nom LIKE ?
                   OR prenom LIKE ?
                   OR email LIKE ?)
            ORDER BY nom, prenom
            """;

        String recherche = "%" + (term == null ? "" : term.trim()) + "%";
        List<Student> apprenants = new ArrayList<>();

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            for (int i = 1; i <= 4; i++) {
                ps.setString(i, recherche);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    apprenants.add(new Student(
                            rs.getInt("id"),
                            rs.getString("matricule"),
                            rs.getString("nom"),
                            rs.getString("prenom"),
                            rs.getString("email"),
                            rs.getString("telephone"),
                            rs.getInt("cohort_id")
                    ));
                }
            }
        }

        return apprenants;
    }

    /**
     * Retrouver un apprenant à partir de son adresse email.
     */
    public Student findByEmail(String email) throws SQLException {

        if (email == null || email.isBlank()) {
            return null;
        }

        String sql = """
            SELECT id, matricule, nom, prenom, email, telephone, cohort_id
            FROM apprenants
            WHERE email = ?
              AND cohort_id IS NOT NULL
            LIMIT 1
            """;

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, email.trim());

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    return null;
                }

                return new Student(
                        rs.getInt("id"),
                        rs.getString("matricule"),
                        rs.getString("nom"),
                        rs.getString("prenom"),
                        rs.getString("email"),
                        rs.getString("telephone"),
                        rs.getInt("cohort_id")
                );
            }
        }
    }

    /**
     * Enregistrer un nouvel apprenant ou modifier un apprenant existant.
     *
     * La création d'un nouvel apprenant et de son compte utilisateur
     * est réalisée dans une même transaction.
     */
    public String save(Student s) throws SQLException {

        if (s == null) {
            throw new SQLException("Les informations de l'apprenant sont obligatoires.");
        }

        validerApprenant(s);

        if (s.id() != 0) {
            modifierApprenant(s);
            return null;
        }
        return creerApprenant(s);
    }

    /**
     * Valider les informations de l'apprenant.
     */
    private void validerApprenant(Student s) throws SQLException {

        if (s.matricule() == null || s.matricule().isBlank()) {
            throw new SQLException("Le matricule est obligatoire.");
        }

        if (s.nom() == null || s.nom().isBlank()) {
            throw new SQLException("Le nom de l'apprenant est obligatoire.");
        }

        if (s.prenom() == null || s.prenom().isBlank()) {
            throw new SQLException("Le prénom de l'apprenant est obligatoire.");
        }

        if (s.email() == null || s.email().isBlank()) {
            throw new SQLException("L'adresse email est obligatoire.");
        }

        if (!s.email().trim().matches(
                "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            throw new SQLException("L'adresse email n'est pas valide.");
        }

        if (s.cohortId() <= 0) {
            throw new SQLException("Veuillez sélectionner une cohorte valide.");
        }
    }

    /**
     * Modifier les informations d'un apprenant existant.
     *
     * Cette méthode conserve le comportement actuel :
     * elle modifie la table apprenants uniquement.
     */
    private void modifierApprenant(Student s) throws SQLException {

        String sql = """
            UPDATE apprenants
            SET matricule = ?,
                nom = ?,
                prenom = ?,
                email = ?,
                telephone = ?,
                cohort_id = ?
            WHERE id = ?
            """;

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, s.matricule().trim());
            ps.setString(2, s.nom().trim());
            ps.setString(3, s.prenom().trim());
            ps.setString(4, s.email().trim());

            if (s.telephone() == null || s.telephone().isBlank()) {
                ps.setNull(5, Types.VARCHAR);
            } else {
                ps.setString(5, s.telephone().trim());
            }

            ps.setInt(6, s.cohortId());
            ps.setInt(7, s.id());

            int lignesModifiees = ps.executeUpdate();

            if (lignesModifiees == 0) {
                throw new SQLException("L'apprenant à modifier est introuvable.");
            }
        }
    }

    /**
     * Créer un apprenant et son compte utilisateur.
     *
     * @return le mot de passe provisoire généré, à envoyer à l'apprenant
     */
    private String creerApprenant(Student s) throws SQLException {

        String email = s.email().trim();

        String studentSql = """
            INSERT INTO apprenants
                (matricule, nom, prenom, email, telephone, cohort_id)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

        /*
         * IMPORTANT :
         * Nous renseignons également les informations personnelles
         * dans users, au lieu de laisser ces colonnes à NULL.
         */
        String userSql = """
            INSERT INTO utilisateurs
                (username, nom, prenom, email, telephone,
                 password_hash, role, actif)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

        // Mot de passe provisoire aléatoire, envoyé à l'apprenant par e-mail.
        String motDePasseInitial = com.edumanage.util.MotDePasse.APPRENANT;

        String passwordHash = BCrypt.hashpw(
                motDePasseInitial,
                BCrypt.gensalt(10)
        );

        try (Connection c = Database.getConnection()) {

            boolean autoCommitInitial = c.getAutoCommit();

            try {
                c.setAutoCommit(false);

                // 1. Vérifier si un compte utilise déjà cet email.
                verifierEmailDisponible(c, email);

                // 2. Créer l'apprenant.
                try (PreparedStatement ps = c.prepareStatement(
                        studentSql,
                        Statement.RETURN_GENERATED_KEYS)) {

                    ps.setString(1, s.matricule().trim());
                    ps.setString(2, s.nom().trim());
                    ps.setString(3, s.prenom().trim());
                    ps.setString(4, email);

                    if (s.telephone() == null || s.telephone().isBlank()) {
                        ps.setNull(5, Types.VARCHAR);
                    } else {
                        ps.setString(5, s.telephone().trim());
                    }

                    ps.setInt(6, s.cohortId());

                    int lignesInserees = ps.executeUpdate();

                    if (lignesInserees != 1) {
                        throw new SQLException(
                                "La création de l'apprenant a échoué."
                        );
                    }
                }

                // 3. Créer le compte utilisateur correspondant.
                try (PreparedStatement ps = c.prepareStatement(userSql)) {

                    ps.setString(1, email);
                    ps.setString(2, s.nom().trim());
                    ps.setString(3, s.prenom().trim());
                    ps.setString(4, email);

                    if (s.telephone() == null || s.telephone().isBlank()) {
                        ps.setNull(5, Types.VARCHAR);
                    } else {
                        ps.setString(5, s.telephone().trim());
                    }

                    ps.setString(6, passwordHash);
                    ps.setString(7, "APPRENANT");
                    ps.setInt(8, 1);

                    int comptesCrees = ps.executeUpdate();

                    if (comptesCrees != 1) {
                        throw new SQLException(
                                "La création du compte utilisateur a échoué."
                        );
                    }
                }

                // 4. Valider les deux opérations.
                c.commit();

                return motDePasseInitial;

            } catch (SQLException | RuntimeException ex) {

                // Annuler les deux insertions si une opération échoue.
                try {
                    c.rollback();
                } catch (SQLException rollbackException) {
                    ex.addSuppressed(rollbackException);
                }

                throw ex;

            } finally {

                try {
                    c.setAutoCommit(autoCommitInitial);
                } catch (SQLException ex) {
                    // La connexion sera fermée par try-with-resources.
                }
            }
        }
    }

    /**
     * Vérifier si l'adresse email est déjà utilisée par un compte.
     */
    private void verifierEmailDisponible(
            Connection c,
            String email
    ) throws SQLException {

        String sql = """
            SELECT id
            FROM utilisateurs
            WHERE username = ? OR email = ?
            LIMIT 1
            """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, email);
            ps.setString(2, email);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    throw new SQLException(
                            "Un compte utilisateur utilise déjà cette adresse email."
                    );
                }
            }
        }
    }

    /**
     * Supprimer un apprenant.
     *
     * Le comportement actuel est conservé.
     */
    public void delete(int id) throws SQLException {

        String sql = "DELETE FROM apprenants WHERE id = ?";

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, id);

            int lignesSupprimees = ps.executeUpdate();

            if (lignesSupprimees == 0) {
                throw new SQLException("L'apprenant à supprimer est introuvable.");
            }
        }
    }
}