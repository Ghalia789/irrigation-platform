package com.ghalia.irrigation.arrosageservice.dto;

import java.time.LocalDate;

public record PrevisionMeteoResponse(
        Long id,
        LocalDate date,
        double temperatureMax,
        double temperatureMin,
        double pluiePrevue,
        double vent,
        Long stationId,
        String stationNom) {
}
