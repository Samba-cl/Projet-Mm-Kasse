package com.edumanage.model;

import java.time.LocalDateTime;

public record PaiementCandidature(
        int id,
        int candidatureId,
        double montant,
        LocalDateTime datePaiement,
        String modePaiement,
        String referencePaiement,
        Integer enregistrePar
) {
}