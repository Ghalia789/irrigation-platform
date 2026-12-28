package com.ghalia.irrigation.meteoservice.event;

import java.time.LocalDate;

public record ChangementConditionsEvent(
        int schemaVersion,
        Long stationId,
        LocalDate forecastDate,
        double rainMm,
        double temperatureMaxC,
        double windKmh) {
}
