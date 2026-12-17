package com.ghalia.irrigation.meteoservice.dto;

import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public record OpenMeteoResponse(Daily daily) {
    public record Daily(
        List<LocalDate> time,
        @JsonProperty("temperature_2m_max") List<Double> temperatureMax,
        @JsonProperty("temperature_2m_min") List<Double> temperatureMin,
        @JsonProperty("precipitation_sum") List<Double> precipitation,
        @JsonProperty("wind_speed_10m_max") List<Double> wind
    ) {}
}