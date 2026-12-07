package com.edumanage.model;

public record Trainer(int id, String nom, String prenom, String email, String telephone, String specialite) {
    @Override public String toString() {
        return prenom + " " + nom;
    }
}
