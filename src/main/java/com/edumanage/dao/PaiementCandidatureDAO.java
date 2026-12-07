package com.edumanage.dao;

import com.edumanage.config.Database;
import com.edumanage.model.PaiementCandidature;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class PaiementCandidatureDAO {

    /**
     * Récupère tous les versements d'une candidature.
     */
    public List<PaiementCandidature> findByCandidature(
            int candidatureId
    ) throws SQLException {

        String sql = """
                SELECT id, student_id AS candidature_id, montant_paye AS montant,
                       date_paiement, mode_paiement, reference AS reference_paiement,
                       enregistre_par
                FROM paiements
                WHERE student_id = ?
                  AND type_paiement = 'INSCRIPTION'
                ORDER BY date_paiement DESC, id DESC
                """;

        List<PaiementCandidature> paiements = new ArrayList<>();

        try (
                Connection c = Database.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)
        ) {
            ps.setInt(1, candidatureId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp timestamp =
                            rs.getTimestamp("date_paiement");

                    int utilisateurId = rs.getInt("enregistre_par");
                    Integer enregistrePar =
                            rs.wasNull() ? null : utilisateurId;

                    paiements.add(new PaiementCandidature(
                            rs.getInt("id"),
                            rs.getInt("candidature_id"),
                            rs.getDouble("montant"),
                            timestamp != null
                                    ? timestamp.toLocalDateTime()
                                    : null,
                            rs.getString("mode_paiement"),
                            rs.getString("reference_paiement"),
                            enregistrePar
                    ));
                }
            }
        }

        return paiements;
    }

    /**
     * Calcule le montant total versé pour une candidature.
     */
    public double totalPaye(int candidatureId) throws SQLException {

        String sql = """
                SELECT COALESCE(SUM(montant_paye), 0)
                FROM paiements
                WHERE student_id = ?
                  AND type_paiement = 'INSCRIPTION'
                """;

        try (
                Connection c = Database.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)
        ) {
            ps.setInt(1, candidatureId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble(1);
                }
            }
        }

        return 0.0;
    }

    /**
     * Calcule le solde restant à payer.
     */
    public double resteAPayer(int candidatureId) throws SQLException {

        String sql = """
                SELECT c.montant_a_payer
                       - COALESCE(SUM(p.montant_paye), 0) AS reste
                FROM apprenants c
                LEFT JOIN paiements p
                       ON p.student_id = c.id
                       AND p.type_paiement = 'INSCRIPTION'
                WHERE c.id = ?
                  AND c.statut_inscription IS NOT NULL
                GROUP BY c.id, c.montant_a_payer
                """;

        try (
                Connection c = Database.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)
        ) {
            ps.setInt(1, candidatureId);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException(
                            "Candidature introuvable : " + candidatureId
                    );
                }

                return Math.max(0.0, rs.getDouble("reste"));
            }
        }
    }

    /**
     * Enregistre un versement.
     *
     * Les modes autorisés doivent correspondre à l'ENUM SQL :
     * ESPECES, WAVE, ORANGE_MONEY, VIREMENT, CARTE, PAYTECH.
     */
    public int enregistrer(
            int candidatureId,
            double montant,
            String modePaiement,
            String referencePaiement,
            Integer utilisateurId
    ) throws SQLException {

        if (candidatureId <= 0) {
            throw new IllegalArgumentException(
                    "Identifiant de candidature invalide."
            );
        }

        if (!Double.isFinite(montant) || montant <= 0) {
            throw new IllegalArgumentException(
                    "Le montant du versement doit être positif."
            );
        }

        if (modePaiement == null ||
                !List.of(
                        "ESPECES",
                        "WAVE",
                        "ORANGE_MONEY",
                        "VIREMENT",
                        "CARTE",
                        "PAYTECH"
                ).contains(modePaiement)) {
            throw new IllegalArgumentException(
                    "Mode de paiement invalide."
            );
        }

        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);

            try {
                double montantDu;
                String statut;

                String candidatureSql = """
                        SELECT montant_a_payer, statut_inscription AS statut
                        FROM apprenants
                        WHERE id = ?
                          AND statut_inscription IS NOT NULL
                        FOR UPDATE
                        """;

                try (PreparedStatement ps =
                             c.prepareStatement(candidatureSql)) {

                    ps.setInt(1, candidatureId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException(
                                    "Candidature introuvable."
                            );
                        }

                        montantDu = rs.getDouble("montant_a_payer");
                        statut = rs.getString("statut");
                    }
                }

                if (!"VALIDEE".equals(statut)) {
                    throw new IllegalArgumentException(
                            "Seules les candidatures validées "
                                    + "peuvent recevoir un paiement."
                    );
                }

                String totalSql = """
                        SELECT COALESCE(SUM(montant_paye), 0)
                        FROM paiements
                        WHERE student_id = ?
                          AND type_paiement = 'INSCRIPTION'
                        """;

                double dejaPaye;

                try (PreparedStatement ps =
                             c.prepareStatement(totalSql)) {

                    ps.setInt(1, candidatureId);

                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        dejaPaye = rs.getDouble(1);
                    }
                }

                double reste = montantDu - dejaPaye;

                if (reste <= 0.001) {
                    throw new IllegalArgumentException(
                            "Cette candidature est déjà intégralement payée."
                    );
                }

                if (montant > reste + 0.001) {
                    throw new IllegalArgumentException(
                            "Le versement dépasse le solde restant : "
                                    + reste
                    );
                }

                String insertSql = """
                        INSERT INTO paiements
                        (student_id, type_paiement, montant_paye, date_paiement,
                         mode_paiement, reference, enregistre_par)
                        VALUES (?, 'INSCRIPTION', ?, ?, ?, ?, ?)
                        """;

                int id;

                try (PreparedStatement ps = c.prepareStatement(
                        insertSql, Statement.RETURN_GENERATED_KEYS)) {

                    ps.setInt(1, candidatureId);
                    ps.setBigDecimal(
                            2,
                            java.math.BigDecimal.valueOf(montant)
                    );
                    ps.setTimestamp(
                            3,
                            Timestamp.valueOf(LocalDateTime.now())
                    );
                    ps.setString(4, modePaiement);

                    if (referencePaiement == null ||
                            referencePaiement.isBlank()) {
                        ps.setNull(5, Types.VARCHAR);
                    } else {
                        ps.setString(5, referencePaiement.trim());
                    }

                    if (utilisateurId == null) {
                        ps.setNull(6, Types.INTEGER);
                    } else {
                        ps.setInt(6, utilisateurId);
                    }

                    ps.executeUpdate();

                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException(
                                    "Impossible de récupérer l'identifiant "
                                            + "du versement."
                            );
                        }

                        id = keys.getInt(1);
                    }
                }

                /*
                 * Le statut PAYEE est attribué uniquement lorsque
                 * le total enregistré atteint le montant demandé.
                 */
                double totalApresVersement = dejaPaye + montant;

                if (totalApresVersement >= montantDu - 0.001) {
                    String updateSql = """
                            UPDATE apprenants
                            SET statut_inscription = 'PAYEE',
                                date_decision = CURRENT_TIMESTAMP
                            WHERE id = ?
                              AND statut_inscription = 'VALIDEE'
                            """;

                    try (PreparedStatement ps =
                                 c.prepareStatement(updateSql)) {
                        ps.setInt(1, candidatureId);
                        ps.executeUpdate();
                    }
                }

                c.commit();
                return id;

            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }
}