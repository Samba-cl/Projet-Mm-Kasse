package com.edumanage.model;
import java.time.LocalDate;
import java.time.LocalTime;
public record Session(int id,int cohortId,LocalDate dateSession,LocalTime heureDebut,LocalTime heureFin,String sujet,String description) {}
