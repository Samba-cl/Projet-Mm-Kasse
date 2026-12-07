package com.edumanage.model;

import java.time.LocalDate;

public record Payment(
        int id,
        int studentId,
        double montantDu,
        double montantPaye,
        LocalDate datePaiement,
        String modePaiement
) {
    public double reste() {
        return Math.max(0, montantDu - montantPaye);
    }

    public String statut() {
        if (montantPaye <= 0) return "EN ATTENTE";
        if (montantPaye >= montantDu) return "PAYÉ";
        return "PARTIEL";
    }
}
