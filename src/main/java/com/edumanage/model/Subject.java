package com.edumanage.model;

public record Subject(
        int id,
        int cohortId,
        String nom,
        String description,
        double coefficient,
        int trainerId
) {
    @Override
    public String toString() {
        return nom;
    }
}