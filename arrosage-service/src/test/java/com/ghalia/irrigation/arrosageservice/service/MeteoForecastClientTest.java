package com.ghalia.irrigation.arrosageservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ghalia.irrigation.arrosageservice.dto.PrevisionMeteoResponse;
import com.ghalia.irrigation.arrosageservice.feign.MeteoServiceClient;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;

@ExtendWith(MockitoExtension.class)
class MeteoForecastClientTest {
    private static final Long STATION_ID = 7L;
    private static final LocalDate DATE = LocalDate.of(2026, 12, 24);

    @Mock
    private MeteoServiceClient meteoServiceClient;

    @Mock
    private CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    @Mock
    private CircuitBreaker circuitBreaker;

    @InjectMocks
    private MeteoForecastClient client;

    @BeforeEach
    void setUp() {
        when(circuitBreakerFactory.create("meteo-service")).thenReturn(circuitBreaker);
        doAnswer(invocation -> {
            Supplier<?> operation = invocation.getArgument(0);
            Function<Throwable, ?> fallback = invocation.getArgument(1);
            try {
                return operation.get();
            } catch (Throwable failure) {
                return fallback.apply(failure);
            }
        }).when(circuitBreaker).run(
                ArgumentMatchers.<Supplier<MeteoForecastClient.FetchResult>>any(),
                ArgumentMatchers.<Function<Throwable, MeteoForecastClient.FetchResult>>any());
    }

    @Test
    void returnsForecastWhenFeignCallSucceeds() {
        PrevisionMeteoResponse forecast =
                new PrevisionMeteoResponse(1L, DATE, 32, 18, 0, 10, STATION_ID, "Station");
        when(meteoServiceClient.previsions(STATION_ID, DATE, DATE)).thenReturn(List.of(forecast));

        MeteoForecastClient.FetchResult result = client.previsions(STATION_ID, DATE);

        assertFalse(result.indisponible());
        assertEquals(List.of(forecast), result.previsions());
        verify(meteoServiceClient).previsions(STATION_ID, DATE, DATE);
    }

    @Test
    void returnsFailureReasonWhenFeignCallFails() {
        when(meteoServiceClient.previsions(STATION_ID, DATE, DATE))
                .thenThrow(new IllegalStateException("service unavailable"));

        MeteoForecastClient.FetchResult result = client.previsions(STATION_ID, DATE);

        assertTrue(result.indisponible());
        assertTrue(result.erreur().contains("service unavailable"));
        assertTrue(result.previsions().isEmpty());
    }
}
