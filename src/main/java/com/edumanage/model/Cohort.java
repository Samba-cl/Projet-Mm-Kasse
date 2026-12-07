package com.edumanage.model;

public record Cohort(int id, String nom, int formationId, int trainerId,
                     String dateDebut, String dateFin) {
    @Override public String toString() { return nom; }
}
