package com.ghalia.irrigation.arrosageservice.dto;

import java.time.LocalDate;

public record ChangementConditionsEvent(
        int schemaVersion,
        Long stationId,
        LocalDate forecastDate,
        double rainMm,
        double temperatureMaxC,
        double windKmh) {
}
