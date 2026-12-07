package com.edumanage.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import com.edumanage.config.Database;
import com.edumanage.model.Payment;

public class PaymentDAO {

    /**
     * Récupère tous les paiements.
     */
    public List<Payment> findAll() throws SQLException {

        String sql = """
                SELECT id, student_id, montant_du, montant_paye,
                       date_paiement, mode_paiement
                FROM paiements
                WHERE type_paiement = 'SCOLARITE'
                ORDER BY date_paiement DESC, id DESC
                """;

        List<Payment> list = new ArrayList<>();

        try (
                Connection c = Database.getConnection();
                PreparedStatement ps = c.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()
        ) {
            while (rs.next()) {
                Date date = rs.getDate("date_paiement");

                list.add(new Payment(
                        rs.getInt("id"),
                        rs.getInt("student_id"),
                        rs.getDouble("montant_du"),
                        rs.getDouble("montant_paye"),
                        date != null ? date.toLocalDate() : null,
                        rs.getString("mode_paiement")
                ));
            }
        }

        return list;
    }

    /**
     * Recherche des paiements par nom, prénom, matricule
     * ou mode de paiement.
     */
    public List<Payment> search(String text) throws SQLException {

        String sql = """
                SELECT p.id, p.student_id, p.montant_du, p.montant_paye,
                       p.date_paiement, p.mode_paiement
                FROM paiements p
                JOIN apprenants s ON s.id = p.student_id
                WHERE p.type_paiement = 'SCOLARITE'
                  AND (LOWER(COALESCE(s.nom, '')) LIKE LOWER(?)
                   OR LOWER(COALESCE(s.prenom, '')) LIKE LOWER(?)
                   OR LOWER(COALESCE(s.matricule, '')) LIKE LOWER(?)
                   OR LOWER(COALESCE(p.mode_paiement, '')) LIKE LOWER(?))
                ORDER BY p.date_paiement DESC, p.id DESC
                """;

        String value = "%" + (text == null ? "" : text.trim()) + "%";
        List<Payment> list = new ArrayList<>();

        try (
                Connection c = Database.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)
        ) {
            for (int i = 1; i <= 4; i++) {
                ps.setString(i, value);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date date = rs.getDate("date_paiement");

                    list.add(new Payment(
                            rs.getInt("id"),
                            rs.getInt("student_id"),
                            rs.getDouble("montant_du"),
                            rs.getDouble("montant_paye"),
                            date != null ? date.toLocalDate() : null,
                            rs.getString("mode_paiement")
                    ));
                }
            }
        }

        return list;
    }

    /**
     * Récupère les paiements d'un apprenant précis.
     */
    public List<Payment> findByStudent(int studentId) throws SQLException {

        String sql = """
                SELECT id, student_id, montant_du, montant_paye,
                       date_paiement, mode_paiement
                FROM paiements
                WHERE student_id = ?
                  AND type_paiement = 'SCOLARITE'
                ORDER BY date_paiement DESC, id DESC
                """;

        List<Payment> list = new ArrayList<>();

        try (
                Connection c = Database.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)
        ) {
            ps.setInt(1, studentId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date date = rs.getDate("date_paiement");

                    list.add(new Payment(
                            rs.getInt("id"),
                            rs.getInt("student_id"),
                            rs.getDouble("montant_du"),
                            rs.getDouble("montant_paye"),
                            date != null ? date.toLocalDate() : null,
                            rs.getString("mode_paiement")
                    ));
                }
            }
        }

        return list;
    }

    /**
     * Enregistre ou modifie un paiement.
     */
    public void save(Payment p) throws SQLException {

        if (p.montantDu() <= 0) {
            throw new IllegalArgumentException(
                    "Le montant dû doit être supérieur à 0."
            );
        }

        if (p.montantPaye() < 0) {
            throw new IllegalArgumentException(
                    "Le montant payé ne peut pas être négatif."
            );
        }

        if (p.montantPaye() > p.montantDu()) {
            throw new IllegalArgumentException(
                    "Le montant payé ne peut pas dépasser le montant dû."
            );
        }

        try (Connection c = Database.getConnection()) {

            if (p.id() == 0) {
                String checkSql = """
                        SELECT id
                        FROM paiements
                        WHERE student_id = ?
                          AND type_paiement = 'SCOLARITE'
                        LIMIT 1
                        """;

                try (PreparedStatement check = c.prepareStatement(checkSql)) {
                    check.setInt(1, p.studentId());

                    try (ResultSet rs = check.executeQuery()) {
                        if (rs.next()) {
                            throw new IllegalArgumentException(
                                    "Cet apprenant possède déjà un paiement. "
                                    + "Modifiez le paiement existant au lieu "
                                    + "d'en créer un deuxième."
                            );
                        }
                    }
                }
            }

            String sql;

            if (p.id() == 0) {
                sql = """
                        INSERT INTO paiements
                        (student_id, montant_du, montant_paye,
                         date_paiement, mode_paiement)
                        VALUES (?, ?, ?, ?, ?)
                        """;
            } else {
                sql = """
                        UPDATE paiements SET
                            student_id = ?,
                            montant_du = ?,
                            montant_paye = ?,
                            date_paiement = ?,
                            mode_paiement = ?
                        WHERE id = ?
                        """;
            }

            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setInt(1, p.studentId());
                ps.setDouble(2, p.montantDu());
                ps.setDouble(3, p.montantPaye());

                if (p.datePaiement() != null) {
                    ps.setDate(4, Date.valueOf(p.datePaiement()));
                } else {
                    ps.setNull(4, Types.DATE);
                }

                ps.setString(5, p.modePaiement());

                if (p.id() != 0) {
                    ps.setInt(6, p.id());
                }

                ps.executeUpdate();
            }
        }
    }

    /**
     * Supprime un paiement.
     */
    public void delete(int id) throws SQLException {

        String sql = "DELETE FROM paiements WHERE id = ? AND type_paiement = 'SCOLARITE'";

        try (
                Connection c = Database.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)
        ) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}