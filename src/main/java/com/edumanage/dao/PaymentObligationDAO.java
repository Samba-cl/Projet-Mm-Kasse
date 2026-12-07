
package com.edumanage.dao;

import com.edumanage.config.Database;
import com.edumanage.model.PaymentObligation;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Obligations de paiement PayTech.
 * Stockées dans la table "paiements" avec type_paiement = 'OBLIGATION'.
 * Le candidat ou l'apprenant concerné est la ligne "apprenants" liée par student_id.
 */
public class PaymentObligationDAO {

    private static final String SELECT_OBLIGATION = """
            SELECT p.id, p.reference, p.montant_du, p.devise, p.statut,
                   p.student_id, p.date_creation, p.date_paiement,
                   a.nom, a.prenom, a.email, a.telephone,
                   f.nom AS formation_nom
            FROM paiements p
            JOIN apprenants a ON a.id = p.student_id
            LEFT JOIN cohortes co ON co.id = a.cohort_id
            LEFT JOIN formations f ON f.id = COALESCE(a.formation_id, co.formation_id)
            WHERE p.type_paiement = 'OBLIGATION'
            """;

    /**
     * Crée une obligation de paiement pour un candidat ou un apprenant.
     */
    public int save(
            String inscriptionReference,
            int studentId,
            BigDecimal montantDu
    ) throws SQLException {

        if (montantDu == null || montantDu.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Le montant doit être supérieur à zéro.");
        }

        String sql = """
            INSERT INTO paiements
            (student_id, type_paiement, reference, montant_du, montant_paye, statut)
            VALUES (?, 'OBLIGATION', ?, ?, 0, 'EN ATTENTE')
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql, PreparedStatement.RETURN_GENERATED_KEYS)) {

            statement.setInt(1, studentId);
            statement.setString(2, inscriptionReference);
            statement.setBigDecimal(3, montantDu);

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        throw new SQLException("Impossible de récupérer l'identifiant de l'obligation.");
    }

    /**
     * Recherche une obligation par sa référence d'inscription.
     */
    public Integer findIdByReference(String inscriptionReference)
            throws SQLException {

        String sql = """
            SELECT id
            FROM paiements
            WHERE type_paiement = 'OBLIGATION'
              AND reference = ?
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, inscriptionReference);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getInt("id");
                }
            }
        }

        return null;
    }

    /**
     * Récupère une obligation par son identifiant.
     */
    public PaymentObligation findById(int id) throws SQLException {

        String sql = SELECT_OBLIGATION + " AND p.id = ?";

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return mapObligation(result);
                }
            }
        }

        return null;
    }

    /**
     * Récupère toutes les obligations.
     */
    public List<PaymentObligation> findAll() throws SQLException {

        List<PaymentObligation> obligations = new ArrayList<>();

        String sql = SELECT_OBLIGATION + " ORDER BY p.date_creation DESC";

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                obligations.add(mapObligation(result));
            }
        }

        return obligations;
    }

    /**
     * Met à jour le statut d'une obligation.
     */
    public boolean updateStatut(int id, String statut) throws SQLException {

        if (!List.of("EN ATTENTE", "PAYÉ", "ÉCHOUÉ", "ANNULÉ")
                .contains(statut)) {
            throw new IllegalArgumentException("Statut invalide.");
        }

        String sql = """
            UPDATE paiements
            SET statut = ?,
                date_paiement = CASE
                    WHEN ? = 'PAYÉ' THEN CURRENT_TIMESTAMP
                    ELSE date_paiement
                END
            WHERE id = ?
              AND type_paiement = 'OBLIGATION'
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, statut);
            statement.setString(2, statut);
            statement.setInt(3, id);

            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Convertit une ligne SQL en objet PaymentObligation.
     */
    private PaymentObligation mapObligation(ResultSet result)
            throws SQLException {

        Timestamp creation = result.getTimestamp("date_creation");
        Timestamp paiement = result.getTimestamp("date_paiement");

        return new PaymentObligation(
                result.getInt("id"),
                result.getString("reference"),
                result.getString("nom"),
                result.getString("prenom"),
                result.getString("email"),
                result.getString("telephone"),
                result.getString("formation_nom"),
                result.getBigDecimal("montant_du"),
                result.getString("devise"),
                result.getString("statut"),
                result.getInt("student_id"),
                creation != null ? creation.toLocalDateTime() : null,
                paiement != null ? paiement.toLocalDateTime() : null
        );
    }
}
