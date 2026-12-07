
package com.edumanage.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentTransaction(
        int id,
        int obligationId,
        String reference,
        BigDecimal montant,
        String moyenPaiement,
        String statut,
        LocalDateTime dateCreation,
        LocalDateTime dateConfirmation
) {
    public boolean estPayee() {
        return "PAYÉ".equalsIgnoreCase(statut);
    }
}
