package com.ghalia.irrigation.meteoservice.dto;

import java.time.LocalDate;

public record PrevisionResponse(
    Long id,
    LocalDate date,
    double temperatureMax,
    double temperatureMin,
    double pluiePrevue,
    double vent,
    Long stationId,
    String stationNom
) {}
