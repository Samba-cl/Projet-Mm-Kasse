package com.edumanage.model;

public record User(

        int id,

        String username,

        String nom,

        String prenom,

        String genre,

        String email,

        String telephone,

        String role

) {}