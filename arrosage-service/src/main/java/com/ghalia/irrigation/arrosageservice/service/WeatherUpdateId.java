package com.ghalia.irrigation.arrosageservice.service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;

public final class WeatherUpdateId {
    private WeatherUpdateId() {
    }

    public static String fromForecast(
            Long stationId,
            LocalDate forecastDate,
            double rainMm,
            double temperatureMaxC,
            double windKmh) {
        String values = String.join(
                "|",
                "prevision",
                stationId.toString(),
                forecastDate.toString(),
                Double.toString(rainMm),
                Double.toString(temperatureMaxC),
                Double.toString(windKmh));
        return UUID.nameUUIDFromBytes(values.getBytes(StandardCharsets.UTF_8)).toString();
    }
}
