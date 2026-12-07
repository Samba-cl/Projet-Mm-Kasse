
package com.edumanage.dao;

import com.edumanage.config.Database;
import com.edumanage.model.PaymentTransaction;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Transactions PayTech.
 * Stockées dans la table "paiements" avec type_paiement = 'TRANSACTION' ;
 * parent_id pointe vers l'obligation (type_paiement = 'OBLIGATION').
 */
public class PaymentTransactionDAO {

    private static final String SELECT_TRANSACTION = """
            SELECT id, parent_id AS obligation_id, reference,
                   montant_paye AS montant, mode_paiement AS moyen_paiement,
                   statut, date_creation, date_confirmation
            FROM paiements
            WHERE type_paiement = 'TRANSACTION'
            """;

    public void save(PaymentTransaction transaction) throws SQLException {

        String sql = """
            INSERT INTO paiements
            (student_id, type_paiement, parent_id, reference, montant_paye, devise,
             mode_paiement, statut, date_creation, date_confirmation)
            SELECT o.student_id, 'TRANSACTION', o.id, ?, ?, 'XOF', ?, ?, ?, ?
            FROM paiements o
            WHERE o.id = ?
              AND o.type_paiement = 'OBLIGATION'
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, transaction.reference());
            statement.setBigDecimal(2, transaction.montant());
            statement.setString(3, transaction.moyenPaiement());
            statement.setString(4, transaction.statut());
            statement.setTimestamp(
                    5, Timestamp.valueOf(transaction.dateCreation())
            );

            if (transaction.dateConfirmation() != null) {
                statement.setTimestamp(
                        6, Timestamp.valueOf(transaction.dateConfirmation())
                );
            } else {
                statement.setNull(6, java.sql.Types.TIMESTAMP);
            }

            statement.setInt(7, transaction.obligationId());

            if (statement.executeUpdate() == 0) {
                throw new SQLException(
                        "Obligation de paiement introuvable : "
                                + transaction.obligationId()
                );
            }
        }
    }

    public List<PaymentTransaction> findByObligation(int obligationId)
            throws SQLException {

        List<PaymentTransaction> transactions = new ArrayList<>();

        String sql = SELECT_TRANSACTION + """
              AND parent_id = ?
            ORDER BY date_creation DESC
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, obligationId);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    transactions.add(mapTransaction(result));
                }
            }
        }

        return transactions;
    }

    /**
     * Recherche une transaction par sa référence.
     */
    public PaymentTransaction findByReference(String reference)
            throws SQLException {

        String sql = SELECT_TRANSACTION + " AND reference = ?";

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, reference);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return mapTransaction(result);
                }
            }
        }

        return null;
    }

    /**
     * Transactions PayTech encore EN ATTENTE pour un candidat / apprenant.
     */
    public List<PaymentTransaction> findEnAttenteParApprenant(int studentId)
            throws SQLException {

        List<PaymentTransaction> transactions = new ArrayList<>();

        String sql = SELECT_TRANSACTION + """
              AND student_id = ?
              AND statut = 'EN ATTENTE'
            ORDER BY date_creation
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, studentId);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    transactions.add(mapTransaction(result));
                }
            }
        }

        return transactions;
    }

    /**
     * Identifiants des candidats / apprenants ayant au moins un paiement PayTech EN ATTENTE.
     */
    public List<Integer> apprenantsAvecPaiementEnAttente() throws SQLException {
        List<Integer> ids = new ArrayList<>();

        String sql = """
            SELECT DISTINCT student_id
            FROM paiements
            WHERE type_paiement = 'TRANSACTION'
              AND statut = 'EN ATTENTE'
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                ids.add(result.getInt(1));
            }
        }

        return ids;
    }

    /**
     * Met à jour le statut d'une transaction.
     * À appeler uniquement après vérification de la notification PayTech.
     */
    public boolean updateStatut(
            String reference,
            String statut,
            String moyenPaiement
    ) throws SQLException {

        if (!List.of("EN ATTENTE", "PAYÉ", "ÉCHOUÉ", "ANNULÉ")
                .contains(statut)) {
            throw new IllegalArgumentException("Statut invalide.");
        }

        String sql = """
            UPDATE paiements
            SET statut = ?,
                mode_paiement = COALESCE(?, mode_paiement),
                date_confirmation = CASE
                    WHEN ? = 'PAYÉ' THEN CURRENT_TIMESTAMP
                    ELSE date_confirmation
                END
            WHERE type_paiement = 'TRANSACTION'
              AND reference = ?
              AND statut = 'EN ATTENTE'
            """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, statut);
            statement.setString(2, moyenPaiement);
            statement.setString(3, statut);
            statement.setString(4, reference);

            return statement.executeUpdate() > 0;
        }
    }

    private PaymentTransaction mapTransaction(ResultSet result)
            throws SQLException {

        Timestamp creation = result.getTimestamp("date_creation");
        Timestamp confirmation = result.getTimestamp("date_confirmation");

        return new PaymentTransaction(
                result.getInt("id"),
                result.getInt("obligation_id"),
                result.getString("reference"),
                result.getBigDecimal("montant"),
                result.getString("moyen_paiement"),
                result.getString("statut"),
                creation.toLocalDateTime(),
                confirmation != null
                        ? confirmation.toLocalDateTime()
                        : null
        );
    }
}
