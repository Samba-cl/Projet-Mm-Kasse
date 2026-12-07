package com.edumanage.model;

import java.time.LocalDate;

public record TrainerAttendance(int trainerId, LocalDate date, boolean present) {}
