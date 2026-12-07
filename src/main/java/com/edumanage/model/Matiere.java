package com.edumanage.model;

public record Matiere(
        int id,
        String nom,
        String description
) {
    @Override
    public String toString() {
        return nom;
    }
}
