
package com.edumanage.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentObligation(
        int id,
        String inscriptionReference,
        String nom,
        String prenom,
        String email,
        String telephone,
        String formationNom,
        BigDecimal montantDu,
        String devise,
        String statut,
        Integer studentId,
        LocalDateTime dateCreation,
        LocalDateTime datePaiement
) {

    public boolean estPayee() {
        return "PAYÉ".equalsIgnoreCase(statut);
    }

    public boolean estEnAttente() {
        return "EN ATTENTE".equalsIgnoreCase(statut);
    }
}
