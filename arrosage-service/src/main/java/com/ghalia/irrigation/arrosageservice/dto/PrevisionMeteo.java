package com.ghalia.irrigation.arrosageservice.dto;

import java.time.LocalDate;

public record PrevisionMeteo(
        LocalDate date,
        double pluieMm,
        double temperatureMaxC,
        double ventKmh) {
}
