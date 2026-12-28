package com.ghalia.irrigation.arrosageservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class WeatherUpdateIdTest {
    @Test
    void sameForecastValuesProduceSameIdForRestAndRabbitInputs() {
        String restId = WeatherUpdateId.fromForecast(
                7L, LocalDate.of(2026, 12, 29), 2.5, 34, 15);
        String eventId = WeatherUpdateId.fromForecast(
                7L, LocalDate.of(2026, 12, 29), 2.5, 34, 15);

        assertEquals(restId, eventId);
        assertNotEquals(
                restId,
                WeatherUpdateId.fromForecast(7L, LocalDate.of(2026, 12, 29), 3, 34, 15));
    }
}
