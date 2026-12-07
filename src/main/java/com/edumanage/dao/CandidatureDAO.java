
package com.edumanage.dao;

import com.edumanage.config.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CandidatureDAO {

    public static class Candidature {
        public int id;
        public String nom;
        public String prenom;
        public String email;
        public String telephone;
        public String formation;
        public String statut;
        public double montant;
        public String dateCandidature;
        public int formationId;
        public double prixFormation;

        public Candidature(
                int id,
                String nom,
                String prenom,
                String email,
                String telephone,
                String formation,
                String statut,
                double montant,
                String dateCandidature) {

            this.id = id;
            this.nom = nom;
            this.prenom = prenom;
            this.email = email;
            this.telephone = telephone;
            this.formation = formation;
            this.statut = statut;
            this.montant = montant;
            this.dateCandidature = dateCandidature;
        }
    }

    public List<Candidature> rechercher(String recherche)
            throws SQLException {

        List<Candidature> liste = new ArrayList<>();

        String sql = """
            SELECT c.id, c.nom, c.prenom, c.email, c.telephone,
                   f.nom AS formation, c.statut_inscription AS statut,
                   c.montant_a_payer, c.date_candidature, c.formation_id,
                   f.prix AS prix_formation
            FROM apprenants c
            INNER JOIN formations f ON f.id = c.formation_id
            WHERE c.statut_inscription IS NOT NULL
              AND (c.nom LIKE ?
                   OR c.prenom LIKE ?
                   OR c.email LIKE ?)
            ORDER BY c.date_candidature DESC
            """;

        try (Connection connexion = Database.getConnection();
             PreparedStatement ps = connexion.prepareStatement(sql)) {

            String filtre = "%" +
                    (recherche == null ? "" : recherche.trim()) +
                    "%";

            ps.setString(1, filtre);
            ps.setString(2, filtre);
            ps.setString(3, filtre);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new Candidature(
                            rs.getInt("id"),
                            rs.getString("nom"),
                            rs.getString("prenom"),
                            rs.getString("email"),
                            rs.getString("telephone"),
                            rs.getString("formation"),
                            rs.getString("statut"),
                            rs.getDouble("montant_a_payer"),
                            rs.getString("date_candidature")
                    ));
                    liste.get(liste.size() - 1).formationId = rs.getInt("formation_id");
                    liste.get(liste.size() - 1).prixFormation = rs.getDouble("prix_formation");
                }
            }
        }

        return liste;
    }

    /**
     * Valide une candidature en attente et fixe le montant à payer.
     */
    public boolean valider(int id, int gestionnaireId, double montant)
            throws SQLException {

        if (!Double.isFinite(montant) || montant <= 0) {
            throw new IllegalArgumentException("Le montant à payer doit être supérieur à zéro.");
        }

        String sql = """
            UPDATE apprenants
            SET statut_inscription = 'VALIDEE',
                montant_a_payer = ?,
                date_decision = NOW(),
                traite_par = ?
            WHERE id = ?
              AND statut_inscription = 'EN_ATTENTE'
            """;

        try (Connection connexion = Database.getConnection()) {
            connexion.setAutoCommit(false);
            try {
                // Verrouille la formation : deux validations simultanées ne peuvent pas
                // dépasser la capacité.
                verifierCapacite(connexion, id);

                boolean ok;
                try (PreparedStatement ps = connexion.prepareStatement(sql)) {
                    ps.setBigDecimal(1, java.math.BigDecimal.valueOf(montant));
                    ps.setInt(2, gestionnaireId);
                    ps.setInt(3, id);
                    ok = ps.executeUpdate() == 1;
                }
                connexion.commit();
                return ok;
            } catch (SQLException | RuntimeException e) {
                connexion.rollback();
                throw e;
            } finally {
                connexion.setAutoCommit(true);
            }
        }
    }

    /** Levée quand la formation demandée n'a plus de place. */
    public static class CapaciteAtteinteException extends IllegalStateException {
        public final String formation;
        public final int capacite;

        public CapaciteAtteinteException(String formation, int capacite) {
            super("La capacité de la formation « " + formation + " » (" + capacite
                    + " places) est atteinte.");
            this.formation = formation;
            this.capacite = capacite;
        }
    }

    /** Motif de rejet proposé quand la formation est complète. */
    public static String motifCapaciteAtteinte(String formation) {
        return "La formation « " + formation + " » a atteint sa capacité maximale d'accueil : "
                + "il n'y a plus de place disponible pour cette session.";
    }

    private void verifierCapacite(Connection connexion, int candidatureId) throws SQLException {
        String sql = """
            SELECT f.id, f.nom, f.capacite
            FROM apprenants a
            JOIN formations f ON f.id = a.formation_id
            WHERE a.id = ?
            FOR UPDATE
            """;
        try (PreparedStatement ps = connexion.prepareStatement(sql)) {
            ps.setInt(1, candidatureId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return;
                Integer capacite = rs.getObject("capacite", Integer.class);
                if (capacite == null) return;
                int occupees = FormationDAO.placesOccupees(connexion, rs.getInt("id"));
                if (occupees >= capacite) {
                    throw new CapaciteAtteinteException(rs.getString("nom"), capacite);
                }
            }
        }
    }

    /**
     * Reprend le prix actuel de la formation comme montant à payer, tant que le candidat
     * validé n'a encore rien versé (prix corrigé par le gestionnaire après la validation).
     *
     * @return le montant à payer après mise à jour
     */
    public double actualiserMontantSiAucunVersement(int id) throws SQLException {
        String update = """
            UPDATE apprenants a
            JOIN formations f ON f.id = a.formation_id
            SET a.montant_a_payer = f.prix
            WHERE a.id = ?
              AND a.statut_inscription = 'VALIDEE'
              AND f.prix > 0
              AND NOT EXISTS (
                  SELECT 1 FROM paiements p
                  WHERE p.student_id = a.id AND p.type_paiement = 'INSCRIPTION')
            """;

        try (Connection connexion = Database.getConnection()) {
            try (PreparedStatement ps = connexion.prepareStatement(update)) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = connexion.prepareStatement(
                    "SELECT montant_a_payer FROM apprenants WHERE id = ?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getDouble(1) : 0;
                }
            }
        }
    }

    /**
     * Le comptable transmet à l'administrateur un candidat qui a tout payé.
     */
    public boolean transmettre(int id, int comptableId) throws SQLException {
        String sql = """
            UPDATE apprenants
            SET statut_inscription = 'TRANSMISE',
                date_decision = NOW(),
                traite_par = ?
            WHERE id = ?
              AND statut_inscription = 'PAYEE'
            """;

        try (Connection connexion = Database.getConnection();
             PreparedStatement ps = connexion.prepareStatement(sql)) {
            ps.setInt(1, comptableId);
            ps.setInt(2, id);
            return ps.executeUpdate() == 1;
        }
    }

    /** Nombre de candidatures ayant ce statut (pour les notifications des tableaux de bord). */
    public int compter(String statut) throws SQLException {
        String sql = "SELECT COUNT(*) FROM apprenants WHERE statut_inscription = ?";

        try (Connection connexion = Database.getConnection();
             PreparedStatement ps = connexion.prepareStatement(sql)) {
            ps.setString(1, statut);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /**
     * L'administrateur inscrit un candidat transmis : il lui attribue un matricule
     * et une cohorte (le candidat devient apprenant) et crée son compte APPRENANT.
     *
     * @return le mot de passe provisoire généré (à envoyer au candidat)
     */
    public String creerCompte(int id, String matricule, int cohortId) throws SQLException {
        if (matricule == null || matricule.isBlank()) {
            throw new IllegalArgumentException("Le matricule est obligatoire.");
        }

        String motDePasse = com.edumanage.util.MotDePasse.APPRENANT;
        String hash = org.mindrot.jbcrypt.BCrypt.hashpw(motDePasse, org.mindrot.jbcrypt.BCrypt.gensalt(10));

        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                String nom;
                String prenom;
                String email;
                String telephone;

                try (PreparedStatement ps = c.prepareStatement("""
                        SELECT nom, prenom, email, telephone
                        FROM apprenants
                        WHERE id = ? AND statut_inscription = 'TRANSMISE'
                        FOR UPDATE
                        """)) {
                    ps.setInt(1, id);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException(
                                    "Ce candidat n'est plus en attente de création de compte.");
                        }
                        nom = rs.getString("nom");
                        prenom = rs.getString("prenom");
                        email = rs.getString("email");
                        telephone = rs.getString("telephone");
                    }
                }

                if (email == null || email.isBlank()) {
                    throw new IllegalArgumentException("Le candidat n'a pas d'adresse e-mail.");
                }

                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT 1 FROM utilisateurs WHERE username = ? OR email = ?")) {
                    ps.setString(1, email);
                    ps.setString(2, email);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            throw new IllegalArgumentException(
                                    "Un compte utilise déjà l'adresse " + email + ".");
                        }
                    }
                }

                try (PreparedStatement ps = c.prepareStatement("""
                        UPDATE apprenants
                        SET matricule = ?, cohort_id = ?, statut_inscription = 'INSCRITE'
                        WHERE id = ?
                        """)) {
                    ps.setString(1, matricule.trim());
                    ps.setInt(2, cohortId);
                    ps.setInt(3, id);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = c.prepareStatement("""
                        INSERT INTO utilisateurs
                            (username, nom, prenom, email, telephone, password_hash, role, actif)
                        VALUES (?, ?, ?, ?, ?, ?, 'APPRENANT', 1)
                        """)) {
                    ps.setString(1, email);
                    ps.setString(2, nom);
                    ps.setString(3, prenom);
                    ps.setString(4, email);
                    ps.setString(5, telephone);
                    ps.setString(6, hash);
                    ps.executeUpdate();
                }

                c.commit();
                return motDePasse;

            } catch (java.sql.SQLIntegrityConstraintViolationException e) {
                c.rollback();
                throw new IllegalArgumentException(
                        "Ce matricule est déjà utilisé, choisissez-en un autre.", e);
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    /** Propose un matricule libre du type EDU-2026-0001. */
    public String proposerMatricule() throws SQLException {
        String prefixe = "EDU-" + java.time.Year.now().getValue() + "-";
        String sql = "SELECT COUNT(*) FROM apprenants WHERE matricule LIKE ?";

        try (Connection connexion = Database.getConnection();
             PreparedStatement ps = connexion.prepareStatement(sql)) {
            ps.setString(1, prefixe + "%");
            int n;
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                n = rs.getInt(1);
            }
            // On avance jusqu'à trouver un numéro libre.
            try (PreparedStatement check = connexion.prepareStatement(
                    "SELECT 1 FROM apprenants WHERE matricule = ?")) {
                while (true) {
                    String candidat = prefixe + String.format("%04d", ++n);
                    check.setString(1, candidat);
                    try (ResultSet rs = check.executeQuery()) {
                        if (!rs.next()) return candidat;
                    }
                }
            }
        }
    }

    public boolean rejeter(
            int id,
            int gestionnaireId,
            String motif) throws SQLException {

        if (motif == null || motif.isBlank()) {
            throw new SQLException(
                    "Le motif du rejet est obligatoire."
            );
        }

        String sql = """
            UPDATE apprenants
            SET statut_inscription = 'REJETEE',
                motif_rejet = ?,
                date_decision = NOW(),
                traite_par = ?
            WHERE id = ?
              AND statut_inscription = 'EN_ATTENTE'
            """;

        try (Connection connexion = Database.getConnection();
             PreparedStatement ps = connexion.prepareStatement(sql)) {

            ps.setString(1, motif.trim());
            ps.setInt(2, gestionnaireId);
            ps.setInt(3, id);

            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Fixe le montant total à payer d'une candidature validée.
     */
    public boolean definirMontant(int id, double montant) throws SQLException {
        if (!Double.isFinite(montant) || montant <= 0) {
            throw new IllegalArgumentException("Le montant doit être supérieur à zéro.");
        }

        String sql = """
            UPDATE apprenants
            SET montant_a_payer = ?
            WHERE id = ?
              AND statut_inscription = 'VALIDEE'
            """;

        try (Connection connexion = Database.getConnection();
             PreparedStatement ps = connexion.prepareStatement(sql)) {
            ps.setBigDecimal(1, java.math.BigDecimal.valueOf(montant));
            ps.setInt(2, id);
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Enregistre une nouvelle candidature publique.
     * Les candidatures sont créées avec le statut EN_ATTENTE.
     */
    public int creer(String nom, String prenom, String email,
                     String telephone, int formationId) throws SQLException {
        if (nom == null || nom.isBlank()
                || prenom == null || prenom.isBlank()
                || email == null || email.isBlank()
                || telephone == null || telephone.isBlank()
                || formationId <= 0) {
            throw new IllegalArgumentException("Veuillez remplir tous les champs obligatoires.");
        }

        String sql = """
            INSERT INTO apprenants
                (nom, prenom, email, telephone, formation_id, statut_inscription,
                 montant_a_payer, date_candidature)
            VALUES (?, ?, ?, ?, ?, 'EN_ATTENTE', 0, NOW())
            """;

        try (Connection connexion = Database.getConnection();
             PreparedStatement ps = connexion.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nom.trim());
            ps.setString(2, prenom.trim());
            ps.setString(3, email.trim());
            ps.setString(4, telephone.trim());
            ps.setInt(5, formationId);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        } catch (java.sql.SQLIntegrityConstraintViolationException ex) {
            // Les candidatures sont stockées dans "apprenants" : e-mail et téléphone y sont uniques.
            throw new IllegalArgumentException(
                    "Un dossier existe déjà avec cet e-mail ou ce numéro de téléphone.", ex);
        }
        throw new SQLException("La candidature a été enregistrée, mais son identifiant n'a pas été récupéré.");
    }

}
