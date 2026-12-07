package com.edumanage.model;

import java.time.LocalDate;

public record Certificate(
        int id,
        int studentId,
        int formationId,
        LocalDate dateGeneration,
        String numero,
        String matricule,
        String nom,
        String prenom,
        String formation
) {}
