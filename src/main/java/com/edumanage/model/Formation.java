package com.edumanage.model;

/**
 * @param capacite nombre maximum de candidats acceptés ; {@code null} = illimitée
 */
public record Formation(int id, String nom, String description, double dureeHeures, double prix, Integer capacite) {
    @Override public String toString() { return nom; }
}
