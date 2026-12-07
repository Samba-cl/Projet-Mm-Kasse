package com.edumanage.model;

public record Student(int id, String matricule, String nom, String prenom,
                      String email, String telephone, int cohortId) {
    @Override public String toString() {
        return matricule + " - " + prenom + " " + nom;
    }
}
